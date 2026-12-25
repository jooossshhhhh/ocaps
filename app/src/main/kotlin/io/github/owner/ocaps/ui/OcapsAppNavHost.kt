package io.github.owner.ocaps.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.owner.ocaps.core.overlay.ui.CutoutCalibrationScreen
import io.github.owner.ocaps.setup.PermissionAndOemHelper
import io.github.owner.ocaps.ui.screens.AboutTabScreen
import io.github.owner.ocaps.ui.screens.AnimationsScreen
import io.github.owner.ocaps.ui.screens.AppRulesScreen
import io.github.owner.ocaps.ui.screens.AppearanceTabScreen
import io.github.owner.ocaps.ui.screens.BehaviorScreen
import io.github.owner.ocaps.ui.screens.ColorAndMaterialScreen
import io.github.owner.ocaps.ui.screens.ColorOsSetupCallbacks
import io.github.owner.ocaps.ui.screens.ColorOsSetupScreen
import io.github.owner.ocaps.ui.screens.CutoutDiagnosticsScreen
import io.github.owner.ocaps.ui.screens.DynamicCardsScreen
import io.github.owner.ocaps.ui.screens.EffectsScreen
import io.github.owner.ocaps.ui.screens.FeaturesTabScreen
import io.github.owner.ocaps.ui.screens.GesturesScreen
import io.github.owner.ocaps.ui.screens.HomeTabScreen
import io.github.owner.ocaps.ui.screens.NotificationDiagnosticsScreen
import io.github.owner.ocaps.ui.screens.NotificationSettingsScreen
import io.github.owner.ocaps.ui.screens.OnboardingCallbacks
import io.github.owner.ocaps.ui.screens.OnboardingScreen
import io.github.owner.ocaps.ui.screens.PermissionsScreen
import io.github.owner.ocaps.ui.screens.PlayerAppearanceScreen
import io.github.owner.ocaps.ui.screens.PositionAndSizeScreen
import io.github.owner.ocaps.ui.screens.SettingsSearchScreen
import io.github.owner.ocaps.ui.screens.SizeAndShapeScreen
import io.github.owner.ocaps.ui.screens.SystemEventsScreen
import io.github.owner.ocaps.ui.screens.TimerScreen
import io.github.owner.ocaps.ui.screens.TryItDemoScreen
import io.github.owner.ocaps.ui.screens.TypographyScreen

/**
 * Top-level bottom-bar tabs mirroring a clean 4-section Dynamic Capsule menu hierarchy.
 */
enum class OcapsTab(
    val label: String,
    val icon: ImageVector,
) {
    HOME("Home", Icons.Rounded.Home),
    FEATURES("Features", Icons.Rounded.Widgets),
    APPEARANCE("Appearance", Icons.Rounded.Palette),
    ABOUT("About", Icons.Rounded.Info),
}

/**
 * Sub-screen destinations pushed onto the companion navigation stack.
 */
enum class OcapsDestination {
    PERMISSIONS,
    TRY_IT_LAB,
    TIMER_STUDIO,
    COLOROS_GUIDE,
    DYNAMIC_CARDS,
    NOTIFICATIONS_SETTINGS,
    APP_RULES,
    SYSTEM_EVENTS,
    GESTURES,
    BEHAVIOR,
    POSITION_AND_SIZE,
    DRAG_CALIBRATION,
    SIZE_AND_SHAPE,
    COLOR_AND_MATERIAL,
    PLAYER_APPEARANCE,
    TYPOGRAPHY,
    ANIMATIONS,
    EFFECTS,
    CUTOUT_DIAGNOSTICS,
    NOTIFICATION_DIAGNOSTICS,
    SEARCH,
}

/**
 * Top-level Compose shell hosting the floating 4-tab bottom navigation bar, animated sub-screen
 * stack, setup wizard, and OPPO A76 live calibration routes.
 */
