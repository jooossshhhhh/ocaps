package io.github.owner.ocaps.core.overlay.preferences

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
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
import io.github.owner.ocaps.core.events.NotificationStyleMode
import io.github.owner.ocaps.core.events.PlayerStyle
import io.github.owner.ocaps.core.events.ThemeMode
import io.github.owner.ocaps.core.overlay.cutout.CutoutCalibration

/**
 * DataStore key definitions and pure serialization helpers for [OverlaySettings].
 */
@Suppress("TooManyFunctions")
internal object OverlaySettingsCodec {
    val KEY_OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
    val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")

    // Placement
    val KEY_PILL_PADDING_DP = floatPreferencesKey("pill_padding_dp")
    val KEY_HORIZONTAL_OFFSET_DP = floatPreferencesKey("horizontal_offset_dp")
    val KEY_VERTICAL_OFFSET_DP = floatPreferencesKey("vertical_offset_dp")
    val KEY_ACTIVE_EXTRA_WIDTH_DP = floatPreferencesKey("active_extra_width_dp")
    val KEY_ACTIVE_EXTRA_HEIGHT_DP = floatPreferencesKey("active_extra_height_dp")
    val KEY_EXPANDED_WIDTH_PCT = intPreferencesKey("expanded_width_pct")
    val KEY_EXPANDED_MAX_HEIGHT_DP = intPreferencesKey("expanded_max_height_dp")
    val KEY_CONTENT_SCALE_PCT = intPreferencesKey("content_scale_pct")
    val KEY_COMPACT_CORNER_DP = floatPreferencesKey("compact_corner_dp")
    val KEY_EXPANDED_CORNER_DP = floatPreferencesKey("expanded_corner_dp")
    val KEY_EXPAND_BELOW_STATUS = booleanPreferencesKey("expand_below_status")
    val KEY_CLOCK_HANDLING = stringPreferencesKey("clock_handling_mode")
    val KEY_CLOCK_RESERVE_DP = floatPreferencesKey("clock_reserve_dp")

    // Appearance
    val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    val KEY_CAPSULE_MATERIAL = stringPreferencesKey("capsule_material")
    val KEY_GLASS_ALPHA = floatPreferencesKey("glass_alpha")
    val KEY_BORDER_STYLE = stringPreferencesKey("border_style")
    val KEY_BORDER_WIDTH_DP = floatPreferencesKey("border_width_dp")
    val KEY_BORDER_COLOR = longPreferencesKey("border_color_argb")
    val KEY_SHADOW_ENABLED = booleanPreferencesKey("shadow_enabled")
    val KEY_PLAYER_STYLE = stringPreferencesKey("player_style")
    val KEY_VINYL_ART = booleanPreferencesKey("vinyl_art_enabled")
    val KEY_PLAYER_BATTERY = booleanPreferencesKey("player_battery_enabled")
    val KEY_GLOW_ENABLED = booleanPreferencesKey("glow_enabled")
    val KEY_GLOW_MODE = stringPreferencesKey("glow_color_mode")
    val KEY_GLOW_COLOR = longPreferencesKey("glow_color_argb")
    val KEY_GLOW_STRENGTH = floatPreferencesKey("glow_strength")
    val KEY_FONT_CHOICE = stringPreferencesKey("font_choice")
    val KEY_FONT_WEIGHT_SHIFT = intPreferencesKey("font_weight_shift")

    // Motion
    val KEY_ANIMATION_STYLE = stringPreferencesKey("animation_style")
    val KEY_ANIMATION_SPEED = floatPreferencesKey("animation_speed")
    val KEY_REDUCE_EFFECTS = booleanPreferencesKey("reduce_effects")
    val KEY_LIVE_EQUALIZER = booleanPreferencesKey("live_equalizer")
    val KEY_EQUALIZER_RATE = stringPreferencesKey("equalizer_rate")
    val KEY_SHAKE_EFFECTS = booleanPreferencesKey("shake_effects")
    val KEY_BATTERY_SAVER_FX = booleanPreferencesKey("battery_saver_fx")

