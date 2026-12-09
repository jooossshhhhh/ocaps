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

/**
 * Maps pure-domain [IslandUiState] snapshots into [CapsuleRenderModel] UI models for Compose.
 */
object IslandRenderMapper {
    fun toRenderModel(state: IslandUiState): CapsuleRenderModel {
        val event =
            state.activeEvent ?: return CapsuleRenderModel(
                visualState =
                    if (state.visualState == IslandVisualState.HIDDEN) {
                        IslandVisualState.HIDDEN
                    } else {
                        IslandVisualState.IDLE
                    },
                eventId = null,
                title = "",
                subtitle = "",
            )
        return toRenderModel(state.visualState, event)
    }

    fun toRenderModel(
        visualState: IslandVisualState,
        event: IslandEvent,
    ): CapsuleRenderModel {
        val payload = event.payload
        val progress =
            when (payload) {
                is IslandPayload.Media -> payload.progressFraction
                is IslandPayload.Timer -> payload.progressFraction
                is IslandPayload.Charging -> payload.batteryPercent.coerceIn(0, 100) / 100f
                is IslandPayload.Notification -> null
            }
        val showWaveform = payload is IslandPayload.Media
        val isPlaying = (payload as? IslandPayload.Media)?.isPlaying == true

        return CapsuleRenderModel(
            visualState = visualState,
            eventId = event.id,
            title = payload.title,
            subtitle = payload.subtitle,
            badgeText = payload.badgeText,
            iconKey = mapIconKey(payload.iconKey),
            accentColorArgb = payload.accentColorArgb,
            progressFraction = progress,
            showWaveform = showWaveform,
            isPlayingWaveform = isPlaying,
            actions = event.actions.map(::mapAction),
        )
    }

    private fun mapAction(action: IslandAction): CapsuleActionItem =
        CapsuleActionItem(
            id = action.id,
            label = action.label,
            iconKey = mapIconKey(action.iconKey),
            isPrimary = action.isPrimary,
        )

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
        }
}
