package io.github.owner.ocaps.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.owner.ocaps.core.events.ActionIconKey
import io.github.owner.ocaps.core.events.AnimationStyle
import io.github.owner.ocaps.core.events.AppFilterMode
import io.github.owner.ocaps.core.events.ClockHandlingMode
import io.github.owner.ocaps.core.events.IslandAction
import io.github.owner.ocaps.core.events.IslandEvent
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandPayload
import io.github.owner.ocaps.core.events.IslandStateMachine
import io.github.owner.ocaps.core.events.IslandUiState
import io.github.owner.ocaps.core.events.NotificationRules
import io.github.owner.ocaps.core.events.ThemeMode
import io.github.owner.ocaps.core.overlay.cutout.CutoutCalibration
import io.github.owner.ocaps.core.overlay.cutout.CutoutGeometry
import io.github.owner.ocaps.core.overlay.host.OverlayHostCoordinator
import io.github.owner.ocaps.core.overlay.host.OverlayHostMode
import io.github.owner.ocaps.core.overlay.preferences.AutoHideRules
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettings
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettingsRepository
import io.github.owner.ocaps.core.overlay.service.OverlayController
import io.github.owner.ocaps.feature.timer.TimerEngine
import io.github.owner.ocaps.feature.timer.TimerSnapshot
import io.github.owner.ocaps.setup.PermissionAndOemHelper
import io.github.owner.ocaps.setup.PermissionStatusSnapshot
import io.github.owner.ocaps.ui.apps.InstalledAppInfo
import io.github.owner.ocaps.ui.apps.InstalledAppsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Shared application-level ViewModel connecting Ocaps screens to settings, cutout calibration,
 * timer controls, installed app rules, and live capsule preview triggers.
 */