    // Gestures
    val KEY_TAP_ACTION = stringPreferencesKey("gesture_tap")
    val KEY_DOUBLE_TAP_ACTION = stringPreferencesKey("gesture_double_tap")
    val KEY_LONG_PRESS_ACTION = stringPreferencesKey("gesture_long_press")
    val KEY_SWIPE_TRACKS = booleanPreferencesKey("gesture_swipe_tracks")
    val KEY_PULL_EXPAND = booleanPreferencesKey("gesture_pull_expand")
    val KEY_SWIPE_DISMISS = booleanPreferencesKey("gesture_swipe_dismiss")
    val KEY_HAPTICS = booleanPreferencesKey("gesture_haptics")

    // Behavior
    val KEY_IDLE_INDICATOR_ENABLED = booleanPreferencesKey("idle_indicator_enabled")
    val KEY_IDLE_MODE = stringPreferencesKey("idle_display_mode")
    val KEY_IDLE_EXPAND = booleanPreferencesKey("idle_expand_enabled")
    val KEY_IDLE_ACTIONS = stringSetPreferencesKey("idle_quick_actions")
    val KEY_SECOND_BUBBLE = booleanPreferencesKey("second_activity_bubble")
    val KEY_AUTO_COLLAPSE_SEC = intPreferencesKey("auto_collapse_sec")
    val KEY_KEEP_OPEN_OUTSIDE = booleanPreferencesKey("keep_open_outside")
    val KEY_COLLAPSE_SHADE = booleanPreferencesKey("collapse_on_shade")
    val KEY_SCHEDULE_ON = booleanPreferencesKey("schedule_enabled")
    val KEY_SCHEDULE_FROM = intPreferencesKey("schedule_from_hour")
    val KEY_SCHEDULE_TO = intPreferencesKey("schedule_to_hour")
    val KEY_PREFER_MUSIC = booleanPreferencesKey("prefer_music")

    // Feature toggles
    val KEY_FEATURES_DISABLED = stringSetPreferencesKey("features_disabled_set")

    // Auto-hide
    val KEY_HIDE_LANDSCAPE = booleanPreferencesKey("hide_landscape")
    val KEY_HIDE_FULLSCREEN = booleanPreferencesKey("hide_fullscreen")
    val KEY_HIDE_GAMES = booleanPreferencesKey("hide_games")
    val KEY_HIDE_KEYBOARD = booleanPreferencesKey("hide_keyboard")
    val KEY_HIDE_LOCKSCREEN = booleanPreferencesKey("hide_lockscreen")

    // Calibration
    val KEY_IS_CALIBRATED = booleanPreferencesKey("is_calibrated")
    val KEY_CAL_CENTER_X = floatPreferencesKey("cal_center_x_px")
    val KEY_CAL_CENTER_Y = floatPreferencesKey("cal_center_y_px")
    val KEY_CAL_RADIUS = floatPreferencesKey("cal_radius_px")
    val KEY_CAL_REF_WIDTH = intPreferencesKey("cal_ref_width_px")
    val KEY_CAL_REF_HEIGHT = intPreferencesKey("cal_ref_height_px")

    // Notifications
    val KEY_APP_FILTER_MODE = stringPreferencesKey("app_filter_mode")
    val KEY_BLOCKED_PACKAGES = stringSetPreferencesKey("blocked_packages")
    val KEY_ALLOWED_PACKAGES = stringSetPreferencesKey("allowed_packages")
    val KEY_APP_PRIORITIES = stringSetPreferencesKey("app_priorities")
    val KEY_IGNORE_ONGOING = booleanPreferencesKey("ignore_ongoing")
    val KEY_IGNORE_SILENT = booleanPreferencesKey("ignore_silent")
    val KEY_IGNORE_GROUP_SUMMARIES = booleanPreferencesKey("ignore_group_summaries")
    val KEY_RESPECT_DND = booleanPreferencesKey("respect_dnd")
    val KEY_NOTIF_BUTTONS = booleanPreferencesKey("notif_show_buttons")
    val KEY_NOTIF_LINES = intPreferencesKey("notif_max_lines")
    val KEY_NOTIF_DURATION = intPreferencesKey("notif_duration_sec")
    val KEY_NOTIF_DEDUPE = booleanPreferencesKey("notif_skip_duplicates")
    val KEY_NOTIF_IN_APP = booleanPreferencesKey("notif_show_in_app")
    val KEY_NOTIF_STYLE = stringPreferencesKey("notif_style_mode")
    val KEY_NOTIF_ACCENT = longPreferencesKey("notif_accent_argb")
    val KEY_NOTIF_ICON_ACCENT = booleanPreferencesKey("notif_icon_accent")

