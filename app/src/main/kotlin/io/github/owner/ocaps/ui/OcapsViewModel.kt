package io.github.owner.ocaps.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.owner.ocaps.core.events.ActionIconKey
import io.github.owner.ocaps.core.events.AppFilterMode
import io.github.owner.ocaps.core.events.IslandAction
import io.github.owner.ocaps.core.events.IslandEvent
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandPayload
import io.github.owner.ocaps.core.events.IslandStateMachine
import io.github.owner.ocaps.core.events.IslandUiState
import io.github.owner.ocaps.core.events.NotificationRules
import io.github.owner.ocaps.core.overlay.cutout.CutoutCalibration
import io.github.owner.ocaps.core.overlay.cutout.CutoutDiagnostics
import io.github.owner.ocaps.core.overlay.cutout.CutoutGeometry
import io.github.owner.ocaps.core.overlay.host.OverlayHostCoordinator
import io.github.owner.ocaps.core.overlay.host.OverlayHostMode
import io.github.owner.ocaps.core.overlay.preferences.AppearanceSettings
import io.github.owner.ocaps.core.overlay.preferences.AutoHideRules
import io.github.owner.ocaps.core.overlay.preferences.BehaviorSettings
import io.github.owner.ocaps.core.overlay.preferences.FeatureToggles
import io.github.owner.ocaps.core.overlay.preferences.GestureSettings
import io.github.owner.ocaps.core.overlay.preferences.MotionSettings
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettings
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettingsRepository
import io.github.owner.ocaps.core.overlay.preferences.PlacementSettings
import io.github.owner.ocaps.core.overlay.service.IdleQuickActionExecutor
import io.github.owner.ocaps.core.overlay.service.OverlayController
import io.github.owner.ocaps.feature.notifications.NotificationDecisionEntry
import io.github.owner.ocaps.feature.notifications.NotificationIntentStore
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
 * Shared application-level ViewModel connecting all 4 tabs and sub-screens to settings,
 * OPPO A76 cutout calibration & diagnostics, timer controls, app rules, notification logs,
 * and Try-It live capsule demos.
 */