@Suppress("LongMethod")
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
    val permissions by viewModel.permissions.collectAsState()

    var currentTab by rememberSaveable { mutableStateOf(OcapsTab.HOME) }
    var navStack by rememberSaveable { mutableStateOf<List<OcapsDestination>>(emptyList()) }
    var forwardTransition by remember { mutableStateOf(true) }
    var onboardingOverride by remember { mutableStateOf<Boolean?>(null) }

    val push: (OcapsDestination) -> Unit = { dest ->
        forwardTransition = true
        navStack = navStack + dest
    }
    val pop: () -> Unit = {
        forwardTransition = false
        navStack = navStack.dropLast(1)
    }

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.refreshHostCapabilities()
        }
    val bluetoothPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.refreshHostCapabilities()
        }
    val phonePermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.refreshHostCapabilities()
        }

    LaunchedEffect(openBatteryGuideOnLaunch) {
        if (openBatteryGuideOnLaunch) {
            push(OcapsDestination.COLOROS_GUIDE)
            onConsumeBatteryGuideLaunch()
        }
    }

    val shouldShowOnboarding = onboardingOverride ?: (settingsLoaded && !settings.onboardingCompleted)
    if (shouldShowOnboarding) {
        OnboardingScreen(
            permissions = permissions,
            canDismiss = settings.onboardingCompleted || onboardingOverride == true,
            callbacks =
                OnboardingCallbacks(
                    onOpenAccessibilitySettings = { PermissionAndOemHelper.openAccessibilitySettings(context) },
                    onOpenOverlaySettings = { PermissionAndOemHelper.openOverlaySettings(context) },
                    onOpenNotificationAccess = { PermissionAndOemHelper.openNotificationListenerSettings(context) },
                    onRequestPostNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            PermissionAndOemHelper.openAppDetailsSettings(context)
                        }
                    },
                    onOpenColorOsBatteryGuide = {
                        onboardingOverride = false
                        push(OcapsDestination.COLOROS_GUIDE)
                    },
                    onOpenCalibration = {
                        onboardingOverride = false
                        push(OcapsDestination.POSITION_AND_SIZE)
                    },
                    onRefreshStatus = viewModel::refreshHostCapabilities,
                    onCompleteOnboarding = {
                        viewModel.setOnboardingCompleted(true)
                        onboardingOverride = false
                        if (permissions.hasAnyOverlayHost || settings.overlayEnabled) {
                            onStartOverlayService()
                        }
                    },
                    onClose = { onboardingOverride = false },
                ),
            modifier = modifier,
        )
        return
    }

    BackHandler(enabled = navStack.isNotEmpty(), onBack = pop)

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val navKey = navStack.lastOrNull()?.name ?: "TAB_${currentTab.name}"
        AnimatedContent(
            targetState = navKey,
            transitionSpec = {
                if (targetState.startsWith("TAB_") && initialState.startsWith("TAB_")) {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                } else if (forwardTransition) {
                    (slideInHorizontally { it / 4 } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally { -it / 8 } + fadeOut(tween(140)))
                } else {
                    (slideInHorizontally { -it / 8 } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally { it / 4 } + fadeOut(tween(140)))
                }
            },
            label = "ocaps_nav",
        ) { key ->
            val destination = navStack.lastOrNull()
            if (destination == null) {
                OcapsRootTabRouter(
                    tab = currentTab,
                    viewModel = viewModel,
                    onStartOverlayService = onStartOverlayService,
                    onNavigate = push,
                    onOpenSetupWizard = { onboardingOverride = true },
                )
            } else {
                OcapsDestinationRouter(
                    destination = destination,
                    viewModel = viewModel,
                    onBack = pop,
                    onNavigate = push,
                    onStartOverlayService = onStartOverlayService,
                    onRequestPostNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            PermissionAndOemHelper.openAppDetailsSettings(context)
                        }
                    },
                    onRequestBluetooth = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                        } else {
                            PermissionAndOemHelper.openAppDetailsSettings(context)
                        }
                    },
                    onRequestPhoneState = {
                        phonePermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                    },
                )
            }
            // Keep key referenced cleanly
            if (key.isEmpty()) Unit
        }

        AnimatedVisibility(
            visible = navStack.isEmpty(),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            OcapsFloatingBottomBar(
                selected = currentTab,
                onSelect = { currentTab = it },
            )
        }
    }
}

