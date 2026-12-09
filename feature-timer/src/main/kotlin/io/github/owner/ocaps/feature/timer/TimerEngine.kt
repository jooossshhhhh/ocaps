package io.github.owner.ocaps.feature.timer

import io.github.owner.ocaps.core.events.ActionIconKey
import io.github.owner.ocaps.core.events.IslandAction
import io.github.owner.ocaps.core.events.IslandClock
import io.github.owner.ocaps.core.events.IslandEvent
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandPayload
import io.github.owner.ocaps.core.events.IslandStateMachine
import io.github.owner.ocaps.core.events.TypedActionHandler
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Active mode for [TimerEngine].
 */
enum class TimerMode {
    COUNTDOWN,
    STOPWATCH,
}

/**
 * Execution state of the active timer or stopwatch.
 */
enum class TimerStatus {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED,
}

/**
 * Public UI state emitted by [TimerEngine].
 */
data class TimerSnapshot(
    val mode: TimerMode = TimerMode.COUNTDOWN,
    val status: TimerStatus = TimerStatus.IDLE,
    val label: String = "Timer",
    val totalMs: Long = 0L,
    val currentMs: Long = 0L,
) {
    val formattedTime: String
        get() =
            if (mode == TimerMode.STOPWATCH) {
                TimerFormatter.formatElapsed(currentMs)
            } else {
                TimerFormatter.formatDuration(currentMs)
            }
}

/**
 * In-app countdown timer and stopwatch engine that pushes live progress updates and
 * completion alerts into [IslandStateMachine].
 */
