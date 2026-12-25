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
    val notificationHistory: List<IslandEvent> = emptyList(),
    val idlePanelExpanded: Boolean = false,
) {
    /** Secondary activity surfaced as a circular bubble to the right of the OPPO A76 capsule. */
    val secondaryEvent: IslandEvent?
        get() = queuedEvents.firstOrNull { it.id != activeEvent?.id }
}

/**
 * Command dispatched when the user taps an action button or submits an inline reply inside the capsule.
 */
data class IslandActionCommand(
    val event: IslandEvent,
    val actionId: String,
    val replyText: String? = null,
    val seekFraction: Float? = null,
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

    fun handleCommand(command: IslandActionCommand): Boolean = handle(command.event, command.actionId)
}

/**
 * Single authoritative state machine coordinating all capsule events across Ocaps.
 *
 * Features submit [IslandEvent]s into this class and never interact with the overlay UI directly.
 * Supports priority preemption, dual-activity swapping (secondary bubble), resume-queueing,
 * bounded notification history, inline replies, automatic TTL expiration, and user gestures.
 */
@Singleton
@Suppress("TooManyFunctions")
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
    private val history = ArrayDeque<IslandEvent>()
    private var activeEntry: QueuedEntry? = null
    private var visualState: IslandVisualState = IslandVisualState.IDLE
    private var idlePanelExpanded: Boolean = false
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
            if (resolvedEvent.type == IslandEventType.NOTIFICATION) {
                recordNotificationHistoryLocked(resolvedEvent)
            }
            val newEntry =
                QueuedEntry(
                    event = resolvedEvent,
                    expiresAtMs = resolvedEvent.expiresAtMs(now),
                    sequence = ++sequenceCounter,
                )

            idlePanelExpanded = false
            val current = activeEntry
            when {
                current == null -> {
                    activeEntry = newEntry
                    visualState = IslandVisualState.COMPACT
                }

                current.event.id == resolvedEvent.id -> {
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
            if (activeEntry == null) {
                if (idlePanelExpanded) {
                    idlePanelExpanded = false
                    visualState = IslandVisualState.IDLE
                    publishStateLocked()
                }
                return
            }
            removeLocked(activeEntry!!.event.id)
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
     * Swaps the currently active activity with the secondary bubble activity and expands it.
     */
    fun swapActiveWithSecondary(expandAfterSwap: Boolean = true) {
        synchronized(lock) {
            val now = clock.nowMs()
            pruneExpiredLocked(now)
            val current = activeEntry ?: return
            val next =
                queue
                    .filter { it.expiresAtMs == null || it.expiresAtMs > now }
                    .maxWithOrNull(
                        compareBy<QueuedEntry> { it.event.priority }
                            .thenBy { it.sequence },
                    ) ?: return

            queue.remove(next)
            enqueueOrReplaceLocked(current)
            activeEntry = next
            visualState = if (expandAfterSwap) IslandVisualState.EXPANDED else IslandVisualState.COMPACT
            publishAndScheduleLocked(now)
        }
    }

    /**
     * Toggles the expandable idle dashboard panel when no active event is present.
     */
    fun toggleIdleExpanded() {
        synchronized(lock) {
            if (activeEntry != null) return
            idlePanelExpanded = !idlePanelExpanded
            visualState = if (idlePanelExpanded) IslandVisualState.EXPANDED else IslandVisualState.IDLE
            publishStateLocked()
        }
    }

    /**
     * Handles single tap on the capsule: toggles between [IslandVisualState.COMPACT] and
     * [IslandVisualState.EXPANDED].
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
     * Handles upward swipe gesture on the capsule, dismissing the active event or closing idle panel.
     */
    fun onSwipeUpDismiss() {
        dismissActive()
    }

    /**
     * Expands the capsule if an event is active.
     */
    fun expand() {
        synchronized(lock) {
            if (activeEntry == null) {
                idlePanelExpanded = true
                visualState = IslandVisualState.EXPANDED
                publishStateLocked()
                return
            }
            visualState = IslandVisualState.EXPANDED
            publishStateLocked()
        }
    }

    /**
     * Collapses an expanded or quick-actions capsule back to compact (or idle).
     */
    fun collapse() {
        synchronized(lock) {
            if (activeEntry == null) {
                if (idlePanelExpanded) {
                    idlePanelExpanded = false
                    visualState = IslandVisualState.IDLE
                    publishStateLocked()
                }
                return
            }
            visualState = IslandVisualState.COMPACT
            publishStateLocked()
        }
    }

    /**
     * Emits an action click for [actionId] on the active event and handles built-in dismiss.
     */
    fun onAction(
        actionId: String,
        replyText: String? = null,
        seekFraction: Float? = null,
    ) {
        val currentEvent = synchronized(lock) { activeEntry?.event } ?: return
        _actionCommands.tryEmit(
            IslandActionCommand(
                event = currentEvent,
                actionId = actionId,
                replyText = replyText,
                seekFraction = seekFraction,
            ),
        )
        if (actionId == ACTION_DISMISS) {
            dismiss(currentEvent.id)
        }
    }

    /**
     * Clears recent notification history stored in memory.
     */
    fun clearNotificationHistory() {
        synchronized(lock) {
            history.clear()
            publishStateLocked()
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
            idlePanelExpanded = false
            visualState = IslandVisualState.IDLE
            publishAndScheduleLocked(clock.nowMs())
        }
    }

    private fun recordNotificationHistoryLocked(event: IslandEvent) {
        history.removeAll { it.id == event.id }
        history.addFirst(event)
        while (history.size > MAX_HISTORY_SIZE) {
            history.removeLast()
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
            visualState = if (idlePanelExpanded) IslandVisualState.EXPANDED else IslandVisualState.IDLE
        }
    }

    private fun publishStateLocked() {
        val sortedQueue =
            queue
                .sortedWith(
                    compareByDescending<QueuedEntry> { it.event.priority }
                        .thenByDescending { it.sequence },
                ).map { it.event }
        val resolvedVisualState =
            when {
                activeEntry != null -> visualState
                idlePanelExpanded -> IslandVisualState.EXPANDED
                else -> IslandVisualState.IDLE
            }
        _state.value =
            IslandUiState(
                visualState = resolvedVisualState,
                activeEvent = activeEntry?.event,
                queuedEvents = sortedQueue,
                notificationHistory = history.toList(),
                idlePanelExpanded = idlePanelExpanded && activeEntry == null,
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
        const val ACTION_REPLY = "reply"
        const val ACTION_MARK_READ = "mark_read"
        const val ACTION_SEEK = "seek"
        private const val MAX_HISTORY_SIZE = 12
    }
}