@Composable
private fun OcapsRootTabRouter(
    tab: OcapsTab,
    viewModel: OcapsViewModel,
    onStartOverlayService: () -> Unit,
    onNavigate: (OcapsDestination) -> Unit,
    onOpenSetupWizard: () -> Unit,
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val cutout by viewModel.cutout.collectAsState()
    val hostMode by viewModel.hostMode.collectAsState()
    val islandState by viewModel.islandState.collectAsState()
    val permissions by viewModel.permissions.collectAsState()

    when (tab) {
        OcapsTab.HOME ->
            HomeTabScreen(
                settings = settings,
                cutout = cutout,
                hostMode = hostMode,
                islandState = islandState,
                permissions = permissions,
                onToggleOverlay = viewModel::setOverlayEnabled,
                onStartService = onStartOverlayService,
                onOpenAccessibility = { PermissionAndOemHelper.openAccessibilitySettings(context) },
                onOpenAppInfo = { PermissionAndOemHelper.openAppDetailsSettings(context) },
                onNavigate = onNavigate,
            )

        OcapsTab.FEATURES ->
            FeaturesTabScreen(
                onNavigate = onNavigate,
                onResetAllSettings = viewModel::resetAllSettings,
            )

        OcapsTab.APPEARANCE ->
            AppearanceTabScreen(
                settings = settings,
                cutout = cutout,
                onNavigate = onNavigate,
            )

        OcapsTab.ABOUT ->
            AboutTabScreen(
                onNavigate = onNavigate,
                onOpenSetupWizard = onOpenSetupWizard,
            )
    }
}

