package io.github.owner.ocaps.core.events

/**
 * Source category for an [IslandEvent] together with its documented baseline priority.
 *
 * Priority table (highest to lowest):
 * 1. [CALL] (1000) — incoming/ongoing voice calls
 * 2. [TIMER_FINISHED] (900) — elapsed timer alert
 * 3. [ALARM] (850) — upcoming alarm / sleep reminder
 * 4. [SCREEN_RECORDING] (820) — active screen recording indicator
 * 5. [LOW_BATTERY] (750) — critical low-battery warning
 * 6. [NAVIGATION] (700) — turn-by-turn navigation guidance
 * 7. [NOTIFICATION] (600) — user notifications (adjustable by per-app priority bonus)
 * 8. [TIMER_RUNNING] (500) — live countdown or stopwatch
 * 9. [FLASHLIGHT] (450) — active device torch with brightness control
 * 10. [DOWNLOAD] (420) — ongoing download progress ring
 * 11. [MEDIA] (400) — active media playback session
 * 12. [SYSTEM_EVENT] (350) — transient Wi-Fi, Bluetooth, ringer, DND, airplane, USB alerts
 * 13. [CHARGING] (300) — charger plug-in status & fast-charging badge
 */
enum class IslandEventType(
    val defaultPriority: Int,
) {
    CALL(1000),
    TIMER_FINISHED(900),
    ALARM(850),
    SCREEN_RECORDING(820),
    LOW_BATTERY(750),
    NAVIGATION(700),
    NOTIFICATION(600),
    TIMER_RUNNING(500),
    FLASHLIGHT(450),
    DOWNLOAD(420),
    MEDIA(400),
    SYSTEM_EVENT(350),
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
    PHONE_ACCEPT,
    PHONE_END,
    WIFI,
    BLUETOOTH,
    FLASHLIGHT,
    DOWNLOAD,
    ALARM,
    NAVIGATION,
    VOLUME_OFF,
    VOLUME_UP,
    AIRPLANE,
    DND,
    USB,
    REPLY,
    CHECK,
    RECORD,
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
        val canReply: Boolean = false,
        val hasMarkRead: Boolean = false,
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
        override val accentColorArgb: Long =
            when {
                isFinished -> 0xFFEF4444L
                !isStopwatch && remainingMs in 1L..10_000L -> 0xFFEF4444L
                else -> 0xFF22D3EEL
            },
    ) : IslandPayload {
        val progressFraction: Float?
            get() =
                if (!isStopwatch && totalMs > 0L) {
                    (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                } else {
                    null
                }
    }

    data class SystemNotice(
        override val title: String,
        override val subtitle: String,
        override val badgeText: String? = null,
        override val iconKey: ActionIconKey = ActionIconKey.CAPSULE,
        override val accentColorArgb: Long = 0xFF60A5FAL,
        val shakeCapsule: Boolean = false,
    ) : IslandPayload

    data class Call(
        val callerName: String,
        val phoneNumber: String = "",
        val isIncoming: Boolean = true,
        val durationSeconds: Long = 0L,
        override val title: String = callerName,
        override val subtitle: String = if (isIncoming) "Incoming call" else "On call",
        override val badgeText: String? = null,
        override val iconKey: ActionIconKey = ActionIconKey.PHONE_ACCEPT,
        override val accentColorArgb: Long = 0xFF22C55EL,
    ) : IslandPayload

    data class Download(
        val appName: String,
        val progressPercent: Int,
        override val title: String,
        override val subtitle: String,
        override val badgeText: String? = "$progressPercent%",
        override val iconKey: ActionIconKey = ActionIconKey.DOWNLOAD,
        override val accentColorArgb: Long = 0xFF38BDF8L,
    ) : IslandPayload {
        val progressFraction: Float get() = progressPercent.coerceIn(0, 100) / 100f
    }

    data class Flashlight(
        val brightnessLevel: Int = 1,
        val maxBrightnessLevel: Int = 1,
        override val title: String = "Flashlight",
        override val subtitle: String =
            if (maxBrightnessLevel > 1) {
                "Brightness $brightnessLevel/$maxBrightnessLevel"
            } else {
                "Torch is on"
            },
        override val badgeText: String? = if (maxBrightnessLevel > 1) "$brightnessLevel/$maxBrightnessLevel" else "ON",
        override val iconKey: ActionIconKey = ActionIconKey.FLASHLIGHT,
        override val accentColorArgb: Long = 0xFFFACC15L,
    ) : IslandPayload {
        val brightnessFraction: Float
            get() =
                if (maxBrightnessLevel > 1) {
                    brightnessLevel.coerceIn(1, maxBrightnessLevel).toFloat() / maxBrightnessLevel.toFloat()
                } else {
                    1f
                }
    }

    data class Navigation(
        val instruction: String,
        val distanceText: String,
        val etaText: String = "",
        override val title: String = instruction,
        override val subtitle: String = etaText.ifBlank { distanceText },
        override val badgeText: String? = distanceText.ifBlank { null },
        override val iconKey: ActionIconKey = ActionIconKey.NAVIGATION,
        override val accentColorArgb: Long = 0xFF34D399L,
    ) : IslandPayload

    data class Alarm(
        val wakeTimeLabel: String,
        val remainingLabel: String,
        val sleepFraction: Float = 0.65f,
        override val title: String = "Wake up $wakeTimeLabel",
        override val subtitle: String = remainingLabel,
        override val badgeText: String? = wakeTimeLabel,
        override val iconKey: ActionIconKey = ActionIconKey.ALARM,
        override val accentColorArgb: Long = 0xFFF59E0BL,
    ) : IslandPayload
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
