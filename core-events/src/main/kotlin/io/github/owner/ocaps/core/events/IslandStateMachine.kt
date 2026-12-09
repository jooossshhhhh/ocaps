package io.github.owner.ocaps.core.events

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Clock abstraction enabling deterministic virtual-time tests for TTL expiry and preemption.
 */
fun interface IslandClock {
    fun nowMs(): Long
}

/**
 * Immutable snapshot emitted by [IslandStateMachine].
 */
data class IslandUiState(
    val visualState: IslandVisualState = IslandVisualState.IDLE,
    val activeEvent: IslandEvent? = null,
    val queuedEvents: List<IslandEvent> = emptyList(),
)

/**
 * Command dispatched when the user taps an action button inside the capsule.
 */
data class IslandActionCommand(
    val event: IslandEvent,
    val actionId: String,
)

/**
 * Handler interface registered by feature modules to react to capsule action clicks
 * without depending on UI or overlay classes.
 */
fun interface IslandActionHandler {
    fun handle(
        event: IslandEvent,
        actionId: String,
    ): Boolean
}

/**
 * Single authoritative state machine coordinating all capsule events across Ocaps.
 *
 * Features submit [IslandEvent]s into this class and never interact with the overlay UI directly.
 * Supports priority preemption, resume-queueing for preempted persistent/unexpired events,
 * automatic TTL expiration, and user gestures (tap, long-press, swipe-up dismiss).
 */