    fun decode(prefs: Preferences): OverlaySettings =
        OverlaySettings(
            overlayEnabled = prefs[KEY_OVERLAY_ENABLED] ?: true,
            placement = decodePlacement(prefs),
            appearance = decodeAppearance(prefs),
            motion = decodeMotion(prefs),
            gestures = decodeGestures(prefs),
            behavior = decodeBehavior(prefs),
            features = decodeFeatures(prefs),
            autoHide = decodeAutoHide(prefs),
            notificationRules = decodeNotifications(prefs),
            calibration = decodeCalibration(prefs),
            onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
        )

    fun decodePlacement(prefs: Preferences): PlacementSettings =
        PlacementSettings(
            pillPaddingDp = prefs[KEY_PILL_PADDING_DP] ?: 4.0f,
            horizontalOffsetDp = prefs[KEY_HORIZONTAL_OFFSET_DP] ?: 0.0f,
            verticalOffsetDp = prefs[KEY_VERTICAL_OFFSET_DP] ?: 0.0f,
            activeExtraWidthDp = prefs[KEY_ACTIVE_EXTRA_WIDTH_DP] ?: 0.0f,
            activeExtraHeightDp = prefs[KEY_ACTIVE_EXTRA_HEIGHT_DP] ?: 0.0f,
            expandedWidthPercent = prefs[KEY_EXPANDED_WIDTH_PCT] ?: 92,
            expandedMaxHeightDp = prefs[KEY_EXPANDED_MAX_HEIGHT_DP] ?: 260,
            contentScalePercent = prefs[KEY_CONTENT_SCALE_PCT] ?: 100,
            compactCornerRadiusDp = prefs[KEY_COMPACT_CORNER_DP] ?: -1f,
            expandedCornerRadiusDp = prefs[KEY_EXPANDED_CORNER_DP] ?: 28f,
            expandBelowStatusBar = prefs[KEY_EXPAND_BELOW_STATUS] ?: false,
            clockHandlingMode = enumOrDefault(prefs[KEY_CLOCK_HANDLING], ClockHandlingMode.OVERLAP),
            clockReserveWidthDp = prefs[KEY_CLOCK_RESERVE_DP] ?: 52f,
        )

    fun encodePlacement(
        prefs: MutablePreferences,
        p: PlacementSettings,
    ) {
        prefs[KEY_PILL_PADDING_DP] = p.pillPaddingDp.coerceIn(1f, 16f)
        prefs[KEY_HORIZONTAL_OFFSET_DP] = p.horizontalOffsetDp.coerceIn(-60f, 120f)
        prefs[KEY_VERTICAL_OFFSET_DP] = p.verticalOffsetDp.coerceIn(-24f, 60f)
        prefs[KEY_ACTIVE_EXTRA_WIDTH_DP] = p.activeExtraWidthDp.coerceIn(0f, 140f)
        prefs[KEY_ACTIVE_EXTRA_HEIGHT_DP] = p.activeExtraHeightDp.coerceIn(0f, 14f)
        prefs[KEY_EXPANDED_WIDTH_PCT] = p.expandedWidthPercent.coerceIn(65, 100)
        prefs[KEY_EXPANDED_MAX_HEIGHT_DP] = p.expandedMaxHeightDp.coerceIn(180, 420)
        prefs[KEY_CONTENT_SCALE_PCT] = p.contentScalePercent.coerceIn(75, 125)
        prefs[KEY_COMPACT_CORNER_DP] = p.compactCornerRadiusDp.coerceIn(-1f, 36f)
        prefs[KEY_EXPANDED_CORNER_DP] = p.expandedCornerRadiusDp.coerceIn(12f, 44f)
        prefs[KEY_EXPAND_BELOW_STATUS] = p.expandBelowStatusBar
        prefs[KEY_CLOCK_HANDLING] = p.clockHandlingMode.name
        prefs[KEY_CLOCK_RESERVE_DP] = p.clockReserveWidthDp.coerceIn(24f, 120f)
    }

