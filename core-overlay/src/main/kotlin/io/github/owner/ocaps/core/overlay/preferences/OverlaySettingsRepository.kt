package io.github.owner.ocaps.core.overlay.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.owner.ocaps.core.events.AnimationStyle
import io.github.owner.ocaps.core.events.AppFilterMode
import io.github.owner.ocaps.core.events.ClockHandlingMode
import io.github.owner.ocaps.core.events.NotificationRules
import io.github.owner.ocaps.core.events.NotificationRulesProvider
import io.github.owner.ocaps.core.events.ThemeMode
import io.github.owner.ocaps.core.overlay.cutout.CutoutCalibration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.ocapsDataStore: DataStore<Preferences> by preferencesDataStore(name = "ocaps_settings")

/**
 * DataStore-backed repository persisting [OverlaySettings] and [CutoutCalibration] offline.
 */
@Singleton
class OverlaySettingsRepository
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) : NotificationRulesProvider {
        private val dataStore: DataStore<Preferences> = context.ocapsDataStore
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /**
         * Cold flow of [OverlaySettings] backed by Preferences DataStore.
         */
        val settingsFlow: Flow<OverlaySettings> =
            dataStore.data
                .catch { exception ->
                    if (exception is IOException) {
                        emit(emptyPreferences())
                    } else {
                        throw exception
                    }
                }.map { prefs -> prefs.toOverlaySettings() }

        /**
         * Hot state flow of current [OverlaySettings] for instant synchronous reads by overlay services.
         */
        val settings: StateFlow<OverlaySettings> =
            settingsFlow.stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = OverlaySettings(),
            )

        /**
         * Emits true once Preferences DataStore has loaded its initial snapshot from disk.
         */
        val isLoaded: StateFlow<Boolean> =
            settingsFlow
                .map { true }
                .stateIn(
                    scope = scope,
                    started = SharingStarted.Eagerly,
                    initialValue = false,
                )

        override val rules: StateFlow<NotificationRules> =
            settingsFlow
                .map { it.notificationRules }
                .stateIn(
                    scope = scope,
                    started = SharingStarted.Eagerly,
                    initialValue = NotificationRules(),
                )

        suspend fun setOverlayEnabled(enabled: Boolean) {
            dataStore.edit { it[KEY_OVERLAY_ENABLED] = enabled }
        }

        suspend fun setIdleIndicatorEnabled(enabled: Boolean) {
            dataStore.edit { it[KEY_IDLE_INDICATOR_ENABLED] = enabled }
        }

        suspend fun setPillPaddingDp(paddingDp: Float) {
            dataStore.edit { it[KEY_PILL_PADDING_DP] = paddingDp.coerceIn(1f, 16f) }
        }

        suspend fun setPositionOffsets(
            horizontalDp: Float,
            verticalDp: Float,
        ) {
            dataStore.edit {
                it[KEY_HORIZONTAL_OFFSET_DP] = horizontalDp.coerceIn(-48f, 48f)
                it[KEY_VERTICAL_OFFSET_DP] = verticalDp.coerceIn(-24f, 48f)
            }
        }

        suspend fun setClockHandlingMode(mode: ClockHandlingMode) {
            dataStore.edit { it[KEY_CLOCK_HANDLING] = mode.name }
        }

        suspend fun setClockReserveWidthDp(widthDp: Float) {
            dataStore.edit { it[KEY_CLOCK_RESERVE_DP] = widthDp.coerceIn(24f, 120f) }
        }

        suspend fun setAnimationStyle(style: AnimationStyle) {
            dataStore.edit { it[KEY_ANIMATION_STYLE] = style.name }
        }

        suspend fun setAnimationSpeed(speed: Float) {
            dataStore.edit { it[KEY_ANIMATION_SPEED] = speed.coerceIn(0.5f, 1.8f) }
        }

        suspend fun setThemeMode(mode: ThemeMode) {
            dataStore.edit { it[KEY_THEME_MODE] = mode.name }
        }

        suspend fun updateAutoHide(transform: (AutoHideRules) -> AutoHideRules) {
            dataStore.edit { prefs ->
                val updated = transform(prefs.toAutoHideRules())
                prefs[KEY_HIDE_LANDSCAPE] = updated.hideInLandscape
                prefs[KEY_HIDE_FULLSCREEN] = updated.hideInFullscreen
                prefs[KEY_HIDE_GAMES] = updated.hideInGames
                prefs[KEY_HIDE_KEYBOARD] = updated.hideOnKeyboard
                prefs[KEY_HIDE_LOCKSCREEN] = updated.hideOnLockScreen
            }
        }

        suspend fun saveCalibration(calibration: CutoutCalibration) {
            dataStore.edit { prefs ->
                prefs[KEY_IS_CALIBRATED] = calibration.isCalibrated
                prefs[KEY_CAL_CENTER_X] = calibration.portraitCenterXPx
                prefs[KEY_CAL_CENTER_Y] = calibration.portraitCenterYPx
                prefs[KEY_CAL_RADIUS] = calibration.portraitRadiusPx
                prefs[KEY_CAL_REF_WIDTH] = calibration.referenceWidthPx
                prefs[KEY_CAL_REF_HEIGHT] = calibration.referenceHeightPx
            }
        }

        suspend fun resetCalibration() {
            dataStore.edit { prefs ->
                prefs[KEY_IS_CALIBRATED] = false
            }
        }

        suspend fun setOnboardingCompleted(completed: Boolean) {
            dataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
        }

        suspend fun updateNotificationRules(transform: (NotificationRules) -> NotificationRules) {
            dataStore.edit { prefs ->
                val updated = transform(prefs.toNotificationRules())
                prefs[KEY_APP_FILTER_MODE] = updated.filterMode.name
                prefs[KEY_BLOCKED_PACKAGES] = updated.blockedPackages
                prefs[KEY_ALLOWED_PACKAGES] = updated.allowedPackages
                prefs[KEY_APP_PRIORITIES] = encodePriorities(updated.perAppPriorityBonus)
                prefs[KEY_IGNORE_ONGOING] = updated.ignoreOngoing
                prefs[KEY_IGNORE_SILENT] = updated.ignoreSilent
                prefs[KEY_IGNORE_GROUP_SUMMARIES] = updated.ignoreGroupSummaries
                prefs[KEY_RESPECT_DND] = updated.respectDoNotDisturb
            }
        }

        private fun Preferences.toOverlaySettings(): OverlaySettings =
            OverlaySettings(
                overlayEnabled = this[KEY_OVERLAY_ENABLED] ?: true,
                idleIndicatorEnabled = this[KEY_IDLE_INDICATOR_ENABLED] ?: true,
                pillPaddingDp = this[KEY_PILL_PADDING_DP] ?: 4f,
                horizontalOffsetDp = this[KEY_HORIZONTAL_OFFSET_DP] ?: 0f,
                verticalOffsetDp = this[KEY_VERTICAL_OFFSET_DP] ?: 0f,
                clockHandlingMode = enumValueOrDefault(this[KEY_CLOCK_HANDLING], ClockHandlingMode.OVERLAP),
                clockReserveWidthDp = this[KEY_CLOCK_RESERVE_DP] ?: 52f,
                animationStyle = enumValueOrDefault(this[KEY_ANIMATION_STYLE], AnimationStyle.BOUNCY),
                animationSpeed = this[KEY_ANIMATION_SPEED] ?: 1.0f,
                themeMode = enumValueOrDefault(this[KEY_THEME_MODE], ThemeMode.SYSTEM),
                autoHide = toAutoHideRules(),
                notificationRules = toNotificationRules(),
                calibration =
                    CutoutCalibration(
                        isCalibrated = this[KEY_IS_CALIBRATED] ?: false,
                        portraitCenterXPx = this[KEY_CAL_CENTER_X] ?: 54f,
                        portraitCenterYPx = this[KEY_CAL_CENTER_Y] ?: 48f,
                        portraitRadiusPx = this[KEY_CAL_RADIUS] ?: 24f,
                        referenceWidthPx = this[KEY_CAL_REF_WIDTH] ?: 720,
                        referenceHeightPx = this[KEY_CAL_REF_HEIGHT] ?: 1612,
                    ),
                onboardingCompleted = this[KEY_ONBOARDING_COMPLETED] ?: false,
            )

        private fun Preferences.toAutoHideRules(): AutoHideRules =
            AutoHideRules(
                hideInLandscape = this[KEY_HIDE_LANDSCAPE] ?: true,
                hideInFullscreen = this[KEY_HIDE_FULLSCREEN] ?: true,
                hideInGames = this[KEY_HIDE_GAMES] ?: true,
                hideOnKeyboard = this[KEY_HIDE_KEYBOARD] ?: true,
                hideOnLockScreen = this[KEY_HIDE_LOCKSCREEN] ?: true,
            )

        private fun Preferences.toNotificationRules(): NotificationRules =
            NotificationRules(
                filterMode = enumValueOrDefault(this[KEY_APP_FILTER_MODE], AppFilterMode.BLOCK_LIST),
                blockedPackages = this[KEY_BLOCKED_PACKAGES] ?: emptySet(),
                allowedPackages = this[KEY_ALLOWED_PACKAGES] ?: emptySet(),
                perAppPriorityBonus = decodePriorities(this[KEY_APP_PRIORITIES].orEmpty()),
                ignoreOngoing = this[KEY_IGNORE_ONGOING] ?: true,
                ignoreSilent = this[KEY_IGNORE_SILENT] ?: true,
                ignoreGroupSummaries = this[KEY_IGNORE_GROUP_SUMMARIES] ?: true,
                respectDoNotDisturb = this[KEY_RESPECT_DND] ?: true,
            )

        private companion object {
            val KEY_OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
            val KEY_IDLE_INDICATOR_ENABLED = booleanPreferencesKey("idle_indicator_enabled")
            val KEY_PILL_PADDING_DP = floatPreferencesKey("pill_padding_dp")
            val KEY_HORIZONTAL_OFFSET_DP = floatPreferencesKey("horizontal_offset_dp")
            val KEY_VERTICAL_OFFSET_DP = floatPreferencesKey("vertical_offset_dp")
            val KEY_CLOCK_HANDLING = stringPreferencesKey("clock_handling_mode")
            val KEY_CLOCK_RESERVE_DP = floatPreferencesKey("clock_reserve_dp")
            val KEY_ANIMATION_STYLE = stringPreferencesKey("animation_style")
            val KEY_ANIMATION_SPEED = floatPreferencesKey("animation_speed")
            val KEY_THEME_MODE = stringPreferencesKey("theme_mode")

            val KEY_HIDE_LANDSCAPE = booleanPreferencesKey("hide_landscape")
            val KEY_HIDE_FULLSCREEN = booleanPreferencesKey("hide_fullscreen")
            val KEY_HIDE_GAMES = booleanPreferencesKey("hide_games")
            val KEY_HIDE_KEYBOARD = booleanPreferencesKey("hide_keyboard")
            val KEY_HIDE_LOCKSCREEN = booleanPreferencesKey("hide_lockscreen")

            val KEY_IS_CALIBRATED = booleanPreferencesKey("is_calibrated")
            val KEY_CAL_CENTER_X = floatPreferencesKey("cal_center_x_px")
            val KEY_CAL_CENTER_Y = floatPreferencesKey("cal_center_y_px")
            val KEY_CAL_RADIUS = floatPreferencesKey("cal_radius_px")
            val KEY_CAL_REF_WIDTH = intPreferencesKey("cal_ref_width_px")
            val KEY_CAL_REF_HEIGHT = intPreferencesKey("cal_ref_height_px")

            val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")

            val KEY_APP_FILTER_MODE = stringPreferencesKey("app_filter_mode")
            val KEY_BLOCKED_PACKAGES = stringSetPreferencesKey("blocked_packages")
            val KEY_ALLOWED_PACKAGES = stringSetPreferencesKey("allowed_packages")
            val KEY_APP_PRIORITIES = stringSetPreferencesKey("app_priorities")
            val KEY_IGNORE_ONGOING = booleanPreferencesKey("ignore_ongoing")
            val KEY_IGNORE_SILENT = booleanPreferencesKey("ignore_silent")
            val KEY_IGNORE_GROUP_SUMMARIES = booleanPreferencesKey("ignore_group_summaries")
            val KEY_RESPECT_DND = booleanPreferencesKey("respect_dnd")

            inline fun <reified T : Enum<T>> enumValueOrDefault(
                raw: String?,
                default: T,
            ): T = raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default

            fun encodePriorities(map: Map<String, Int>): Set<String> =
                map.entries.mapTo(HashSet()) { "${it.key}:${it.value}" }

            fun decodePriorities(entries: Set<String>): Map<String, Int> =
                buildMap {
                    entries.forEach { entry ->
                        val idx = entry.lastIndexOf(':')
                        if (idx > 0) {
                            val pkg = entry.substring(0, idx)
                            val score = entry.substring(idx + 1).toIntOrNull()
                            if (score != null) {
                                put(pkg, score)
                            }
                        }
                    }
                }
        }
    }
