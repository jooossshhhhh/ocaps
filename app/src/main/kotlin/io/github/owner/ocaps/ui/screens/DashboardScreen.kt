package io.github.owner.ocaps.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.owner.ocaps.core.events.IslandUiState
import io.github.owner.ocaps.core.overlay.cutout.CutoutGeometry
import io.github.owner.ocaps.core.overlay.host.OverlayHostMode
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettings
import io.github.owner.ocaps.setup.PermissionStatusSnapshot

/**
 * Home dashboard displaying overlay status, quick-test capsule triggers, cutout details,
 * and shortcuts to calibration and onboarding setup.
 */
@Composable
fun DashboardScreen(
    settings: OverlaySettings,
    cutout: CutoutGeometry,
    hostMode: OverlayHostMode,
    islandState: IslandUiState,
    permissions: PermissionStatusSnapshot,
    actions: DashboardActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        DashboardHeaderCard(
            enabled = settings.overlayEnabled,
            hostMode = hostMode,
            onToggleEnabled = actions.onToggleOverlay,
            onStartService = actions.onStartService,
        )

        if (!permissions.isFullyReadyForColorOs) {
            SetupStatusBannerCard(
                permissions = permissions,
                onOpenSetupGuide = actions.onOpenSetupGuide,
                onOpenBatteryGuide = actions.onOpenBatteryGuide,
            )
        }

        CutoutSummaryCard(
            cutout = cutout,
            islandState = islandState,
            onOpenCalibration = actions.onOpenCalibration,
            onOpenSetupGuide = actions.onOpenSetupGuide,
        )

        CapsuleQuickTestCard(
            onSampleNotification = actions.onSampleNotification,
            onSampleCharging = actions.onSampleCharging,
            onClearEvents = actions.onClearEvents,
        )
    }
}

/**
 * Callback bundle keeping [DashboardScreen] parameter count clean.
 */
data class DashboardActions(
    val onToggleOverlay: (Boolean) -> Unit,
    val onStartService: () -> Unit,
    val onOpenCalibration: () -> Unit,
    val onOpenSetupGuide: () -> Unit,
    val onOpenBatteryGuide: () -> Unit,
    val onSampleNotification: () -> Unit,
    val onSampleCharging: () -> Unit,
    val onClearEvents: () -> Unit,
)

@Composable
private fun SetupStatusBannerCard(
    permissions: PermissionStatusSnapshot,
    onOpenSetupGuide: () -> Unit,
    onOpenBatteryGuide: () -> Unit,
) {
    val missingItems =
        buildList {
            if (!permissions.hasAnyOverlayHost) add("Overlay host")
            if (!permissions.notificationAccessEnabled) add("Notifications")
            if (!permissions.ignoringBatteryOptimizations) add("ColorOS Battery")
        }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Recommended Setup Needed",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Action needed: ${missingItems.joinToString(", ").ifEmpty { "Notification permission" }}",
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onOpenSetupGuide, modifier = Modifier.weight(1f)) {
                    Text("Setup Wizard")
                }
                OutlinedButton(onClick = onOpenBatteryGuide, modifier = Modifier.weight(1f)) {
                    Text("Battery Guide")
                }
            }
        }
    }
}

@Composable
private fun DashboardHeaderCard(
    enabled: Boolean,
    hostMode: OverlayHostMode,
    onToggleEnabled: (Boolean) -> Unit,
    onStartService: () -> Unit,
) {
    val hostText =
        when (hostMode) {
            OverlayHostMode.ACCESSIBILITY -> "Accessibility Overlay (Draws over status bar)"
            OverlayHostMode.APPLICATION_OVERLAY -> "Window Overlay Fallback"
            OverlayHostMode.UNAVAILABLE -> "Permission Needed — open Setup"
        }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ocaps Capsule",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = hostText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = enabled, onCheckedChange = onToggleEnabled)
            }
            Button(onClick = onStartService, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Start / Refresh Overlay Service")
            }
        }
    }
}

@Composable
private fun CutoutSummaryCard(
    cutout: CutoutGeometry,
    islandState: IslandUiState,
    onOpenCalibration: () -> Unit,
    onOpenSetupGuide: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Camera Cutout Alignment",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text =
                    "Source: ${cutout.source.name}  •  " +
                        "X=${cutout.centerXPx.toInt()}px  Y=${cutout.centerYPx.toInt()}px  " +
                        "R=${cutout.radiusPx.toInt()}px",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text =
                    "Capsule state: ${islandState.visualState.name}  •  " +
                        "Queued: ${islandState.queuedEvents.size}",
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = onOpenCalibration, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Calibrate")
                }
                OutlinedButton(onClick = onOpenSetupGuide, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Security, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Setup Guide")
                }
            }
        }
    }
}

@Composable
private fun CapsuleQuickTestCard(
    onSampleNotification: () -> Unit,
    onSampleCharging: () -> Unit,
    onClearEvents: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Preview Capsule States",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onSampleNotification, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Notify")
                }
                FilledTonalButton(onClick = onSampleCharging, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Charge")
                }
                OutlinedButton(onClick = onClearEvents, modifier = Modifier.weight(1f)) {
                    Text("Idle")
                }
            }
        }
    }
}
