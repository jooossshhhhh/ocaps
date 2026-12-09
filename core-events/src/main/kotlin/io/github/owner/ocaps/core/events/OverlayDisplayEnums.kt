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

    /** Expanded card anchored at the left hole edge, dropping downward and expanding rightward. */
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
 * Spring motion preset controlling capsule expand/collapse damping and stiffness.
 */
enum class AnimationStyle {
    BOUNCY,
    SMOOTH,
    SNAPPY,
}

/**
 * App-wide theme preference for the capsule and companion UI.
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED_CAPSULE,
}
