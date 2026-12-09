package io.github.owner.ocaps.ui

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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import io.github.owner.ocaps.R
import io.github.owner.ocaps.core.overlay.ui.CutoutCalibrationScreen
import io.github.owner.ocaps.ui.screens.AppRulesScreen
import io.github.owner.ocaps.ui.screens.DashboardActions
import io.github.owner.ocaps.ui.screens.DashboardScreen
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
 * Top-level Compose shell hosting bottom-bar tabs and full-screen calibration route.
 */
@Composable
fun OcapsAppShell(
    viewModel: OcapsViewModel,
    onStartOverlayService: () -> Unit,
    onOpenSetupGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsState()
    val cutout by viewModel.cutout.collectAsState()
    var currentTab by remember { mutableStateOf(OcapsTab.HOME) }
    var showCalibration by remember { mutableStateOf(false) }

    if (showCalibration) {
        CutoutCalibrationScreen(
            initialCutout = cutout,
            pillPaddingDp = settings.pillPaddingDp,
            clockHandlingMode = settings.clockHandlingMode,
            clockReserveWidthDp = settings.clockReserveWidthDp,
            onSaveCalibration = {
                viewModel.saveCalibration(it)
                showCalibration = false
            },
            onResetCalibration = { viewModel.resetCalibration() },
            onBack = { showCalibration = false },
        )
        return
    }

    OcapsMainScaffold(
        viewModel = viewModel,
        currentTab = currentTab,
        onTabSelected = { currentTab = it },
        onStartOverlayService = onStartOverlayService,
        onOpenCalibration = { showCalibration = true },
        onOpenSetupGuide = onOpenSetupGuide,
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
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsState()
    val cutout by viewModel.cutout.collectAsState()
    val hostMode by viewModel.hostMode.collectAsState()
    val islandState by viewModel.islandState.collectAsState()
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
                actions =
                    DashboardActions(
                        onToggleOverlay = viewModel::setOverlayEnabled,
                        onStartService = onStartOverlayService,
                        onOpenCalibration = onOpenCalibration,
                        onOpenSetupGuide = onOpenSetupGuide,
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
