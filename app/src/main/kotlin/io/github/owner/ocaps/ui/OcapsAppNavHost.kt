package io.github.owner.ocaps.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import io.github.owner.ocaps.R
import io.github.owner.ocaps.core.overlay.ui.CutoutCalibrationScreen
import io.github.owner.ocaps.setup.PermissionAndOemHelper
import io.github.owner.ocaps.ui.screens.AppRulesScreen
import io.github.owner.ocaps.ui.screens.ColorOsSetupCallbacks
import io.github.owner.ocaps.ui.screens.ColorOsSetupScreen
import io.github.owner.ocaps.ui.screens.DashboardActions
import io.github.owner.ocaps.ui.screens.DashboardScreen
import io.github.owner.ocaps.ui.screens.OnboardingCallbacks
import io.github.owner.ocaps.ui.screens.OnboardingScreen
import io.github.owner.ocaps.ui.screens.SettingsCallbacks
import io.github.owner.ocaps.ui.screens.SettingsScreen
import io.github.owner.ocaps.ui.screens.TimerScreen

private enum class OcapsTab(
    val label: String,
    val icon: ImageVector,
) {
    HOME("Home", Icons.Rounded.Home),
    TIMER("Timer", Icons.Rounded.Timer),
    APPS("Apps", Icons.Rounded.Apps),
    SETTINGS("Settings", Icons.Rounded.Settings),
}

/**
 * Top-level Compose shell hosting bottom-bar tabs, onboarding wizard, ColorOS battery setup guide,
 * and full-screen camera cutout calibration.
 */