    fun decodeAppearance(prefs: Preferences): AppearanceSettings =
        AppearanceSettings(
            themeMode = enumOrDefault(prefs[KEY_THEME_MODE], ThemeMode.DYNAMIC_YOU),
            capsuleMaterial = enumOrDefault(prefs[KEY_CAPSULE_MATERIAL], CapsuleMaterial.AMOLED_BLACK),
            glassAlpha = prefs[KEY_GLASS_ALPHA] ?: 0.78f,
            borderStyle = enumOrDefault(prefs[KEY_BORDER_STYLE], BorderStyle.SUBTLE),
            borderWidthDp = prefs[KEY_BORDER_WIDTH_DP] ?: 1.0f,
            customBorderColorArgb = prefs[KEY_BORDER_COLOR] ?: 0xFF00C896L,
            shadowEnabled = prefs[KEY_SHADOW_ENABLED] ?: true,
            playerStyle = enumOrDefault(prefs[KEY_PLAYER_STYLE], PlayerStyle.WAVES),
            vinylArtworkEnabled = prefs[KEY_VINYL_ART] ?: true,
            showPlayerBattery = prefs[KEY_PLAYER_BATTERY] ?: true,
            glowEnabled = prefs[KEY_GLOW_ENABLED] ?: true,
            glowColorMode = enumOrDefault(prefs[KEY_GLOW_MODE], GlowColorMode.ARTWORK),
            glowColorArgb = prefs[KEY_GLOW_COLOR] ?: 0xFF00C896L,
            glowStrength = prefs[KEY_GLOW_STRENGTH] ?: 0.6f,
            fontChoice = enumOrDefault(prefs[KEY_FONT_CHOICE], CapsuleFontChoice.SANS_GEOMETRIC),
            fontWeightShift = prefs[KEY_FONT_WEIGHT_SHIFT] ?: 0,
        )

    fun encodeAppearance(
        prefs: MutablePreferences,
        a: AppearanceSettings,
    ) {
        prefs[KEY_THEME_MODE] = a.themeMode.name
        prefs[KEY_CAPSULE_MATERIAL] = a.capsuleMaterial.name
        prefs[KEY_GLASS_ALPHA] = a.glassAlpha.coerceIn(0.45f, 0.95f)
        prefs[KEY_BORDER_STYLE] = a.borderStyle.name
        prefs[KEY_BORDER_WIDTH_DP] = a.borderWidthDp.coerceIn(0.5f, 3.0f)
        prefs[KEY_BORDER_COLOR] = a.customBorderColorArgb
        prefs[KEY_SHADOW_ENABLED] = a.shadowEnabled
        prefs[KEY_PLAYER_STYLE] = a.playerStyle.name
        prefs[KEY_VINYL_ART] = a.vinylArtworkEnabled
        prefs[KEY_PLAYER_BATTERY] = a.showPlayerBattery
        prefs[KEY_GLOW_ENABLED] = a.glowEnabled
        prefs[KEY_GLOW_MODE] = a.glowColorMode.name
        prefs[KEY_GLOW_COLOR] = a.glowColorArgb
        prefs[KEY_GLOW_STRENGTH] = a.glowStrength.coerceIn(0.1f, 1.0f)
        prefs[KEY_FONT_CHOICE] = a.fontChoice.name
        prefs[KEY_FONT_WEIGHT_SHIFT] = a.fontWeightShift.coerceIn(-1, 2)
    }

    fun decodeMotion(prefs: Preferences): MotionSettings =
        MotionSettings(
            animationStyle = enumOrDefault(prefs[KEY_ANIMATION_STYLE], AnimationStyle.BOUNCY),
            animationSpeed = prefs[KEY_ANIMATION_SPEED] ?: 1.0f,
            reduceEffects = prefs[KEY_REDUCE_EFFECTS] ?: false,
            liveEqualizer = prefs[KEY_LIVE_EQUALIZER] ?: true,
            equalizerRate = enumOrDefault(prefs[KEY_EQUALIZER_RATE], EqualizerRate.FPS_60),
            shakeEffects = prefs[KEY_SHAKE_EFFECTS] ?: true,
            batterySaverEffects = prefs[KEY_BATTERY_SAVER_FX] ?: true,
        )

