package io.github.owner.ocaps.core.overlay.bridge

import io.github.owner.ocaps.core.events.ActionIconKey
import io.github.owner.ocaps.core.events.IslandAction
import io.github.owner.ocaps.core.events.IslandEvent
import io.github.owner.ocaps.core.events.IslandPayload
import io.github.owner.ocaps.core.events.IslandUiState
import io.github.owner.ocaps.core.events.IslandVisualState
import io.github.owner.ocaps.core.overlay.ui.CapsuleActionItem
import io.github.owner.ocaps.core.overlay.ui.CapsuleIconKey
import io.github.owner.ocaps.core.overlay.ui.CapsuleRenderModel
import io.github.owner.ocaps.core.overlay.ui.SecondaryBubbleModel

/**
 * Maps pure-domain [IslandUiState] snapshots into [CapsuleRenderModel] UI models for Compose.
 */
object IslandRenderMapper {
    fun toRenderModel(state: IslandUiState): CapsuleRenderModel {
        val event = state.activeEvent
        if (event == null) {
            return CapsuleRenderModel(
                visualState =
                    when {
                        state.visualState == IslandVisualState.HIDDEN -> IslandVisualState.HIDDEN
                        state.idlePanelExpanded -> IslandVisualState.EXPANDED
                        else -> IslandVisualState.IDLE
                    },
                eventId = null,
                title = "",
                subtitle = "",
                isIdlePanel = state.idlePanelExpanded,
            )
        }
        val secondary = state.secondaryEvent?.let(::toSecondaryBubble)
        return toRenderModel(state.visualState, event, secondary)
    }

    fun toRenderModel(
        visualState: IslandVisualState,
        event: IslandEvent,
        secondaryBubble: SecondaryBubbleModel? = null,
    ): CapsuleRenderModel {
        val payload = event.payload
        val progress = progressFor(payload)
        val showWaveform = payload is IslandPayload.Media || payload is IslandPayload.Call
        val isPlaying =
            (payload as? IslandPayload.Media)?.isPlaying == true ||
                (payload as? IslandPayload.Call)?.isIncoming == false
        val shake =
            (payload as? IslandPayload.SystemNotice)?.shakeCapsule == true ||
                (payload as? IslandPayload.Timer)?.isFinished == true
        val canReply = (payload as? IslandPayload.Notification)?.canReply == true
        val timerUrgent =
            (payload as? IslandPayload.Timer)?.let {
                it.isFinished || (!it.isStopwatch && it.remainingMs in 1L..10_000L)
            } == true
        val isRingProgress =
            payload is IslandPayload.Timer ||
                payload is IslandPayload.Download ||
                payload is IslandPayload.Alarm

        return CapsuleRenderModel(
            visualState = visualState,
            eventId = event.id,
            eventType = event.type,
            title = payload.title,
            subtitle = payload.subtitle,
            badgeText = payload.badgeText,
            iconKey = mapIconKey(payload.iconKey),
            accentColorArgb = payload.accentColorArgb,
            progressFraction = progress,
            showWaveform = showWaveform,
            isPlayingWaveform = isPlaying,
            shakeCapsule = shake,
            canReply = canReply,
            isTimerUrgent = timerUrgent,
            isRingProgress = isRingProgress,
            secondaryBubble = secondaryBubble,
            actions = event.actions.map(::mapAction),
        )
    }

    private fun toSecondaryBubble(event: IslandEvent): SecondaryBubbleModel =
        SecondaryBubbleModel(
            eventId = event.id,
            eventType = event.type,
            iconKey = mapIconKey(event.payload.iconKey),
            accentColorArgb = event.payload.accentColorArgb,
            badgeText = event.payload.badgeText,
            progressFraction = progressFor(event.payload),
        )

    private fun progressFor(payload: IslandPayload): Float? =
        when (payload) {
            is IslandPayload.Media -> payload.progressFraction
            is IslandPayload.Timer -> payload.progressFraction
            is IslandPayload.Charging -> payload.batteryPercent.coerceIn(0, 100) / 100f
            is IslandPayload.Download -> payload.progressFraction
            is IslandPayload.Flashlight -> payload.brightnessFraction
            is IslandPayload.Alarm -> payload.sleepFraction
            is IslandPayload.Notification,
            is IslandPayload.SystemNotice,
            is IslandPayload.Call,
            is IslandPayload.Navigation,
            -> null
        }

    private fun mapAction(action: IslandAction): CapsuleActionItem =
        CapsuleActionItem(
            id = action.id,
            label = action.label,
            iconKey = mapIconKey(action.iconKey),
            isPrimary = action.isPrimary,
        )

    @Suppress("CyclomaticComplexMethod")
    internal fun mapIconKey(key: ActionIconKey): CapsuleIconKey =
        when (key) {
            ActionIconKey.CAPSULE -> CapsuleIconKey.CAPSULE
            ActionIconKey.NOTIFICATION -> CapsuleIconKey.NOTIFICATION
            ActionIconKey.PLAY -> CapsuleIconKey.PLAY
            ActionIconKey.PAUSE -> CapsuleIconKey.PAUSE
            ActionIconKey.NEXT -> CapsuleIconKey.NEXT
            ActionIconKey.PREVIOUS -> CapsuleIconKey.PREVIOUS
            ActionIconKey.BATTERY_CHARGING -> CapsuleIconKey.BATTERY_CHARGING
            ActionIconKey.BATTERY_LOW -> CapsuleIconKey.BATTERY_LOW
            ActionIconKey.TIMER -> CapsuleIconKey.TIMER
            ActionIconKey.STOP -> CapsuleIconKey.STOP
            ActionIconKey.DISMISS -> CapsuleIconKey.DISMISS
            ActionIconKey.OPEN -> CapsuleIconKey.OPEN
            ActionIconKey.PHONE_ACCEPT -> CapsuleIconKey.PHONE_ACCEPT
            ActionIconKey.PHONE_END -> CapsuleIconKey.PHONE_END
            ActionIconKey.WIFI -> CapsuleIconKey.WIFI
            ActionIconKey.BLUETOOTH -> CapsuleIconKey.BLUETOOTH
            ActionIconKey.FLASHLIGHT -> CapsuleIconKey.FLASHLIGHT
            ActionIconKey.DOWNLOAD -> CapsuleIconKey.DOWNLOAD
            ActionIconKey.ALARM -> CapsuleIconKey.ALARM
            ActionIconKey.NAVIGATION -> CapsuleIconKey.NAVIGATION
            ActionIconKey.VOLUME_OFF -> CapsuleIconKey.VOLUME_OFF
            ActionIconKey.VOLUME_UP -> CapsuleIconKey.VOLUME_UP
            ActionIconKey.AIRPLANE -> CapsuleIconKey.AIRPLANE
            ActionIconKey.DND -> CapsuleIconKey.DND
            ActionIconKey.USB -> CapsuleIconKey.USB
            ActionIconKey.REPLY -> CapsuleIconKey.REPLY
            ActionIconKey.CHECK -> CapsuleIconKey.CHECK
            ActionIconKey.RECORD -> CapsuleIconKey.RECORD
        }
}
