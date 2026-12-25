package io.github.owner.ocaps.core.events

/**
 * Visual presentation states of the Ocaps capsule overlay.
 */
enum class IslandVisualState {
    /** Nothing rendered; overlay window is hidden or detached. */
    HIDDEN,

    /** Subtle ring/indicator wrapped concentrically around the punch-hole camera. */
    IDLE,

    /** Compact pill wrapping the camera hole and expanding rightward with concise status. */
    COMPACT,

    /** Expanded card anchored at the left hole edge (or below status bar), expanding right & down. */
    EXPANDED,

    /** Quick-action control card opened via long-press on the capsule. */
    QUICK_ACTIONS,
}

/**
 * Determines how the compact capsule interacts with the ColorOS status bar clock
 * sitting immediately to the right of the top-left camera cutout.
 */
enum class ClockHandlingMode {
    /** Compact pill covers the status bar clock cleanly for a unified capsule silhouette. */
    OVERLAP,

    /** Keeps a camera ring and shifts compact content rightward past the status bar clock. */
    SHIFT,
}

/**
 * Motion preset controlling capsule expand/collapse damping and stiffness.
 */
enum class AnimationStyle {
    BOUNCY,
    JELLY,
    SMOOTH,
    SNAPPY,
    NONE,
}

/**
 * App-wide theme preference for the companion UI and adaptive capsule modes.
 */
enum class ThemeMode {
    SYSTEM,
    DYNAMIC_YOU,
    LIGHT,
    DARK,
    AMOLED_CAPSULE,
}

/**
 * Surface finish for the floating capsule overlay.
 */
enum class CapsuleMaterial {
    SOLID_DARK,
    AMOLED_BLACK,
    ADAPTIVE_LIGHT,
    FROSTED_GLASS,
}

/**
 * Outline border style rendered around the capsule silhouette.
 */
enum class BorderStyle {
    NONE,
    SUBTLE,
    ARTWORK_ACCENT,
    CUSTOM,
}

/**
 * Layout preset for the expanded music player card.
 */
enum class PlayerStyle {
    CLASSIC,
    WAVES,
}

/**
 * Color source for the optional ambient halo glow around the active capsule.
 */
enum class GlowColorMode {
    ARTWORK,
    AMBIENT,
    CUSTOM,
}

/**
 * Refresh cap for continuous capsule animations (equalizer bars, glow pulse).
 */
enum class EqualizerRate(
    val frameDelayMs: Long,
    val label: String,
) {
    FPS_30(33L, "30 Hz (Battery Saver)"),
    FPS_60(16L, "60 Hz (Balanced)"),
    FPS_90(11L, "90 Hz (Native OPPO A76)"),
}

/**
 * Visual presentation when no activity is currently active.
 */
enum class IdleDisplayMode {
    HIDDEN,
    HOLE_RING,
    CLOCK_BATTERY,
}

/**
 * Configurable action bound to a capsule gesture (tap, double-tap, long-press).
 */
enum class GestureAction {
    EXPAND,
    QUICK_ACTIONS,
    OPEN_APP,
    PLAY_PAUSE,
    NEXT_TRACK,
    DISMISS,
    NONE,
}

/**
 * Presentation layout for incoming notification events.
 */
enum class NotificationStyleMode {
    CARD,
    COMPACT_PILL,
}

/**
 * Offline quick-utility tiles available inside the expanded idle capsule panel.
 */
enum class IdleQuickAction {
    TIMER,
    STOPWATCH,
    FLASHLIGHT,
    RINGER,
    DND,
    LOCK_SCREEN,
}

/**
 * Font family option for text rendered inside the capsule.
 */
enum class CapsuleFontChoice {
    SYSTEM,
    SANS_GEOMETRIC,
    ROUNDED,
}