@Suppress("LongMethod", "CyclomaticComplexMethod", "LongParameterList")
@Composable
private fun OcapsDestinationRouter(
    destination: OcapsDestination,
    viewModel: OcapsViewModel,
    onBack: () -> Unit,
    onNavigate: (OcapsDestination) -> Unit,
    onStartOverlayService: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onRequestBluetooth: () -> Unit,
    onRequestPhoneState: () -> Unit,
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val cutout by viewModel.cutout.collectAsState()
    val permissions by viewModel.permissions.collectAsState()
    val diagnostics by viewModel.diagnostics.collectAsState()
    val timerSnapshot by viewModel.timerSnapshot.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val appsLoading by viewModel.appsLoading.collectAsState()
    val notifDecisions by viewModel.notificationDecisions.collectAsState()

    when (destination) {
        OcapsDestination.PERMISSIONS ->
            PermissionsScreen(
                permissions = permissions,
                onBack = onBack,
                onOpenAccessibility = { PermissionAndOemHelper.openAccessibilitySettings(context) },
                onOpenOverlay = { PermissionAndOemHelper.openOverlaySettings(context) },
                onOpenNotifications = { PermissionAndOemHelper.openNotificationListenerSettings(context) },
                onRequestPostNotifications = onRequestPostNotifications,
                onRequestBluetooth = onRequestBluetooth,
                onRequestPhoneState = onRequestPhoneState,
                onOpenColorOsGuide = { onNavigate(OcapsDestination.COLOROS_GUIDE) },
                onOpenAppInfo = { PermissionAndOemHelper.openAppDetailsSettings(context) },
            )

        OcapsDestination.TRY_IT_LAB ->
            TryItDemoScreen(
                onTriggerDemo = viewModel::triggerDemo,
                onBack = onBack,
            )

        OcapsDestination.TIMER_STUDIO ->
            SubScreenScaffold(title = "Timer & Stopwatch", onBack = onBack) { innerModifier ->
                TimerScreen(
                    snapshot = timerSnapshot,
                    onStartCountdown = viewModel::startCountdown,
                    onStartStopwatch = viewModel::startStopwatch,
                    onPause = viewModel::pauseTimer,
                    onResume = viewModel::resumeTimer,
                    onStop = viewModel::stopTimer,
                    onRestart = viewModel::restartTimer,
                    modifier = innerModifier,
                )
            }

        OcapsDestination.COLOROS_GUIDE ->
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
                        onOpenColorOsAutoStart = { PermissionAndOemHelper.openColorOsAutoStartSettings(context) },
                        onOpenAppInfo = { PermissionAndOemHelper.openAppDetailsSettings(context) },
                        onRestartOverlayService = onStartOverlayService,
                        onBack = onBack,
                    ),
            )

        OcapsDestination.DYNAMIC_CARDS ->
            DynamicCardsScreen(settings.features, viewModel::updateFeatures, onBack)

        OcapsDestination.NOTIFICATIONS_SETTINGS ->
            NotificationSettingsScreen(settings, viewModel::updateNotificationRules, onNavigate, onBack)

        OcapsDestination.APP_RULES ->
            SubScreenScaffold(title = "Per-App Rules", onBack = onBack) { innerModifier ->
                AppRulesScreen(
                    apps = installedApps,
                    isLoading = appsLoading,
                    rules = settings.notificationRules,
                    onRequestLoad = viewModel::loadInstalledAppsIfNeeded,
                    onFilterModeChange = viewModel::setAppFilterMode,
                    onTogglePackage = viewModel::togglePackageEnabled,
                    onPriorityChange = viewModel::setPackagePriorityBonus,
                    modifier = innerModifier,
                )
            }

        OcapsDestination.SYSTEM_EVENTS ->
            SystemEventsScreen(settings.features, viewModel::updateFeatures, onBack)

        OcapsDestination.GESTURES ->
            GesturesScreen(settings.gestures, viewModel::updateGestures, onBack)

        OcapsDestination.BEHAVIOR ->
            BehaviorScreen(settings, viewModel::updateBehavior, viewModel::updateAutoHide, onBack)

        OcapsDestination.POSITION_AND_SIZE ->
            PositionAndSizeScreen(
                settings = settings,
                cutout = cutout,
                onLiveCalibrationToggle = viewModel::setLiveCalibrationMode,
                onUpdatePlacement = viewModel::updatePlacement,
                onSaveCalibration = viewModel::saveCalibration,
                onApplyOppoA76Preset = viewModel::applyOppoA76Preset,
                onResetCalibration = viewModel::resetCalibration,
                onOpenDragCanvas = { onNavigate(OcapsDestination.DRAG_CALIBRATION) },
                onBack = onBack,
            )

        OcapsDestination.DRAG_CALIBRATION ->
            CutoutCalibrationScreen(
                initialCutout = cutout,
                pillPaddingDp = settings.pillPaddingDp,
                clockHandlingMode = settings.clockHandlingMode,
                clockReserveWidthDp = settings.clockReserveWidthDp,
                onSaveCalibration = {
                    viewModel.saveCalibration(it)
                    onBack()
                },
                onResetCalibration = viewModel::resetCalibration,
                onBack = onBack,
            )

        OcapsDestination.SIZE_AND_SHAPE ->
            SizeAndShapeScreen(settings, viewModel::updatePlacement, onBack)

        OcapsDestination.COLOR_AND_MATERIAL ->
            ColorAndMaterialScreen(settings, viewModel::updateAppearance, onBack)

        OcapsDestination.PLAYER_APPEARANCE ->
            PlayerAppearanceScreen(settings, viewModel::updateAppearance, onBack)

        OcapsDestination.TYPOGRAPHY ->
            TypographyScreen(settings, viewModel::updateAppearance, onBack)

        OcapsDestination.ANIMATIONS ->
            AnimationsScreen(settings, viewModel::updateMotion, viewModel::updatePlacement, onBack)

        OcapsDestination.EFFECTS ->
            EffectsScreen(settings, viewModel::updateMotion, viewModel::updateAppearance, onBack)

        OcapsDestination.CUTOUT_DIAGNOSTICS ->
            CutoutDiagnosticsScreen(
                diagnostics = diagnostics,
                onRefresh = viewModel::refreshHostCapabilities,
                onApplyOppoA76Preset = viewModel::applyOppoA76Preset,
                onOpenPositionStudio = { onNavigate(OcapsDestination.POSITION_AND_SIZE) },
                onBack = onBack,
            )

        OcapsDestination.NOTIFICATION_DIAGNOSTICS ->
            NotificationDiagnosticsScreen(
                decisions = notifDecisions,
                onClear = viewModel::clearNotificationDecisions,
                onBack = onBack,
            )

        OcapsDestination.SEARCH ->
            SettingsSearchScreen(
                onSelect = { dest ->
                    onBack()
                    onNavigate(dest)
                },
                onBack = onBack,
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubScreenScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        content(Modifier.padding(innerPadding))
    }
}

@Composable
private fun OcapsFloatingBottomBar(
    selected: OcapsTab,
    onSelect: (OcapsTab) -> Unit,
) {
    Surface(
        modifier =
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OcapsTab.entries.forEach { tab ->
                val isSelected = tab == selected
                val pillColor by animateColorAsState(
                    targetValue =
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    animationSpec = tween(200),
                    label = "tab_pill",
                )
                val iconTint =
                    if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelect(tab) }
                            .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(width = 52.dp, height = 30.dp)
                                .clip(CircleShape)
                                .background(pillColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(tab.icon, contentDescription = tab.label, tint = iconTint, modifier = Modifier.size(21.dp))
                    }
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color =
                            if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                    )
                }
            }
        }
    }
}
