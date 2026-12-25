package io.github.owner.ocaps.core.overlay.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.owner.ocaps.core.events.AnimationStyle
import io.github.owner.ocaps.core.events.ClockHandlingMode
import io.github.owner.ocaps.core.events.IdleDisplayMode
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
@Suppress("TooManyFunctions")
class OverlaySettingsRepository
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) : NotificationRulesProvider {
        private val dataStore: DataStore<Preferences> = context.ocapsDataStore
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        val settingsFlow: Flow<OverlaySettings> =
            dataStore.data
                .catch { exception ->
                    if (exception is IOException) emit(emptyPreferences()) else throw exception
                }.map(OverlaySettingsCodec::decode)

        val settings: StateFlow<OverlaySettings> =
            settingsFlow.stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = OverlaySettings(),
            )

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
            dataStore.edit { it[OverlaySettingsCodec.KEY_OVERLAY_ENABLED] = enabled }
        }

        suspend fun updatePlacement(transform: (PlacementSettings) -> PlacementSettings) {
            dataStore.edit { prefs ->
                OverlaySettingsCodec.encodePlacement(prefs, transform(OverlaySettingsCodec.decodePlacement(prefs)))
            }
        }

        suspend fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) {
            dataStore.edit { prefs ->
                OverlaySettingsCodec.encodeAppearance(prefs, transform(OverlaySettingsCodec.decodeAppearance(prefs)))
            }
        }

        suspend fun updateMotion(transform: (MotionSettings) -> MotionSettings) {
            dataStore.edit { prefs ->
                OverlaySettingsCodec.encodeMotion(prefs, transform(OverlaySettingsCodec.decodeMotion(prefs)))
            }
        }

        suspend fun updateGestures(transform: (GestureSettings) -> GestureSettings) {
            dataStore.edit { prefs ->
                OverlaySettingsCodec.encodeGestures(prefs, transform(OverlaySettingsCodec.decodeGestures(prefs)))
            }
        }

        suspend fun updateBehavior(transform: (BehaviorSettings) -> BehaviorSettings) {
            dataStore.edit { prefs ->
                OverlaySettingsCodec.encodeBehavior(prefs, transform(OverlaySettingsCodec.decodeBehavior(prefs)))
            }
        }

        suspend fun updateFeatures(transform: (FeatureToggles) -> FeatureToggles) {
            dataStore.edit { prefs ->
                OverlaySettingsCodec.encodeFeatures(prefs, transform(OverlaySettingsCodec.decodeFeatures(prefs)))
            }
        }

        suspend fun updateAutoHide(transform: (AutoHideRules) -> AutoHideRules) {
            dataStore.edit { prefs ->
                val updated = transform(OverlaySettingsCodec.decodeAutoHide(prefs))
                prefs[OverlaySettingsCodec.KEY_HIDE_LANDSCAPE] = updated.hideInLandscape
                prefs[OverlaySettingsCodec.KEY_HIDE_FULLSCREEN] = updated.hideInFullscreen
                prefs[OverlaySettingsCodec.KEY_HIDE_GAMES] = updated.hideInGames
                prefs[OverlaySettingsCodec.KEY_HIDE_KEYBOARD] = updated.hideOnKeyboard
                prefs[OverlaySettingsCodec.KEY_HIDE_LOCKSCREEN] = updated.hideOnLockScreen
            }
        }

        suspend fun updateNotificationRules(transform: (NotificationRules) -> NotificationRules) {
            dataStore.edit { prefs ->
                OverlaySettingsCodec.encodeNotifications(
                    prefs,
                    transform(OverlaySettingsCodec.decodeNotifications(prefs)),
                )
            }
        }

        suspend fun saveCalibration(calibration: CutoutCalibration) {
            dataStore.edit { prefs ->
                prefs[OverlaySettingsCodec.KEY_IS_CALIBRATED] = calibration.isCalibrated
                prefs[OverlaySettingsCodec.KEY_CAL_CENTER_X] = calibration.portraitCenterXPx
                prefs[OverlaySettingsCodec.KEY_CAL_CENTER_Y] = calibration.portraitCenterYPx
                prefs[OverlaySettingsCodec.KEY_CAL_RADIUS] = calibration.portraitRadiusPx
                prefs[OverlaySettingsCodec.KEY_CAL_REF_WIDTH] = calibration.referenceWidthPx
                prefs[OverlaySettingsCodec.KEY_CAL_REF_HEIGHT] = calibration.referenceHeightPx
            }
        }

        suspend fun resetCalibration() {
            dataStore.edit { prefs ->
                prefs[OverlaySettingsCodec.KEY_IS_CALIBRATED] = false
            }
        }

        suspend fun setOnboardingCompleted(completed: Boolean) {
            dataStore.edit { it[OverlaySettingsCodec.KEY_ONBOARDING_COMPLETED] = completed }
        }

        suspend fun resetAllSettings() {
            dataStore.edit { prefs ->
                val keptOnboarding = prefs[OverlaySettingsCodec.KEY_ONBOARDING_COMPLETED] ?: true
                prefs.clear()
                prefs[OverlaySettingsCodec.KEY_ONBOARDING_COMPLETED] = keptOnboarding
            }
        }

        // Convenience helpers preserving existing API ergonomics
        suspend fun setIdleIndicatorEnabled(enabled: Boolean) =
            updateBehavior {
                it.copy(idleDisplayMode = if (enabled) IdleDisplayMode.HOLE_RING else IdleDisplayMode.HIDDEN)
            }

        suspend fun setPillPaddingDp(paddingDp: Float) = updatePlacement { it.copy(pillPaddingDp = paddingDp) }

        suspend fun setPositionOffsets(
            horizontalDp: Float,
            verticalDp: Float,
        ) = updatePlacement { it.copy(horizontalOffsetDp = horizontalDp, verticalOffsetDp = verticalDp) }

        suspend fun setClockHandlingMode(mode: ClockHandlingMode) =
            updatePlacement { it.copy(clockHandlingMode = mode) }

        suspend fun setClockReserveWidthDp(widthDp: Float) = updatePlacement { it.copy(clockReserveWidthDp = widthDp) }

        suspend fun setAnimationStyle(style: AnimationStyle) = updateMotion { it.copy(animationStyle = style) }

        suspend fun setAnimationSpeed(speed: Float) = updateMotion { it.copy(animationSpeed = speed) }

        suspend fun setThemeMode(mode: ThemeMode) = updateAppearance { it.copy(themeMode = mode) }
    }