    fun encodeMotion(
        prefs: MutablePreferences,
        m: MotionSettings,
    ) {
        prefs[KEY_ANIMATION_STYLE] = m.animationStyle.name
        prefs[KEY_ANIMATION_SPEED] = m.animationSpeed.coerceIn(0.5f, 1.8f)
        prefs[KEY_REDUCE_EFFECTS] = m.reduceEffects
        prefs[KEY_LIVE_EQUALIZER] = m.liveEqualizer
        prefs[KEY_EQUALIZER_RATE] = m.equalizerRate.name
        prefs[KEY_SHAKE_EFFECTS] = m.shakeEffects
        prefs[KEY_BATTERY_SAVER_FX] = m.batterySaverEffects
    }

    fun decodeGestures(prefs: Preferences): GestureSettings =
        GestureSettings(
            tapAction = enumOrDefault(prefs[KEY_TAP_ACTION], GestureAction.EXPAND),
            doubleTapAction = enumOrDefault(prefs[KEY_DOUBLE_TAP_ACTION], GestureAction.PLAY_PAUSE),
            longPressAction = enumOrDefault(prefs[KEY_LONG_PRESS_ACTION], GestureAction.QUICK_ACTIONS),
            horizontalSwipeTracks = prefs[KEY_SWIPE_TRACKS] ?: true,
            pullDownToExpand = prefs[KEY_PULL_EXPAND] ?: true,
            swipeUpToDismiss = prefs[KEY_SWIPE_DISMISS] ?: true,
            hapticsEnabled = prefs[KEY_HAPTICS] ?: true,
        )

    fun encodeGestures(
        prefs: MutablePreferences,
        g: GestureSettings,
    ) {
        prefs[KEY_TAP_ACTION] = g.tapAction.name
        prefs[KEY_DOUBLE_TAP_ACTION] = g.doubleTapAction.name
        prefs[KEY_LONG_PRESS_ACTION] = g.longPressAction.name
        prefs[KEY_SWIPE_TRACKS] = g.horizontalSwipeTracks
        prefs[KEY_PULL_EXPAND] = g.pullDownToExpand
        prefs[KEY_SWIPE_DISMISS] = g.swipeUpToDismiss
        prefs[KEY_HAPTICS] = g.hapticsEnabled
    }

    fun decodeBehavior(prefs: Preferences): BehaviorSettings {
        val legacyIdle = prefs[KEY_IDLE_INDICATOR_ENABLED]
        val defaultIdle =
            if (legacyIdle == false) IdleDisplayMode.HIDDEN else IdleDisplayMode.HOLE_RING
        val savedActions = prefs[KEY_IDLE_ACTIONS]
        val actions =
            savedActions?.mapNotNull { runCatching { enumValueOf<IdleQuickAction>(it) }.getOrNull() }?.toSet()
                ?: BehaviorSettings().idleQuickActions
        return BehaviorSettings(
            idleDisplayMode = enumOrDefault(prefs[KEY_IDLE_MODE], defaultIdle),
            idleExpandEnabled = prefs[KEY_IDLE_EXPAND] ?: true,
            idleQuickActions = actions,
            secondActivityBubble = prefs[KEY_SECOND_BUBBLE] ?: true,
            autoCollapseSec = prefs[KEY_AUTO_COLLAPSE_SEC] ?: 10,
            keepOpenOnOutsideTouch = prefs[KEY_KEEP_OPEN_OUTSIDE] ?: false,
            collapseOnShade = prefs[KEY_COLLAPSE_SHADE] ?: true,
            scheduleEnabled = prefs[KEY_SCHEDULE_ON] ?: false,
            scheduleFromHour = prefs[KEY_SCHEDULE_FROM] ?: 8,
            scheduleToHour = prefs[KEY_SCHEDULE_TO] ?: 23,
            preferMusic = prefs[KEY_PREFER_MUSIC] ?: false,
        )
    }

