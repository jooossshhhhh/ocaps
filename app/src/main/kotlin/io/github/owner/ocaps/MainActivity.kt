package io.github.owner.ocaps

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import dagger.hilt.android.AndroidEntryPoint
import io.github.owner.ocaps.core.events.ActionIconKey
import io.github.owner.ocaps.core.events.ClockHandlingMode
import io.github.owner.ocaps.core.events.IslandAction
import io.github.owner.ocaps.core.events.IslandEvent
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandPayload
import io.github.owner.ocaps.core.events.IslandStateMachine
import io.github.owner.ocaps.core.events.IslandUiState
import io.github.owner.ocaps.core.overlay.cutout.CutoutGeometry
import io.github.owner.ocaps.core.overlay.host.OverlayHostCoordinator
import io.github.owner.ocaps.core.overlay.host.OverlayHostMode
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettingsRepository
import io.github.owner.ocaps.core.overlay.service.OverlayController
import io.github.owner.ocaps.core.overlay.service.OverlayForegroundService
import io.github.owner.ocaps.core.overlay.ui.CutoutCalibrationScreen
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Main launcher activity hosting the Ocaps dashboard and cutout calibration preview.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var overlayController: OverlayController

    @Inject
    lateinit var hostCoordinator: OverlayHostCoordinator

    @Inject
    lateinit var settingsRepository: OverlaySettingsRepository

    @Inject
    lateinit var stateMachine: IslandStateMachine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.attributes =
            window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }

        setContent {
            MaterialTheme {
                OcapsMilestoneShell(
                    overlayController = overlayController,
                    hostCoordinator = hostCoordinator,
                    settingsRepository = settingsRepository,
                    stateMachine = stateMachine,
                    onStartOverlayService = { OverlayForegroundService.start(this) },
                    onOpenAccessibilitySettings = {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                    onOpenOverlaySettings = {
                        val intent =
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                "package:$packageName".toUri(),
                            )
                        startActivity(intent)
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hostCoordinator.refreshCapabilities()
        overlayController.onDisplayChanged()
    }
}

@Composable
private fun OcapsMilestoneShell(
    overlayController: OverlayController,
    hostCoordinator: OverlayHostCoordinator,
    settingsRepository: OverlaySettingsRepository,
    stateMachine: IslandStateMachine,
    onStartOverlayService: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val settings by settingsRepository.settings.collectAsState()
    val cutout by overlayController.cutoutGeometry.collectAsState()
    val hostMode by hostCoordinator.preferredMode.collectAsState()
    val islandState by stateMachine.state.collectAsState()
    var showCalibration by remember { mutableStateOf(false) }

    if (showCalibration) {
        CutoutCalibrationScreen(
            initialCutout = cutout,
            pillPaddingDp = settings.pillPaddingDp,
            clockHandlingMode = settings.clockHandlingMode,
            clockReserveWidthDp = settings.clockReserveWidthDp,
            onSaveCalibration = { calibrated ->
                scope.launch {
                    settingsRepository.saveCalibration(calibrated)
                    overlayController.onDisplayChanged()
                }
                showCalibration = false
            },
            onResetCalibration = {
                scope.launch {
                    settingsRepository.resetCalibration()
                    overlayController.onDisplayChanged()
                }
            },
            onBack = { showCalibration = false },
        )
        return
    }

    Scaffold { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OverlayStatusCard(hostMode, cutout, settings.clockHandlingMode, islandState)
            ServiceAndPermissionControls(
                hostMode = hostMode,
                onStartOverlayService = onStartOverlayService,
                onOpenCalibration = { showCalibration = true },
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onOpenOverlaySettings = onOpenOverlaySettings,
            )
            Spacer(Modifier.height(4.dp))
            CapsulePreviewControls(
                stateMachine = stateMachine,
                onToggleClockMode = {
                    val next =
                        if (settings.clockHandlingMode == ClockHandlingMode.OVERLAP) {
                            ClockHandlingMode.SHIFT
                        } else {
                            ClockHandlingMode.OVERLAP
                        }
                    scope.launch { settingsRepository.setClockHandlingMode(next) }
                },
            )
        }
    }
}

@Composable
private fun OverlayStatusCard(
    hostMode: OverlayHostMode,
    cutout: CutoutGeometry,
    clockMode: ClockHandlingMode,
    islandState: IslandUiState,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "Overlay Host: ${hostMode.name}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text =
                    "Cutout (${cutout.source.name}): " +
                        "X=${cutout.centerXPx.toInt()}px Y=${cutout.centerYPx.toInt()}px " +
                        "R=${cutout.radiusPx.toInt()}px",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "State: ${islandState.visualState.name}  •  Queue: ${islandState.queuedEvents.size}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text("Clock mode: ${clockMode.name}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ServiceAndPermissionControls(
    hostMode: OverlayHostMode,
    onStartOverlayService: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onStartOverlayService, modifier = Modifier.weight(1f)) {
            Text("Start Service")
        }
        FilledTonalButton(onClick = onOpenCalibration, modifier = Modifier.weight(1f)) {
            Text("Calibrate Ring")
        }
    }
    if (hostMode == OverlayHostMode.UNAVAILABLE) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onOpenAccessibilitySettings, modifier = Modifier.weight(1f)) {
                Text("Accessibility")
            }
            OutlinedButton(onClick = onOpenOverlaySettings, modifier = Modifier.weight(1f)) {
                Text("Overlay Fallback")
            }
        }
    }
}

@Composable
private fun CapsulePreviewControls(
    stateMachine: IslandStateMachine,
    onToggleClockMode: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(
            onClick = {
                stateMachine.submit(
                    IslandEvent(
                        id = "demo_notif",
                        type = IslandEventType.NOTIFICATION,
                        ttlMs = 6000L,
                        payload =
                            IslandPayload.Notification(
                                packageName = "io.github.owner.ocaps",
                                appName = "Ocaps",
                                title = "Message preview",
                                subtitle = "Tap pill to expand or swipe up to dismiss",
                            ),
                        actions =
                            listOf(
                                IslandAction("dismiss", "Dismiss", ActionIconKey.DISMISS, isPrimary = true),
                            ),
                    ),
                )
            },
            modifier = Modifier.weight(1f),
        ) {
            Text("Notify")
        }
        FilledTonalButton(
            onClick = {
                stateMachine.submit(
                    IslandEvent(
                        id = "demo_media",
                        type = IslandEventType.MEDIA,
                        ttlMs = null,
                        payload =
                            IslandPayload.Media(
                                packageName = "io.github.owner.ocaps",
                                title = "90Hz Capsule",
                                subtitle = "OPPO A76 Audio Demo",
                                isPlaying = true,
                                positionMs = 45_000L,
                                durationMs = 180_000L,
                            ),
                        actions =
                            listOf(
                                IslandAction("media_pause", "Pause", ActionIconKey.PAUSE, isPrimary = true),
                                IslandAction("dismiss", "Hide", ActionIconKey.DISMISS),
                            ),
                    ),
                )
            },
            modifier = Modifier.weight(1f),
        ) {
            Text("Media")
        }
        OutlinedButton(onClick = onToggleClockMode, modifier = Modifier.weight(1f)) {
            Text("Clock")
        }
    }
}
