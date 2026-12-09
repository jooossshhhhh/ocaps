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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.owner.ocaps.setup.PermissionStatusSnapshot

/**
 * Focused ColorOS 12+ (OPPO A76) reliability guide covering battery optimization exemption,
 * background activity allowance, auto-start, and locking the app card in Recents.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorOsSetupScreen(
    permissions: PermissionStatusSnapshot,
    callbacks: ColorOsSetupCallbacks,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("ColorOS Battery & Auto-Start") },
                navigationIcon = {
                    IconButton(onClick = callbacks.onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BatteryStatusHeaderCard(permissions.ignoringBatteryOptimizations, callbacks.onRestartOverlayService)

            ColorOsActionCard(
                icon = Icons.Rounded.BatteryChargingFull,
                stepNumber = "Step 1",
                title = "Allow \"No restrictions\" in Battery",
                instructions =
                    "In Android Battery Optimization AND ColorOS Battery Usage -> Ocaps, " +
                        "enable Allow background activity / Don't optimize so ColorOS does not sleep the capsule.",
                primaryButtonLabel =
                    if (permissions.ignoringBatteryOptimizations) {
                        "Standard Exemption Active"
                    } else {
                        "Disable Battery Optimization"
                    },
                onPrimaryClick = callbacks.onRequestIgnoreBatteryOptimization,
                secondaryButtonLabel = "Open ColorOS Battery Settings",
                onSecondaryClick = callbacks.onOpenColorOsBatterySettings,
            )

            ColorOsActionCard(
                icon = Icons.Rounded.PowerSettingsNew,
                stepNumber = "Step 2",
                title = "Enable Auto-start / Startup Manager",
                instructions =
                    "Allows Ocaps to restart its overlay service automatically after reboot or screen-off cleanup.",
                primaryButtonLabel = "Open ColorOS Auto-Start",
                onPrimaryClick = callbacks.onOpenColorOsAutoStart,
                secondaryButtonLabel = "Fallback: Open App Info",
                onSecondaryClick = callbacks.onOpenAppInfo,
            )

            RecentsLockCard(onOpenAppInfo = callbacks.onOpenAppInfo)
        }
    }
}

@Composable
private fun BatteryStatusHeaderCard(
    unrestricted: Boolean,
    onRestartService: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor =
                    if (unrestricted) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
            ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (unrestricted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                )
                Text(
                    text =
                        if (unrestricted) {
                            "Battery optimization is bypassed for Ocaps"
                        } else {
                            "ColorOS can stop Ocaps while optimized"
                        },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Button(onClick = onRestartService, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Start / Restart Overlay Service Now")
            }
        }
    }
}

@Composable
private fun ColorOsActionCard(
    icon: ImageVector,
    stepNumber: String,
    title: String,
    instructions: String,
    primaryButtonLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryButtonLabel: String,
    onSecondaryClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "$stepNumber • $title",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = instructions,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilledTonalButton(onClick = onPrimaryClick, modifier = Modifier.fillMaxWidth()) {
                Text(primaryButtonLabel)
            }
            OutlinedButton(onClick = onSecondaryClick, modifier = Modifier.fillMaxWidth()) {
                Text(secondaryButtonLabel)
            }
        }
    }
}

@Composable
private fun RecentsLockCard(onOpenAppInfo: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Step 3 • Lock Ocaps in Recents",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text =
                    "1. Open your Recent Apps switcher.\n" +
                        "2. Tap the three-dot menu above Ocaps " +
                        "(or swipe slightly down on ColorOS 12).\n" +
                        "3. Select Lock so Clear All does not swipe away the background process.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onOpenAppInfo, modifier = Modifier.fillMaxWidth()) {
                Text("Open App Info (Background / Battery)")
            }
        }
    }
}

/**
 * Callback bundle for [ColorOsSetupScreen].
 */
data class ColorOsSetupCallbacks(
    val onRequestIgnoreBatteryOptimization: () -> Unit,
    val onOpenColorOsBatterySettings: () -> Unit,
    val onOpenColorOsAutoStart: () -> Unit,
    val onOpenAppInfo: () -> Unit,
    val onRestartOverlayService: () -> Unit,
    val onBack: () -> Unit,
)