@HiltViewModel
@Suppress("TooManyFunctions", "LongParameterList")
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
        private val notificationIntentStore: NotificationIntentStore,
        private val idleQuickActionExecutor: IdleQuickActionExecutor,
    ) : ViewModel() {
        val settings: StateFlow<OverlaySettings> = settingsRepository.settings
        val settingsLoaded: StateFlow<Boolean> = settingsRepository.isLoaded
        val cutout: StateFlow<CutoutGeometry> = overlayController.cutoutGeometry
        val hostMode: StateFlow<OverlayHostMode> = hostCoordinator.preferredMode
        val islandState: StateFlow<IslandUiState> = stateMachine.state
        val timerSnapshot: StateFlow<TimerSnapshot> = timerEngine.snapshot
        val notificationDecisions: StateFlow<List<NotificationDecisionEntry>> = notificationIntentStore.decisions

        private val _permissions =
            MutableStateFlow(PermissionAndOemHelper.inspectPermissions(appContext))
        val permissions: StateFlow<PermissionStatusSnapshot> = _permissions.asStateFlow()

        private val _diagnostics = MutableStateFlow(overlayController.inspectCutoutDiagnostics())
        val diagnostics: StateFlow<CutoutDiagnostics> = _diagnostics.asStateFlow()

        private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
        val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

        private val _appsLoading = MutableStateFlow(false)
        val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

        fun refreshHostCapabilities() {
            hostCoordinator.refreshCapabilities()
            overlayController.onDisplayChanged()
            _permissions.value = PermissionAndOemHelper.inspectPermissions(appContext)
            _diagnostics.value = overlayController.inspectCutoutDiagnostics()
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

        fun updatePlacement(transform: (PlacementSettings) -> PlacementSettings) {
            viewModelScope.launch { settingsRepository.updatePlacement(transform) }
        }

        fun updateAppearance(transform: (AppearanceSettings) -> AppearanceSettings) {
            viewModelScope.launch { settingsRepository.updateAppearance(transform) }
        }

        fun updateMotion(transform: (MotionSettings) -> MotionSettings) {
            viewModelScope.launch { settingsRepository.updateMotion(transform) }
        }

        fun updateGestures(transform: (GestureSettings) -> GestureSettings) {
            viewModelScope.launch { settingsRepository.updateGestures(transform) }
        }

        fun updateBehavior(transform: (BehaviorSettings) -> BehaviorSettings) {
            viewModelScope.launch { settingsRepository.updateBehavior(transform) }
        }

        fun updateFeatures(transform: (FeatureToggles) -> FeatureToggles) {
            viewModelScope.launch { settingsRepository.updateFeatures(transform) }
        }

        fun updateAutoHide(transform: (AutoHideRules) -> AutoHideRules) {
            viewModelScope.launch { settingsRepository.updateAutoHide(transform) }
        }

        fun updateNotificationRules(transform: (NotificationRules) -> NotificationRules) {
            viewModelScope.launch { settingsRepository.updateNotificationRules(transform) }
        }

        fun setAppFilterMode(mode: AppFilterMode) = updateNotificationRules { it.copy(filterMode = mode) }

        fun togglePackageEnabled(
            packageName: String,
            enabled: Boolean,
        ) {
            updateNotificationRules { current ->
                when (current.filterMode) {
                    AppFilterMode.BLOCK_LIST ->
                        current.copy(
                            blockedPackages =
                                if (enabled) {
                                    current.blockedPackages - packageName
                                } else {
                                    current.blockedPackages +
                                        packageName
                                },
                        )

                    AppFilterMode.ALLOW_LIST ->
                        current.copy(
                            allowedPackages =
                                if (enabled) {
                                    current.allowedPackages + packageName
                                } else {
                                    current.allowedPackages -
                                        packageName
                                },
                        )
                }
            }
        }

        fun setPackagePriorityBonus(
            packageName: String,
            bonus: Int,
        ) {
            updateNotificationRules { current ->
                val updated = current.perAppPriorityBonus.toMutableMap()
                if (bonus == 0) updated.remove(packageName) else updated[packageName] = bonus
                current.copy(perAppPriorityBonus = updated)
            }
        }

        fun setLiveCalibrationMode(enabled: Boolean) {
            overlayController.setLiveCalibrationMode(enabled)
        }

        fun saveCalibration(calibration: CutoutCalibration) {
            viewModelScope.launch {
                settingsRepository.saveCalibration(calibration)
                overlayController.onDisplayChanged()
                _diagnostics.value = overlayController.inspectCutoutDiagnostics()
            }
        }

        fun applyOppoA76Preset() {
            saveCalibration(CutoutCalibration.oppoA76Preset())
            updatePlacement { it.copy(horizontalOffsetDp = 0f, verticalOffsetDp = 0f, pillPaddingDp = 4f) }
        }

        fun resetCalibration() {
            viewModelScope.launch {
                settingsRepository.resetCalibration()
                overlayController.onDisplayChanged()
                _diagnostics.value = overlayController.inspectCutoutDiagnostics()
            }
        }

        fun setOnboardingCompleted(completed: Boolean) {
            viewModelScope.launch { settingsRepository.setOnboardingCompleted(completed) }
        }

        fun resetAllSettings() {
            viewModelScope.launch {
                settingsRepository.resetAllSettings()
                overlayController.onDisplayChanged()
                _diagnostics.value = overlayController.inspectCutoutDiagnostics()
            }
        }

        fun clearNotificationDecisions() = notificationIntentStore.clearDecisions()

        fun startCountdown(
            durationMs: Long,
            label: String,
        ) = timerEngine.startCountdown(durationMs, label)

        fun startStopwatch(label: String) = timerEngine.startStopwatch(label)

        fun pauseTimer() = timerEngine.pause()

        fun resumeTimer() = timerEngine.resume()

        fun stopTimer() = timerEngine.stop()

        fun restartTimer() = timerEngine.restart()

        fun triggerDemo(demoId: String) {
            when (demoId) {
                "notification" -> submitDemoNotification()
                "charging" -> submitDemoCharging()
                "ringer" -> submitDemoRingerShake()
                "media" -> submitDemoMedia()
                "timer" -> timerEngine.startCountdown(60_000L, "Demo Timer")
                "call" -> submitDemoCall()
                "download" -> submitDemoDownload()
                "navigation" -> submitDemoNavigation()
                "alarm" -> submitDemoAlarm()
                "flashlight" -> idleQuickActionExecutor.toggleFlashlight()
                "bubble" -> {
                    submitDemoMedia()
                    timerEngine.startCountdown(90_000L, "Focus")
                }

                "clear" -> stateMachine.clearAll()
            }
        }

        fun clearAllEvents() = stateMachine.clearAll()

        private fun submitDemoNotification() {
            stateMachine.submit(
                IslandEvent(
                    id = "demo_notif",
                    type = IslandEventType.NOTIFICATION,
                    ttlMs = 8_000L,
                    payload =
                        IslandPayload.Notification(
                            packageName = "io.github.owner.ocaps",
                            appName = "Messages",
                            title = "Alex",
                            subtitle = "Hey! The OPPO A76 capsule looks super smooth at 90Hz.",
                            badgeText = "Now",
                            canReply = true,
                            hasMarkRead = true,
                        ),
                    actions =
                        listOf(
                            IslandAction(IslandStateMachine.ACTION_MARK_READ, "Read", ActionIconKey.CHECK),
                            IslandAction(IslandStateMachine.ACTION_DISMISS, "Dismiss", ActionIconKey.DISMISS),
                        ),
                ),
            )
        }

        private fun submitDemoCharging() {
            stateMachine.submit(
                IslandEvent(
                    id = "demo_charging",
                    type = IslandEventType.CHARGING,
                    ttlMs = 5_000L,
                    payload =
                        IslandPayload.Charging(
                            batteryPercent = 78,
                            isFastCharging = true,
                            title = "SuperVOOC 33W",
                            subtitle = "Fast charging active (78%)",
                        ),
                    actions = listOf(IslandAction(IslandStateMachine.ACTION_DISMISS, "Dismiss", ActionIconKey.DISMISS)),
                ),
            )
        }

        private fun submitDemoRingerShake() {
            stateMachine.submit(
                IslandEvent(
                    id = "demo_ringer",
                    type = IslandEventType.SYSTEM_EVENT,
                    ttlMs = 3_500L,
                    payload =
                        IslandPayload.SystemNotice(
                            title = "Silent Mode",
                            subtitle = "Ringer muted",
                            iconKey = ActionIconKey.VOLUME_OFF,
                            accentColorArgb = 0xFFEF4444L,
                            shakeCapsule = true,
                        ),
                ),
            )
        }

        private fun submitDemoMedia() {
            stateMachine.submit(
                IslandEvent(
                    id = "demo_media",
                    type = IslandEventType.MEDIA,
                    ttlMs = null,
                    payload =
                        IslandPayload.Media(
                            packageName = "io.github.owner.ocaps",
                            title = "Midnight City",
                            subtitle = "M83 • Hurry Up, We're Dreaming",
                            isPlaying = true,
                            positionMs = 94_000L,
                            durationMs = 243_000L,
                            badgeText = "1:34",
                            accentColorArgb = 0xFFA855F7L,
                        ),
                    actions =
                        listOf(
                            IslandAction("media_prev", "Prev", ActionIconKey.PREVIOUS),
                            IslandAction("media_play_pause", "Pause", ActionIconKey.PAUSE, isPrimary = true),
                            IslandAction("media_next", "Next", ActionIconKey.NEXT),
                            IslandAction(IslandStateMachine.ACTION_DISMISS, "Close", ActionIconKey.DISMISS),
                        ),
                ),
            )
        }

        private fun submitDemoCall() {
            stateMachine.submit(
                IslandEvent(
                    id = "demo_call",
                    type = IslandEventType.CALL,
                    ttlMs = 7_000L,
                    payload =
                        IslandPayload.Call(
                            callerName = "Jamie Rivera",
                            isIncoming = true,
                            subtitle = "Incoming mobile call",
                            badgeText = "RING",
                        ),
                    actions =
                        listOf(
                            IslandAction(IslandStateMachine.ACTION_DISMISS, "Accept", ActionIconKey.PHONE_ACCEPT, true),
                            IslandAction(IslandStateMachine.ACTION_DISMISS, "Decline", ActionIconKey.PHONE_END),
                        ),
                ),
            )
        }

        private fun submitDemoDownload() {
            stateMachine.submit(
                IslandEvent(
                    id = "demo_download",
                    type = IslandEventType.DOWNLOAD,
                    ttlMs = 6_000L,
                    payload =
                        IslandPayload.Download(
                            appName = "Files",
                            progressPercent = 68,
                            title = "Downloading update",
                            subtitle = "24.8 MB / 36.4 MB",
                        ),
                    actions = listOf(IslandAction(IslandStateMachine.ACTION_DISMISS, "Hide", ActionIconKey.DISMISS)),
                ),
            )
        }

        private fun submitDemoNavigation() {
            stateMachine.submit(
                IslandEvent(
                    id = "demo_nav",
                    type = IslandEventType.NAVIGATION,
                    ttlMs = 6_000L,
                    payload =
                        IslandPayload.Navigation(
                            instruction = "Turn right on Rizal Ave",
                            distanceText = "250 m",
                            etaText = "ETA 12 min • 4.2 km",
                        ),
                    actions = listOf(IslandAction(IslandStateMachine.ACTION_DISMISS, "Dismiss", ActionIconKey.DISMISS)),
                ),
            )
        }

        private fun submitDemoAlarm() {
            stateMachine.submit(
                IslandEvent(
                    id = "demo_alarm",
                    type = IslandEventType.ALARM,
                    ttlMs = 6_000L,
                    payload =
                        IslandPayload.Alarm(
                            wakeTimeLabel = "07:00",
                            remainingLabel = "Sleep 7 h 45 min",
                            sleepFraction = 0.72f,
                        ),
                    actions =
                        listOf(
                            IslandAction(IslandStateMachine.ACTION_DISMISS, "Got it", ActionIconKey.CHECK, true),
                        ),
                ),
            )
        }
    }
