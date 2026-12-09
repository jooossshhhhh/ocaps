package io.github.owner.ocaps.core.events

/**
 * Source category for an [IslandEvent] together with its documented baseline priority.
 *
 * Priority table (highest to lowest):
 * 1. [CALL] (1000) — incoming/ongoing voice calls (v0.2+ roadmap)
 * 2. [TIMER_FINISHED] (900) — elapsed timer alert
 * 3. [LOW_BATTERY] (750) — critical low-battery warning
 * 4. [NAVIGATION] (700) — turn-by-turn navigation guidance (v0.2+ roadmap)
 * 5. [NOTIFICATION] (600) — user notifications (can be adjusted by per-app priority bonus)
 * 6. [TIMER_RUNNING] (500) — live countdown or stopwatch
 * 7. [MEDIA] (400) — active media playback session
 * 8. [CHARGING] (300) — charger plug-in status & fast-charging badge
 */
enum class IslandEventType(
    val defaultPriority: Int,
) {
    CALL(1000),
    TIMER_FINISHED(900),
    LOW_BATTERY(750),
    NAVIGATION(700),
    NOTIFICATION(600),
    TIMER_RUNNING(500),
    MEDIA(400),
    CHARGING(300),
}

/**
 * Pure-Kotlin icon identifiers mapped by the overlay renderer to vector icons.
 */
enum class ActionIconKey {
    CAPSULE,
    NOTIFICATION,
    PLAY,
    PAUSE,
    NEXT,
    PREVIOUS,
    BATTERY_CHARGING,
    BATTERY_LOW,
    TIMER,
    STOP,
    DISMISS,
    OPEN,
}

/**
 * Interactive action exposed in Expanded and QuickActions states.
 */
data class IslandAction(
    val id: String,
    val label: String,
    val iconKey: ActionIconKey,
    val isPrimary: Boolean = false,
)

/**
 * Typed domain payload attached to an [IslandEvent].
 */
sealed interface IslandPayload {
    val title: String
    val subtitle: String
    val badgeText: String?
    val iconKey: ActionIconKey
    val accentColorArgb: Long

    data class Notification(
        val packageName: String,
        val appName: String,
        override val title: String,
        override val subtitle: String,
        override val badgeText: String? = null,
        override val iconKey: ActionIconKey = ActionIconKey.NOTIFICATION,
        override val accentColorArgb: Long = 0xFF00C896L,
    ) : IslandPayload

    data class Media(
        val packageName: String,
        override val title: String,
        override val subtitle: String,
        val isPlaying: Boolean,
        val positionMs: Long,
        val durationMs: Long,
        override val badgeText: String? = null,
        override val iconKey: ActionIconKey = ActionIconKey.CAPSULE,
        override val accentColorArgb: Long = 0xFF38BDF8L,
    ) : IslandPayload {
        val progressFraction: Float?
            get() =
                if (durationMs > 0L) {
                    (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                } else {
                    null
                }
    }

    data class Charging(
        val batteryPercent: Int,
        val isFastCharging: Boolean,
        val isLowBatteryWarning: Boolean = false,
        override val title: String,
        override val subtitle: String,
        override val badgeText: String? = "$batteryPercent%",
        override val iconKey: ActionIconKey =
            if (isLowBatteryWarning) ActionIconKey.BATTERY_LOW else ActionIconKey.BATTERY_CHARGING,
        override val accentColorArgb: Long =
            if (isLowBatteryWarning) 0xFFEF4444L else 0xFF10B981L,
    ) : IslandPayload

    data class Timer(
        val remainingMs: Long,
        val totalMs: Long,
        val isRunning: Boolean,
        val isFinished: Boolean,
        val isStopwatch: Boolean = false,
        override val title: String,
        override val subtitle: String,
        override val badgeText: String?,
        override val iconKey: ActionIconKey = ActionIconKey.TIMER,
        override val accentColorArgb: Long = if (isFinished) 0xFFF59E0BL else 0xFF22D3EEL,
    ) : IslandPayload {
        val progressFraction: Float?
            get() =
                if (!isStopwatch && totalMs > 0L) {
                    (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                } else {
                    null
                }
    }
}

/**
 * Unified event emitted by feature modules into [IslandStateMachine].
 *
 * @property id Stable identifier used for updates, deduplication, and dismissal.
 * @property type Event category defining default priority and rendering semantics.
 * @property priority Numeric priority; higher values preempt lower values.
 * @property payload Typed content displayed by the capsule renderer.
 * @property ttlMs Optional time-to-live in milliseconds (`null` means persistent until updated/removed).
 * @property actions Actions rendered in Expanded / QuickActions states.
 * @property createdAtMs Epoch/monotonic timestamp supplied by [IslandClock].
 */
data class IslandEvent(
    val id: String,
    val type: IslandEventType,
    val priority: Int = type.defaultPriority,
    val payload: IslandPayload,
    val ttlMs: Long? = null,
    val actions: List<IslandAction> = emptyList(),
    val createdAtMs: Long = 0L,
) {
    fun expiresAtMs(submissionTimeMs: Long): Long? = ttlMs?.takeIf { it > 0L }?.let { submissionTimeMs + it }
}