    fun encodeBehavior(
        prefs: MutablePreferences,
        b: BehaviorSettings,
    ) {
        prefs[KEY_IDLE_MODE] = b.idleDisplayMode.name
        prefs[KEY_IDLE_INDICATOR_ENABLED] = b.idleDisplayMode != IdleDisplayMode.HIDDEN
        prefs[KEY_IDLE_EXPAND] = b.idleExpandEnabled
        prefs[KEY_IDLE_ACTIONS] = b.idleQuickActions.mapTo(HashSet()) { it.name }
        prefs[KEY_SECOND_BUBBLE] = b.secondActivityBubble
        prefs[KEY_AUTO_COLLAPSE_SEC] = b.autoCollapseSec.coerceIn(0, 60)
        prefs[KEY_KEEP_OPEN_OUTSIDE] = b.keepOpenOnOutsideTouch
        prefs[KEY_COLLAPSE_SHADE] = b.collapseOnShade
        prefs[KEY_SCHEDULE_ON] = b.scheduleEnabled
        prefs[KEY_SCHEDULE_FROM] = b.scheduleFromHour.coerceIn(0, 23)
        prefs[KEY_SCHEDULE_TO] = b.scheduleToHour.coerceIn(0, 23)
        prefs[KEY_PREFER_MUSIC] = b.preferMusic
    }

    fun decodeFeatures(prefs: Preferences): FeatureToggles {
        val off = prefs[KEY_FEATURES_DISABLED].orEmpty()
        return FeatureToggles(
            musicCard = "music" !in off,
            timerCard = "timer" !in off,
            chargingCard = "charging" !in off,
            notificationsCard = "notifications" !in off,
            flashlightCard = "flashlight" !in off,
            downloadsCard = "downloads" !in off,
            navigationCard = "navigation" !in off,
            alarmCard = "alarm" !in off,
            callsCard = "calls" !in off,
            screenRecordingCard = "recording" !in off,
            eventWifi = "ev_wifi" !in off,
            eventBluetooth = "ev_bt" !in off,
            eventRinger = "ev_ringer" !in off,
            eventDnd = "ev_dnd" !in off,
            eventAirplane = "ev_airplane" !in off,
            eventUsb = "ev_usb" !in off,
            eventLowBattery = "ev_low_bat" !in off,
        )
    }

    fun encodeFeatures(
        prefs: MutablePreferences,
        f: FeatureToggles,
    ) {
        val off =
            buildSet {
                if (!f.musicCard) add("music")
                if (!f.timerCard) add("timer")
                if (!f.chargingCard) add("charging")
                if (!f.notificationsCard) add("notifications")
                if (!f.flashlightCard) add("flashlight")
                if (!f.downloadsCard) add("downloads")
                if (!f.navigationCard) add("navigation")
                if (!f.alarmCard) add("alarm")
                if (!f.callsCard) add("calls")
                if (!f.screenRecordingCard) add("recording")
                if (!f.eventWifi) add("ev_wifi")
                if (!f.eventBluetooth) add("ev_bt")
                if (!f.eventRinger) add("ev_ringer")
                if (!f.eventDnd) add("ev_dnd")
                if (!f.eventAirplane) add("ev_airplane")
                if (!f.eventUsb) add("ev_usb")
                if (!f.eventLowBattery) add("ev_low_bat")
            }
        prefs[KEY_FEATURES_DISABLED] = off
    }

    fun decodeAutoHide(prefs: Preferences): AutoHideRules =
        AutoHideRules(
            hideInLandscape = prefs[KEY_HIDE_LANDSCAPE] ?: true,
            hideInFullscreen = prefs[KEY_HIDE_FULLSCREEN] ?: true,
            hideInGames = prefs[KEY_HIDE_GAMES] ?: true,
            hideOnKeyboard = prefs[KEY_HIDE_KEYBOARD] ?: true,
            hideOnLockScreen = prefs[KEY_HIDE_LOCKSCREEN] ?: true,
        )

    fun decodeCalibration(prefs: Preferences): CutoutCalibration =
        CutoutCalibration(
            isCalibrated = prefs[KEY_IS_CALIBRATED] ?: false,
            portraitCenterXPx = prefs[KEY_CAL_CENTER_X] ?: CutoutCalibration.OPPO_A76_CENTER_X_PX,
            portraitCenterYPx = prefs[KEY_CAL_CENTER_Y] ?: CutoutCalibration.OPPO_A76_CENTER_Y_PX,
            portraitRadiusPx = prefs[KEY_CAL_RADIUS] ?: CutoutCalibration.OPPO_A76_RADIUS_PX,
            referenceWidthPx = prefs[KEY_CAL_REF_WIDTH] ?: CutoutCalibration.OPPO_A76_REF_WIDTH_PX,
            referenceHeightPx = prefs[KEY_CAL_REF_HEIGHT] ?: CutoutCalibration.OPPO_A76_REF_HEIGHT_PX,
        )

