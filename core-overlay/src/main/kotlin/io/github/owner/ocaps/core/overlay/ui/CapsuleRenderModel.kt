package io.github.owner.ocaps.core.overlay.ui

import io.github.owner.ocaps.core.events.IslandVisualState

/**
 * Lightweight action button descriptor rendered in Expanded and QuickActions states.
 */
data class CapsuleActionItem(
    val id: String,
    val label: String,
    val iconKey: CapsuleIconKey,
    val isPrimary: Boolean = false,
)

/**
 * Built-in vector icon identifiers rendered natively in Compose without external assets.
 */
enum class CapsuleIconKey {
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
 * Complete UI snapshot rendered inside the Ocaps capsule overlay.
 */
data class CapsuleRenderModel(
    val visualState: IslandVisualState = IslandVisualState.IDLE,
    val eventId: String? = null,
    val title: String = "Ocaps Ready",
    val subtitle: String = "Tap to expand",
    val badgeText: String? = null,
    val iconKey: CapsuleIconKey = CapsuleIconKey.CAPSULE,
    val accentColorArgb: Long = 0xFF00C896L,
    val progressFraction: Float? = null,
    val showWaveform: Boolean = false,
    val isPlayingWaveform: Boolean = false,
    val actions: List<CapsuleActionItem> = emptyList(),
)
