package io.github.owner.ocaps.core.overlay.preferences

import io.github.owner.ocaps.core.events.AnimationStyle
import io.github.owner.ocaps.core.events.AppFilterMode
import io.github.owner.ocaps.core.events.ClockHandlingMode
import io.github.owner.ocaps.core.events.NotificationRules
import io.github.owner.ocaps.core.events.ThemeMode
import io.github.owner.ocaps.core.overlay.cutout.CutoutCalibration

/**
 * Complete persisted configuration for the Ocaps capsule overlay, auto-hide rules,
 * notification filters, and manual camera calibration.
 */
data class OverlaySettings(
    val overlayEnabled: Boolean = true,
    val idleIndicatorEnabled: Boolean = true,
    val pillPaddingDp: Float = 4f,
    val horizontalOffsetDp: Float = 0f,
    val verticalOffsetDp: Float = 0f,
    val clockHandlingMode: ClockHandlingMode = ClockHandlingMode.OVERLAP,
    val clockReserveWidthDp: Float = 52f,
    val animationStyle: AnimationStyle = AnimationStyle.BOUNCY,
    val animationSpeed: Float = 1.0f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val autoHide: AutoHideRules = AutoHideRules(),
    val notificationRules: NotificationRules = NotificationRules(),
    val calibration: CutoutCalibration = CutoutCalibration(),
    val onboardingCompleted: Boolean = false,
) {
    /** Convenience alias for per-app filter mode in UI bindings. */
    val appFilterMode: AppFilterMode get() = notificationRules.filterMode
}

/**
 * User-configurable triggers that automatically hide the overlay window.
 */
data class AutoHideRules(
    val hideInLandscape: Boolean = true,
    val hideInFullscreen: Boolean = true,
    val hideInGames: Boolean = true,
    val hideOnKeyboard: Boolean = true,
    val hideOnLockScreen: Boolean = true,
)