    fun decodeNotifications(prefs: Preferences): NotificationRules =
        NotificationRules(
            filterMode = enumOrDefault(prefs[KEY_APP_FILTER_MODE], AppFilterMode.BLOCK_LIST),
            blockedPackages = prefs[KEY_BLOCKED_PACKAGES] ?: emptySet(),
            allowedPackages = prefs[KEY_ALLOWED_PACKAGES] ?: emptySet(),
            perAppPriorityBonus = decodePriorities(prefs[KEY_APP_PRIORITIES].orEmpty()),
            ignoreOngoing = prefs[KEY_IGNORE_ONGOING] ?: true,
            ignoreSilent = prefs[KEY_IGNORE_SILENT] ?: true,
            ignoreGroupSummaries = prefs[KEY_IGNORE_GROUP_SUMMARIES] ?: true,
            respectDoNotDisturb = prefs[KEY_RESPECT_DND] ?: true,
            showActionButtons = prefs[KEY_NOTIF_BUTTONS] ?: true,
            maxTextLines = prefs[KEY_NOTIF_LINES] ?: 3,
            displayDurationSec = prefs[KEY_NOTIF_DURATION] ?: 6,
            skipDuplicates = prefs[KEY_NOTIF_DEDUPE] ?: true,
            showFromOpenApp = prefs[KEY_NOTIF_IN_APP] ?: false,
            notificationStyle = enumOrDefault(prefs[KEY_NOTIF_STYLE], NotificationStyleMode.CARD),
            buttonAccentArgb = prefs[KEY_NOTIF_ACCENT] ?: 0xFF00C896L,
            useAppIconAccent = prefs[KEY_NOTIF_ICON_ACCENT] ?: true,
        )

    fun encodeNotifications(
        prefs: MutablePreferences,
        updated: NotificationRules,
    ) {
        prefs[KEY_APP_FILTER_MODE] = updated.filterMode.name
        prefs[KEY_BLOCKED_PACKAGES] = updated.blockedPackages
        prefs[KEY_ALLOWED_PACKAGES] = updated.allowedPackages
        prefs[KEY_APP_PRIORITIES] = encodePriorities(updated.perAppPriorityBonus)
        prefs[KEY_IGNORE_ONGOING] = updated.ignoreOngoing
        prefs[KEY_IGNORE_SILENT] = updated.ignoreSilent
        prefs[KEY_IGNORE_GROUP_SUMMARIES] = updated.ignoreGroupSummaries
        prefs[KEY_RESPECT_DND] = updated.respectDoNotDisturb
        prefs[KEY_NOTIF_BUTTONS] = updated.showActionButtons
        prefs[KEY_NOTIF_LINES] = updated.maxTextLines.coerceIn(1, 6)
        prefs[KEY_NOTIF_DURATION] = updated.displayDurationSec.coerceIn(0, 30)
        prefs[KEY_NOTIF_DEDUPE] = updated.skipDuplicates
        prefs[KEY_NOTIF_IN_APP] = updated.showFromOpenApp
        prefs[KEY_NOTIF_STYLE] = updated.notificationStyle.name
        prefs[KEY_NOTIF_ACCENT] = updated.buttonAccentArgb
        prefs[KEY_NOTIF_ICON_ACCENT] = updated.useAppIconAccent
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(
        raw: String?,
        default: T,
    ): T = raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default

    private fun encodePriorities(map: Map<String, Int>): Set<String> =
        map.entries.mapTo(HashSet()) { "${it.key}:${it.value}" }

    private fun decodePriorities(entries: Set<String>): Map<String, Int> =
        buildMap {
            entries.forEach { entry ->
                val idx = entry.lastIndexOf(':')
                if (idx > 0) {
                    val pkg = entry.substring(0, idx)
                    val score = entry.substring(idx + 1).toIntOrNull()
                    if (score != null) put(pkg, score)
                }
            }
        }
}
