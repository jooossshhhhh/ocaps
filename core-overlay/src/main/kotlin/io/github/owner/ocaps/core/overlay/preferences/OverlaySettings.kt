package io.github.owner.ocaps.core.overlay.preferences

import io.github.owner.ocaps.core.events.AnimationStyle
import io.github.owner.ocaps.core.events.AppFilterMode
import io.github.owner.ocaps.core.events.BorderStyle
import io.github.owner.ocaps.core.events.CapsuleFontChoice
import io.github.owner.ocaps.core.events.CapsuleMaterial
import io.github.owner.ocaps.core.events.ClockHandlingMode
import io.github.owner.ocaps.core.events.EqualizerRate
import io.github.owner.ocaps.core.events.GestureAction
import io.github.owner.ocaps.core.events.GlowColorMode
import io.github.owner.ocaps.core.events.IdleDisplayMode
import io.github.owner.ocaps.core.events.IdleQuickAction
import io.github.owner.ocaps.core.events.NotificationRules
import io.github.owner.ocaps.core.events.PlayerStyle
import io.github.owner.ocaps.core.events.ThemeMode
import io.github.owner.ocaps.core.overlay.cutout.CutoutCalibration

/**
 * Complete persisted configuration for the Ocaps capsule overlay, OPPO A76 placement,
 * styling, motion, gestures, feature toggles, auto-hide rules, and notification filters.
 */
data class OverlaySettings(
    val overlayEnabled: Boolean = true,
    val placement: PlacementSettings = PlacementSettings(),
    val appearance: AppearanceSettings = AppearanceSettings(),
    val motion: MotionSettings = MotionSettings(),
    val gestures: GestureSettings = GestureSettings(),
    val behavior: BehaviorSettings = BehaviorSettings(),
    val features: FeatureToggles = FeatureToggles(),
    val autoHide: AutoHideRules = AutoHideRules(),
    val notificationRules: NotificationRules = NotificationRules(),
    val calibration: CutoutCalibration = CutoutCalibration(),
    val onboardingCompleted: Boolean = false,
) {
    val idleIndicatorEnabled: Boolean get() = behavior.idleDisplayMode != IdleDisplayMode.HIDDEN
    val pillPaddingDp: Float get() = placement.pillPaddingDp
    val horizontalOffsetDp: Float get() = placement.horizontalOffsetDp
    val verticalOffsetDp: Float get() = placement.verticalOffsetDp
    val clockHandlingMode: ClockHandlingMode get() = placement.clockHandlingMode
    val clockReserveWidthDp: Float get() = placement.clockReserveWidthDp
    val animationStyle: AnimationStyle get() = motion.animationStyle
    val animationSpeed: Float get() = motion.animationSpeed
    val themeMode: ThemeMode get() = appearance.themeMode
    val appFilterMode: AppFilterMode get() = notificationRules.filterMode
}

/**
 * OPPO A76 top-left punch-hole placement, 0.1 dp fine offsets, and card sizing preferences.
 */
data class PlacementSettings(
    val pillPaddingDp: Float = 4.0f,
    val horizontalOffsetDp: Float = 0.0f,
    val verticalOffsetDp: Float = 0.0f,
    val activeExtraWidthDp: Float = 0.0f,
    val activeExtraHeightDp: Float = 0.0f,
    val expandedWidthPercent: Int = 92,
    val expandedMaxHeightDp: Int = 260,
    val contentScalePercent: Int = 100,
    val compactCornerRadiusDp: Float = -1f,
    val expandedCornerRadiusDp: Float = 28f,
    val expandBelowStatusBar: Boolean = false,
    val clockHandlingMode: ClockHandlingMode = ClockHandlingMode.OVERLAP,
    val clockReserveWidthDp: Float = 52f,
)

/**
 * Capsule material, borders, player style, artwork glow, and typography preferences.
 */
data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.DYNAMIC_YOU,
    val capsuleMaterial: CapsuleMaterial = CapsuleMaterial.AMOLED_BLACK,
    val glassAlpha: Float = 0.78f,
    val borderStyle: BorderStyle = BorderStyle.SUBTLE,
    val borderWidthDp: Float = 1.0f,
    val customBorderColorArgb: Long = 0xFF00C896L,
    val shadowEnabled: Boolean = true,
    val playerStyle: PlayerStyle = PlayerStyle.WAVES,
    val vinylArtworkEnabled: Boolean = true,
    val showPlayerBattery: Boolean = true,
    val glowEnabled: Boolean = true,
    val glowColorMode: GlowColorMode = GlowColorMode.ARTWORK,
    val glowColorArgb: Long = 0xFF00C896L,
    val glowStrength: Float = 0.6f,
    val fontChoice: CapsuleFontChoice = CapsuleFontChoice.SANS_GEOMETRIC,
    val fontWeightShift: Int = 0,
)

/**
 * Capsule spring motion, equalizer refresh rate, and 90Hz battery-saving toggles.
 */
data class MotionSettings(
    val animationStyle: AnimationStyle = AnimationStyle.BOUNCY,
    val animationSpeed: Float = 1.0f,
    val reduceEffects: Boolean = false,
    val liveEqualizer: Boolean = true,
    val equalizerRate: EqualizerRate = EqualizerRate.FPS_60,
    val shakeEffects: Boolean = true,
    val batterySaverEffects: Boolean = true,
)

/**
 * Interactive touch, swipe, and haptic response bindings for the capsule.
 */
data class GestureSettings(
    val tapAction: GestureAction = GestureAction.EXPAND,
    val doubleTapAction: GestureAction = GestureAction.PLAY_PAUSE,
    val longPressAction: GestureAction = GestureAction.QUICK_ACTIONS,
    val horizontalSwipeTracks: Boolean = true,
    val pullDownToExpand: Boolean = true,
    val swipeUpToDismiss: Boolean = true,
    val hapticsEnabled: Boolean = true,
)

/**
 * Visibility, idle quick panel, secondary bubble, auto-collapse, and active schedule rules.
 */
data class BehaviorSettings(
    val idleDisplayMode: IdleDisplayMode = IdleDisplayMode.HOLE_RING,
    val idleExpandEnabled: Boolean = true,
    val idleQuickActions: Set<IdleQuickAction> =
        setOf(
            IdleQuickAction.TIMER,
            IdleQuickAction.STOPWATCH,
            IdleQuickAction.FLASHLIGHT,
            IdleQuickAction.RINGER,
            IdleQuickAction.DND,
        ),
    val secondActivityBubble: Boolean = true,
    val autoCollapseSec: Int = 10,
    val keepOpenOnOutsideTouch: Boolean = false,
    val collapseOnShade: Boolean = true,
    val scheduleEnabled: Boolean = false,
    val scheduleFromHour: Int = 8,
    val scheduleToHour: Int = 23,
    val preferMusic: Boolean = false,
)

/**
 * Individual switches for dynamic cards and offline system event pulses.
 */
data class FeatureToggles(
    val musicCard: Boolean = true,
    val timerCard: Boolean = true,
    val chargingCard: Boolean = true,
    val notificationsCard: Boolean = true,
    val flashlightCard: Boolean = true,
    val downloadsCard: Boolean = true,
    val navigationCard: Boolean = true,
    val alarmCard: Boolean = true,
    val callsCard: Boolean = true,
    val screenRecordingCard: Boolean = true,
    val eventWifi: Boolean = true,
    val eventBluetooth: Boolean = true,
    val eventRinger: Boolean = true,
    val eventDnd: Boolean = true,
    val eventAirplane: Boolean = true,
    val eventUsb: Boolean = true,
    val eventLowBattery: Boolean = true,
)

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