@HiltViewModel
@Suppress("TooManyFunctions")
class OcapsViewModel
    @Inject
    constructor(
        @param:ApplicationContext private val appContext: Context,
        private val settingsRepository: OverlaySettingsRepository,
        private val overlayController: OverlayController,
        private val hostCoordinator: OverlayHostCoordinator,
        private val stateMachine: IslandStateMachine,
        private val timerEngine: TimerEngine,
        private val installedAppsRepository: InstalledAppsRepository,
    ) : ViewModel() {
        val settings: StateFlow<OverlaySettings> = settingsRepository.settings
        val settingsLoaded: StateFlow<Boolean> = settingsRepository.isLoaded
        val cutout: StateFlow<CutoutGeometry> = overlayController.cutoutGeometry
        val hostMode: StateFlow<OverlayHostMode> = hostCoordinator.preferredMode
        val islandState: StateFlow<IslandUiState> = stateMachine.state
        val timerSnapshot: StateFlow<TimerSnapshot> = timerEngine.snapshot

        private val _permissions =
            MutableStateFlow(PermissionAndOemHelper.inspectPermissions(appContext))
        val permissions: StateFlow<PermissionStatusSnapshot> = _permissions.asStateFlow()

        private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
        val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

        private val _appsLoading = MutableStateFlow(false)
        val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

        fun refreshHostCapabilities() {
            hostCoordinator.refreshCapabilities()
            overlayController.onDisplayChanged()
            _permissions.value = PermissionAndOemHelper.inspectPermissions(appContext)
        }

        fun loadInstalledAppsIfNeeded() {
            if (_installedApps.value.isNotEmpty() || _appsLoading.value) return
            viewModelScope.launch {
                _appsLoading.value = true
                _installedApps.value = installedAppsRepository.loadLaunchableApps()
                _appsLoading.value = false
            }
        }

        fun setOverlayEnabled(enabled: Boolean) {
            viewModelScope.launch { settingsRepository.setOverlayEnabled(enabled) }
        }

        fun setIdleIndicatorEnabled(enabled: Boolean) {
            viewModelScope.launch { settingsRepository.setIdleIndicatorEnabled(enabled) }
        }

        fun setPillPaddingDp(paddingDp: Float) {
            viewModelScope.launch { settingsRepository.setPillPaddingDp(paddingDp) }
        }

        fun setPositionOffsets(
            horizontalDp: Float,
            verticalDp: Float,
        ) {
            viewModelScope.launch { settingsRepository.setPositionOffsets(horizontalDp, verticalDp) }
        }

        fun setClockHandlingMode(mode: ClockHandlingMode) {
            viewModelScope.launch { settingsRepository.setClockHandlingMode(mode) }
        }

        fun setClockReserveWidthDp(widthDp: Float) {
            viewModelScope.launch { settingsRepository.setClockReserveWidthDp(widthDp) }
        }

        fun setAnimationStyle(style: AnimationStyle) {
            viewModelScope.launch { settingsRepository.setAnimationStyle(style) }
        }

        fun setAnimationSpeed(speed: Float) {
            viewModelScope.launch { settingsRepository.setAnimationSpeed(speed) }
        }

        fun setThemeMode(mode: ThemeMode) {
            viewModelScope.launch { settingsRepository.setThemeMode(mode) }
        }

        fun updateAutoHide(transform: (AutoHideRules) -> AutoHideRules) {
            viewModelScope.launch { settingsRepository.updateAutoHide(transform) }
        }

        fun updateNotificationRules(transform: (NotificationRules) -> NotificationRules) {
            viewModelScope.launch { settingsRepository.updateNotificationRules(transform) }
        }

        fun setAppFilterMode(mode: AppFilterMode) {
            updateNotificationRules { it.copy(filterMode = mode) }
        }

        fun togglePackageEnabled(
            packageName: String,
            enabled: Boolean,
        ) {
            updateNotificationRules { current ->
                when (current.filterMode) {
                    AppFilterMode.BLOCK_LIST -> {
                        val updated =
                            if (enabled) {
                                current.blockedPackages - packageName
                            } else {
                                current.blockedPackages + packageName
                            }
                        current.copy(blockedPackages = updated)
                    }

                    AppFilterMode.ALLOW_LIST -> {
                        val updated =
                            if (enabled) {
                                current.allowedPackages + packageName
                            } else {
                                current.allowedPackages - packageName
                            }
                        current.copy(allowedPackages = updated)
                    }
                }
            }
        }

        fun setPackagePriorityBonus(
            packageName: String,
            bonus: Int,
        ) {
            updateNotificationRules { current ->
                val updated = current.perAppPriorityBonus.toMutableMap()
                if (bonus == 0) {
                    updated.remove(packageName)
                } else {
                    updated[packageName] = bonus
                }
                current.copy(perAppPriorityBonus = updated)
            }
        }

        fun saveCalibration(calibration: CutoutCalibration) {
            viewModelScope.launch {
                settingsRepository.saveCalibration(calibration)
                overlayController.onDisplayChanged()
            }
        }

        fun resetCalibration() {
            viewModelScope.launch {
                settingsRepository.resetCalibration()
                overlayController.onDisplayChanged()
            }
        }

        fun setOnboardingCompleted(completed: Boolean) {
            viewModelScope.launch { settingsRepository.setOnboardingCompleted(completed) }
        }

        fun startCountdown(
            durationMs: Long,
            label: String,
        ) {
            timerEngine.startCountdown(durationMs, label)
        }

        fun startStopwatch(label: String) {
            timerEngine.startStopwatch(label)
        }

        fun pauseTimer() = timerEngine.pause()

        fun resumeTimer() = timerEngine.resume()

        fun stopTimer() = timerEngine.stop()

        fun restartTimer() = timerEngine.restart()

        fun triggerSampleNotification() {
            stateMachine.submit(
                IslandEvent(
                    id = "demo_notif",
                    type = IslandEventType.NOTIFICATION,
                    ttlMs = 6_000L,
                    payload =
                        IslandPayload.Notification(
                            packageName = "io.github.owner.ocaps",
                            appName = "Ocaps",
                            title = "Sample Message",
                            subtitle = "Tap pill to expand, swipe up to dismiss",
                            badgeText = "Now",
                        ),
                    actions =
                        listOf(
                            IslandAction(
                                IslandStateMachine.ACTION_DISMISS,
                                "Dismiss",
                                ActionIconKey.DISMISS,
                                isPrimary = true,
                            ),
                        ),
                ),
            )
        }

        fun triggerSampleCharging() {
            stateMachine.submit(
                IslandEvent(
                    id = "demo_charging",
                    type = IslandEventType.CHARGING,
                    ttlMs = 4_500L,
                    payload =
                        IslandPayload.Charging(
                            batteryPercent = 78,
                            isFastCharging = true,
                            title = "Fast Charging",
                            subtitle = "SuperVOOC active (78%)",
                        ),
                    actions =
                        listOf(
                            IslandAction(
                                id = IslandStateMachine.ACTION_DISMISS,
                                label = "Dismiss",
                                iconKey = ActionIconKey.DISMISS,
                            ),
                        ),
                ),
            )
        }

        fun clearAllEvents() {
            stateMachine.clearAll()
        }
    }