@Singleton
class TimerEngine(
    private val stateMachine: IslandStateMachine,
    private val clock: IslandClock = IslandClock { System.currentTimeMillis() },
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) : TypedActionHandler {
    @Inject
    constructor(stateMachine: IslandStateMachine) : this(
        stateMachine = stateMachine,
        clock = IslandClock { System.currentTimeMillis() },
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    )

    constructor(
        stateMachine: IslandStateMachine,
        clock: IslandClock,
        dispatcher: CoroutineDispatcher,
    ) : this(
        stateMachine = stateMachine,
        clock = clock,
        scope = CoroutineScope(SupervisorJob() + dispatcher),
    )

    override val supportedTypes: Set<IslandEventType> =
        setOf(
            IslandEventType.TIMER_RUNNING,
            IslandEventType.TIMER_FINISHED,
        )

    private val _snapshot = MutableStateFlow(TimerSnapshot())
    val snapshot: StateFlow<TimerSnapshot> = _snapshot.asStateFlow()

    private var tickerJob: Job? = null
    private var lastTickClockMs: Long = 0L

    fun startCountdown(
        durationMs: Long,
        label: String = "Timer",
    ) {
        val safeDuration = durationMs.coerceAtLeast(1_000L)
        tickerJob?.cancel()
        stateMachine.remove(TIMER_FINISHED_EVENT_ID)
        lastTickClockMs = clock.nowMs()
        val state =
            TimerSnapshot(
                mode = TimerMode.COUNTDOWN,
                status = TimerStatus.RUNNING,
                label = label.ifBlank { "Timer" },
                totalMs = safeDuration,
                currentMs = safeDuration,
            )
        _snapshot.value = state
        submitRunningEvent(state)
        launchTicker()
    }

    fun startStopwatch(label: String = "Stopwatch") {
        tickerJob?.cancel()
        stateMachine.remove(TIMER_FINISHED_EVENT_ID)
        lastTickClockMs = clock.nowMs()
        val state =
            TimerSnapshot(
                mode = TimerMode.STOPWATCH,
                status = TimerStatus.RUNNING,
                label = label.ifBlank { "Stopwatch" },
                totalMs = 0L,
                currentMs = 0L,
            )
        _snapshot.value = state
        submitRunningEvent(state)
        launchTicker()
    }

    fun pause() {
        val current = _snapshot.value
        if (current.status != TimerStatus.RUNNING) return
        tickerJob?.cancel()
        tickerJob = null
        val updated = current.copy(status = TimerStatus.PAUSED)
        _snapshot.value = updated
        submitRunningEvent(updated)
    }

    fun resume() {
        val current = _snapshot.value
        if (current.status != TimerStatus.PAUSED) return
        lastTickClockMs = clock.nowMs()
        val updated = current.copy(status = TimerStatus.RUNNING)
        _snapshot.value = updated
        submitRunningEvent(updated)
        launchTicker()
    }

    fun stop() {
        tickerJob?.cancel()
        tickerJob = null
        _snapshot.value = TimerSnapshot()
        stateMachine.remove(TIMER_RUNNING_EVENT_ID)
        stateMachine.remove(TIMER_FINISHED_EVENT_ID)
    }

    fun restart() {
        val current = _snapshot.value
        if (current.mode == TimerMode.COUNTDOWN && current.totalMs > 0L) {
            startCountdown(current.totalMs, current.label)
        } else if (current.mode == TimerMode.STOPWATCH) {
            startStopwatch(current.label)
        }
    }

    override fun handle(
        event: IslandEvent,
        actionId: String,
    ): Boolean =
        when (actionId) {
            ACTION_PAUSE_RESUME -> {
                if (_snapshot.value.status == TimerStatus.RUNNING) pause() else resume()
                true
            }

            ACTION_STOP -> {
                stop()
                true
            }

            ACTION_RESTART -> {
                restart()
                true
            }

            else -> false
        }

    private fun launchTicker() {
        tickerJob?.cancel()
        tickerJob =
            scope.launch {
                while (isActive && _snapshot.value.status == TimerStatus.RUNNING) {
                    delay(TICK_INTERVAL_MS)
                    val now = clock.nowMs()
                    val elapsed = (now - lastTickClockMs).coerceAtLeast(TICK_INTERVAL_MS)
                    lastTickClockMs = now
                    advanceTick(elapsed)
                }
            }
    }

    private fun advanceTick(elapsedMs: Long) {
        val current = _snapshot.value
        if (current.status != TimerStatus.RUNNING) return

        if (current.mode == TimerMode.STOPWATCH) {
            val next = current.copy(currentMs = current.currentMs + elapsedMs)
            _snapshot.value = next
            submitRunningEvent(next)
            return
        }

        val nextRemaining = (current.currentMs - elapsedMs).coerceAtLeast(0L)
        if (nextRemaining == 0L) {
            tickerJob?.cancel()
            tickerJob = null
            val finished = current.copy(status = TimerStatus.FINISHED, currentMs = 0L)
            _snapshot.value = finished
            stateMachine.remove(TIMER_RUNNING_EVENT_ID)
            submitFinishedEvent(finished)
        } else {
            val next = current.copy(currentMs = nextRemaining)
            _snapshot.value = next
            submitRunningEvent(next)
        }
    }

    private fun submitRunningEvent(snapshot: TimerSnapshot) {
        val isRunning = snapshot.status == TimerStatus.RUNNING
        val toggleAction =
            if (isRunning) {
                IslandAction(ACTION_PAUSE_RESUME, "Pause", ActionIconKey.PAUSE, isPrimary = true)
            } else {
                IslandAction(ACTION_PAUSE_RESUME, "Resume", ActionIconKey.PLAY, isPrimary = true)
            }
        val formatted = snapshot.formattedTime
        stateMachine.submit(
            IslandEvent(
                id = TIMER_RUNNING_EVENT_ID,
                type = IslandEventType.TIMER_RUNNING,
                priority = IslandEventType.TIMER_RUNNING.defaultPriority,
                ttlMs = null,
                payload =
                    IslandPayload.Timer(
                        remainingMs = snapshot.currentMs,
                        totalMs = snapshot.totalMs,
                        isRunning = isRunning,
                        isFinished = false,
                        isStopwatch = snapshot.mode == TimerMode.STOPWATCH,
                        title = snapshot.label,
                        subtitle = if (isRunning) formatted else "$formatted • Paused",
                        badgeText = formatted,
                    ),
                actions =
                    listOf(
                        toggleAction,
                        IslandAction(ACTION_STOP, "Stop", ActionIconKey.STOP),
                    ),
            ),
        )
    }

    private fun submitFinishedEvent(snapshot: TimerSnapshot) {
        stateMachine.submit(
            IslandEvent(
                id = TIMER_FINISHED_EVENT_ID,
                type = IslandEventType.TIMER_FINISHED,
                priority = IslandEventType.TIMER_FINISHED.defaultPriority,
                ttlMs = FINISHED_ALERT_TTL_MS,
                payload =
                    IslandPayload.Timer(
                        remainingMs = 0L,
                        totalMs = snapshot.totalMs,
                        isRunning = false,
                        isFinished = true,
                        isStopwatch = false,
                        title = "${snapshot.label} Done",
                        subtitle = "Timer finished",
                        badgeText = "00:00",
                    ),
                actions =
                    listOf(
                        IslandAction(ACTION_RESTART, "Restart", ActionIconKey.TIMER, isPrimary = true),
                        IslandAction(IslandStateMachine.ACTION_DISMISS, "Dismiss", ActionIconKey.DISMISS),
                    ),
            ),
        )
    }

    companion object {
        const val TIMER_RUNNING_EVENT_ID = "timer_running"
        const val TIMER_FINISHED_EVENT_ID = "timer_finished"
        const val ACTION_PAUSE_RESUME = "timer_pause_resume"
        const val ACTION_STOP = "timer_stop"
        const val ACTION_RESTART = "timer_restart"
        private const val TICK_INTERVAL_MS = 1_000L
        private const val FINISHED_ALERT_TTL_MS = 10_000L
    }
}