@Composable
fun OcapsAppShell(
    viewModel: OcapsViewModel,
    openBatteryGuideOnLaunch: Boolean,
    onConsumeBatteryGuideLaunch: () -> Unit,
    onStartOverlayService: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val settingsLoaded by viewModel.settingsLoaded.collectAsState()
    val cutout by viewModel.cutout.collectAsState()
    val permissions by viewModel.permissions.collectAsState()
    var currentTab by remember { mutableStateOf(OcapsTab.HOME) }
    var showCalibration by remember { mutableStateOf(false) }
    var showColorOsGuide by remember { mutableStateOf(false) }
    var onboardingOverride by remember { mutableStateOf<Boolean?>(null) }

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.refreshHostCapabilities()
        }

    LaunchedEffect(openBatteryGuideOnLaunch) {
        if (openBatteryGuideOnLaunch) {
            showColorOsGuide = true
            onConsumeBatteryGuideLaunch()
        }
    }

    val shouldShowOnboarding =
        onboardingOverride ?: (settingsLoaded && !settings.onboardingCompleted)

    when {
        showCalibration -> {
            OcapsCalibrationRoute(
                viewModel = viewModel,
                onDismiss = { showCalibration = false },
            )
        }

        showColorOsGuide -> {
            OcapsColorOsRoute(
                permissions = permissions,
                onRestartOverlayService = onStartOverlayService,
                onBack = { showColorOsGuide = false },
                modifier = modifier,
            )
        }

        shouldShowOnboarding -> {
            OcapsOnboardingRoute(
                permissions = permissions,
                canDismiss = settings.onboardingCompleted || onboardingOverride == true,
                overlayEnabledSetting = settings.overlayEnabled,
                onRequestPostNotifications = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        PermissionAndOemHelper.openAppDetailsSettings(context)
                    }
                },
                onOpenColorOsBatteryGuide = { showColorOsGuide = true },
                onOpenCalibration = { showCalibration = true },
                onRefreshStatus = viewModel::refreshHostCapabilities,
                onCompleteOnboarding = {
                    viewModel.setOnboardingCompleted(true)
                    onboardingOverride = false
                    if (permissions.hasAnyOverlayHost || settings.overlayEnabled) {
                        onStartOverlayService()
                    }
                },
                onClose = { onboardingOverride = false },
                modifier = modifier,
            )
        }

        else -> {
            OcapsMainScaffold(
                viewModel = viewModel,
                currentTab = currentTab,
                onTabSelected = { currentTab = it },
                onStartOverlayService = onStartOverlayService,
                onOpenCalibration = { showCalibration = true },
                onOpenSetupGuide = { onboardingOverride = true },
                onOpenBatteryGuide = { showColorOsGuide = true },
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun OcapsCalibrationRoute(
    viewModel: OcapsViewModel,
    onDismiss: () -> Unit,
) {
    val settings by viewModel.settings.collectAsState()
    val cutout by viewModel.cutout.collectAsState()
    CutoutCalibrationScreen(
        initialCutout = cutout,
        pillPaddingDp = settings.pillPaddingDp,
        clockHandlingMode = settings.clockHandlingMode,
        clockReserveWidthDp = settings.clockReserveWidthDp,
        onSaveCalibration = {
            viewModel.saveCalibration(it)
            onDismiss()
        },
        onResetCalibration = { viewModel.resetCalibration() },
        onBack = onDismiss,
    )
}

@Composable
private fun OcapsColorOsRoute(
    permissions: io.github.owner.ocaps.setup.PermissionStatusSnapshot,
    onRestartOverlayService: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    ColorOsSetupScreen(
        permissions = permissions,
        callbacks =
            ColorOsSetupCallbacks(
                onRequestIgnoreBatteryOptimization = {
                    PermissionAndOemHelper.openBatteryOptimizationSettings(context)
                },
                onOpenColorOsBatterySettings = {
                    PermissionAndOemHelper.openColorOsBatterySettings(context)
                },
                onOpenColorOsAutoStart = {
                    PermissionAndOemHelper.openColorOsAutoStartSettings(context)
                },
                onOpenAppInfo = { PermissionAndOemHelper.openAppDetailsSettings(context) },
                onRestartOverlayService = onRestartOverlayService,
                onBack = onBack,
            ),
        modifier = modifier,
    )
}

@Composable
@Suppress("LongParameterList")
private fun OcapsOnboardingRoute(
    permissions: io.github.owner.ocaps.setup.PermissionStatusSnapshot,
    canDismiss: Boolean,
    overlayEnabledSetting: Boolean,
    onRequestPostNotifications: () -> Unit,
    onOpenColorOsBatteryGuide: () -> Unit,
    onOpenCalibration: () -> Unit,
    onRefreshStatus: () -> Unit,
    onCompleteOnboarding: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    OnboardingScreen(
        permissions = permissions,
        canDismiss = canDismiss || overlayEnabledSetting.not() && canDismiss,
        callbacks =
            OnboardingCallbacks(
                onOpenAccessibilitySettings = {
                    PermissionAndOemHelper.openAccessibilitySettings(context)
                },
                onOpenOverlaySettings = {
                    PermissionAndOemHelper.openOverlaySettings(context)
                },
                onOpenNotificationAccess = {
                    PermissionAndOemHelper.openNotificationListenerSettings(context)
                },
                onRequestPostNotifications = onRequestPostNotifications,
                onOpenColorOsBatteryGuide = onOpenColorOsBatteryGuide,
                onOpenCalibration = onOpenCalibration,
                onRefreshStatus = onRefreshStatus,
                onCompleteOnboarding = onCompleteOnboarding,
                onClose = onClose,
            ),
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OcapsMainScaffold(
    viewModel: OcapsViewModel,
    currentTab: OcapsTab,
    onTabSelected: (OcapsTab) -> Unit,
    onStartOverlayService: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenSetupGuide: () -> Unit,
    onOpenBatteryGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold) },
            )
        },
        bottomBar = {
            NavigationBar {
                OcapsTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { onTabSelected(tab) },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        OcapsTabContent(
            viewModel = viewModel,
            currentTab = currentTab,
            onStartOverlayService = onStartOverlayService,
            onOpenCalibration = onOpenCalibration,
            onOpenSetupGuide = onOpenSetupGuide,
            onOpenBatteryGuide = onOpenBatteryGuide,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
private fun OcapsTabContent(
    viewModel: OcapsViewModel,
    currentTab: OcapsTab,
    onStartOverlayService: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenSetupGuide: () -> Unit,
    onOpenBatteryGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsState()
    val cutout by viewModel.cutout.collectAsState()
    val hostMode by viewModel.hostMode.collectAsState()
    val islandState by viewModel.islandState.collectAsState()
    val permissions by viewModel.permissions.collectAsState()
    val timerSnapshot by viewModel.timerSnapshot.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val appsLoading by viewModel.appsLoading.collectAsState()

    when (currentTab) {
        OcapsTab.HOME ->
            DashboardScreen(
                settings = settings,
                cutout = cutout,
                hostMode = hostMode,
                islandState = islandState,
                permissions = permissions,
                actions =
                    DashboardActions(
                        onToggleOverlay = viewModel::setOverlayEnabled,
                        onStartService = onStartOverlayService,
                        onOpenCalibration = onOpenCalibration,
                        onOpenSetupGuide = onOpenSetupGuide,
                        onOpenBatteryGuide = onOpenBatteryGuide,
                        onSampleNotification = viewModel::triggerSampleNotification,
                        onSampleCharging = viewModel::triggerSampleCharging,
                        onClearEvents = viewModel::clearAllEvents,
                    ),
                modifier = modifier,
            )

        OcapsTab.TIMER ->
            TimerScreen(
                snapshot = timerSnapshot,
                onStartCountdown = viewModel::startCountdown,
                onStartStopwatch = viewModel::startStopwatch,
                onPause = viewModel::pauseTimer,
                onResume = viewModel::resumeTimer,
                onStop = viewModel::stopTimer,
                onRestart = viewModel::restartTimer,
                modifier = modifier,
            )

        OcapsTab.APPS ->
            AppRulesScreen(
                apps = installedApps,
                isLoading = appsLoading,
                rules = settings.notificationRules,
                onRequestLoad = viewModel::loadInstalledAppsIfNeeded,
                onFilterModeChange = viewModel::setAppFilterMode,
                onTogglePackage = viewModel::togglePackageEnabled,
                onPriorityChange = viewModel::setPackagePriorityBonus,
                modifier = modifier,
            )

        OcapsTab.SETTINGS ->
            SettingsScreen(
                settings = settings,
                callbacks =
                    SettingsCallbacks(
                        onOpenCalibration = onOpenCalibration,
                        onIdleIndicatorChange = viewModel::setIdleIndicatorEnabled,
                        onPillPaddingChange = viewModel::setPillPaddingDp,
                        onOffsetsChange = viewModel::setPositionOffsets,
                        onClockModeChange = viewModel::setClockHandlingMode,
                        onClockReserveChange = viewModel::setClockReserveWidthDp,
                        onAnimationStyleChange = viewModel::setAnimationStyle,
                        onAnimationSpeedChange = viewModel::setAnimationSpeed,
                        onThemeModeChange = viewModel::setThemeMode,
                        onAutoHideUpdate = viewModel::updateAutoHide,
                        onNotificationRulesUpdate = viewModel::updateNotificationRules,
                    ),
                modifier = modifier,
            )
    }
}