@Singleton
class IslandStateMachine(
    private val clock: IslandClock = IslandClock { System.currentTimeMillis() },
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    @Inject
    constructor() : this(
        clock = IslandClock { System.currentTimeMillis() },
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    )

    constructor(clock: IslandClock, dispatcher: CoroutineDispatcher) : this(
        clock = clock,
        scope = CoroutineScope(SupervisorJob() + dispatcher),
    )

    private data class QueuedEntry(
        val event: IslandEvent,
        val expiresAtMs: Long?,
        val sequence: Long,
    )

    private val lock = Any()
    private val queue = ArrayList<QueuedEntry>()
    private var activeEntry: QueuedEntry? = null
    private var visualState: IslandVisualState = IslandVisualState.IDLE
    private var sequenceCounter: Long = 0L
    private var expiryJob: Job? = null

    private val _state = MutableStateFlow(IslandUiState())
    val state: StateFlow<IslandUiState> = _state.asStateFlow()

    private val _actionCommands = MutableSharedFlow<IslandActionCommand>(extraBufferCapacity = 32)
    val actionCommands: SharedFlow<IslandActionCommand> = _actionCommands.asSharedFlow()

    private val _evictedEventIds = MutableSharedFlow<String>(extraBufferCapacity = 64)
    val evictedEventIds: SharedFlow<String> = _evictedEventIds.asSharedFlow()

    /**
     * Submits or updates an [IslandEvent] according to the priority and preemption rules.
     */
    fun submit(event: IslandEvent) {
        synchronized(lock) {
            val now = clock.nowMs()
            pruneExpiredLocked(now)
            val resolvedEvent = if (event.createdAtMs == 0L) event.copy(createdAtMs = now) else event
            val newEntry =
                QueuedEntry(
                    event = resolvedEvent,
                    expiresAtMs = resolvedEvent.expiresAtMs(now),
                    sequence = ++sequenceCounter,
                )

            val current = activeEntry
            when {
                current == null -> {
                    activeEntry = newEntry
                    visualState = IslandVisualState.COMPACT
                }

                current.event.id == resolvedEvent.id -> {
                    // In-place update preserves user expansion/quick-action focus.
                    activeEntry = newEntry
                    if (visualState == IslandVisualState.HIDDEN || visualState == IslandVisualState.IDLE) {
                        visualState = IslandVisualState.COMPACT
                    }
                }

                shouldPreempt(current.event, resolvedEvent) -> {
                    if (current.expiresAtMs == null || current.expiresAtMs > now) {
                        enqueueOrReplaceLocked(current)
                    } else {
                        _evictedEventIds.tryEmit(current.event.id)
                    }
                    queue.removeAll { it.event.id == resolvedEvent.id }
                    activeEntry = newEntry
                    visualState = IslandVisualState.COMPACT
                }

                else -> {
                    enqueueOrReplaceLocked(newEntry)
                }
            }
            publishAndScheduleLocked(now)
        }
    }

    /**
     * Dismisses the active event (or a matching queued event) and promotes the next queued event.
     */
    fun dismiss(eventId: String) {
        remove(eventId)
    }

    /**
     * Dismisses whichever event is currently shown on the capsule.
     */
    fun dismissActive() {
        synchronized(lock) {
            val currentId = activeEntry?.event?.id ?: return
            removeLocked(currentId)
        }
    }

    /**
     * Removes an event by [eventId] from active display or queue (e.g. notification cancelled).
     */
    fun remove(eventId: String) {
        synchronized(lock) {
            removeLocked(eventId)
        }
    }

    /**
     * Handles single tap on the capsule: toggles between [IslandVisualState.COMPACT] and
     * [IslandVisualState.EXPANDED] (or invokes primary action if no expansion needed).
     */
    fun onTap() {
        synchronized(lock) {
            if (activeEntry == null) return
            visualState =
                when (visualState) {
                    IslandVisualState.COMPACT -> IslandVisualState.EXPANDED
                    IslandVisualState.EXPANDED, IslandVisualState.QUICK_ACTIONS -> IslandVisualState.COMPACT
                    IslandVisualState.IDLE, IslandVisualState.HIDDEN -> IslandVisualState.COMPACT
                }
            publishStateLocked()
        }
    }

    /**
     * Handles long-press on the capsule: toggles [IslandVisualState.QUICK_ACTIONS].
     */
    fun onLongPress() {
        synchronized(lock) {
            if (activeEntry == null) return
            visualState =
                if (visualState == IslandVisualState.QUICK_ACTIONS) {
                    IslandVisualState.COMPACT
                } else {
                    IslandVisualState.QUICK_ACTIONS
                }
            publishStateLocked()
        }
    }

    /**
     * Handles upward swipe gesture on the capsule, dismissing the active event.
     */
    fun onSwipeUpDismiss() {
        dismissActive()
    }

    /**
     * Expands the capsule if an event is active.
     */
    fun expand() {
        synchronized(lock) {
            if (activeEntry == null) return
            visualState = IslandVisualState.EXPANDED
            publishStateLocked()
        }
    }

    /**
     * Collapses an expanded or quick-actions capsule back to compact.
     */
    fun collapse() {
        synchronized(lock) {
            if (activeEntry == null) return
            visualState = IslandVisualState.COMPACT
            publishStateLocked()
        }
    }

    /**
     * Emits an action click for [actionId] on the active event and handles built-in dismiss.
     */
    fun onAction(actionId: String) {
        val currentEvent = synchronized(lock) { activeEntry?.event } ?: return
        _actionCommands.tryEmit(IslandActionCommand(currentEvent, actionId))
        if (actionId == ACTION_DISMISS) {
            dismiss(currentEvent.id)
        }
    }

    /**
     * Clears all active and queued events, returning to [IslandVisualState.IDLE].
     */
    fun clearAll() {
        synchronized(lock) {
            activeEntry?.let { _evictedEventIds.tryEmit(it.event.id) }
            queue.forEach { _evictedEventIds.tryEmit(it.event.id) }
            activeEntry = null
            queue.clear()
            visualState = IslandVisualState.IDLE
            publishAndScheduleLocked(clock.nowMs())
        }
    }

    private fun removeLocked(eventId: String) {
        val now = clock.nowMs()
        pruneExpiredLocked(now)
        var removed = false
        if (activeEntry?.event?.id == eventId) {
            activeEntry = null
            removed = true
        }
        if (queue.removeAll { it.event.id == eventId }) {
            removed = true
        }
        if (removed) {
            _evictedEventIds.tryEmit(eventId)
        }
        if (activeEntry == null) {
            promoteNextLocked(now)
        }
        publishAndScheduleLocked(now)
    }

    private fun shouldPreempt(
        current: IslandEvent,
        incoming: IslandEvent,
    ): Boolean =
        when {
            incoming.priority > current.priority -> true
            incoming.priority == current.priority && incoming.ttlMs != null && current.ttlMs == null -> true
            incoming.priority == current.priority &&
                incoming.type == IslandEventType.NOTIFICATION &&
                current.type == IslandEventType.NOTIFICATION -> true

            else -> false
        }

    private fun enqueueOrReplaceLocked(entry: QueuedEntry) {
        queue.removeAll { it.event.id == entry.event.id }
        queue.add(entry)
    }

    private fun pruneExpiredLocked(now: Long) {
        activeEntry?.let { current ->
            if (current.expiresAtMs != null && current.expiresAtMs <= now) {
                activeEntry = null
                _evictedEventIds.tryEmit(current.event.id)
            }
        }
        val iterator = queue.iterator()
        while (iterator.hasNext()) {
            val item = iterator.next()
            if (item.expiresAtMs != null && item.expiresAtMs <= now) {
                iterator.remove()
                _evictedEventIds.tryEmit(item.event.id)
            }
        }
        if (activeEntry == null) {
            promoteNextLocked(now)
        }
    }

    private fun promoteNextLocked(now: Long) {
        val next =
            queue
                .filter { it.expiresAtMs == null || it.expiresAtMs > now }
                .maxWithOrNull(
                    compareBy<QueuedEntry> { it.event.priority }
                        .thenBy { it.sequence },
                )
        if (next != null) {
            queue.remove(next)
            activeEntry = next
            visualState = IslandVisualState.COMPACT
        } else {
            activeEntry = null
            visualState = IslandVisualState.IDLE
        }
    }

    private fun publishStateLocked() {
        val sortedQueue =
            queue
                .sortedWith(
                    compareByDescending<QueuedEntry> { it.event.priority }
                        .thenByDescending { it.sequence },
                ).map { it.event }
        _state.value =
            IslandUiState(
                visualState = if (activeEntry == null) IslandVisualState.IDLE else visualState,
                activeEvent = activeEntry?.event,
                queuedEvents = sortedQueue,
            )
    }

    private fun publishAndScheduleLocked(now: Long) {
        publishStateLocked()
        expiryJob?.cancel()
        val nextExpiry =
            buildList {
                activeEntry?.expiresAtMs?.let { add(it) }
                queue.mapNotNullTo(this) { it.expiresAtMs }
            }.minOrNull() ?: return

        val waitMs = (nextExpiry - now).coerceAtLeast(1L)
        expiryJob =
            scope.launch {
                delay(waitMs)
                synchronized(lock) {
                    val currentNow = clock.nowMs()
                    pruneExpiredLocked(currentNow)
                    if (currentNow >= nextExpiry) {
                        publishAndScheduleLocked(currentNow)
                    }
                }
            }
    }

    companion object {
        const val ACTION_DISMISS = "dismiss"
    }
}
