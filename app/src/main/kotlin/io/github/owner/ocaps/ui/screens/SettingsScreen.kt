package io.github.owner.ocaps.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.owner.ocaps.core.events.AnimationStyle
import io.github.owner.ocaps.core.events.ClockHandlingMode
import io.github.owner.ocaps.core.events.NotificationRules
import io.github.owner.ocaps.core.events.ThemeMode
import io.github.owner.ocaps.core.overlay.preferences.AutoHideRules
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettings
import kotlin.math.roundToInt

/**
 * Full configuration screen covering cutout sizing, clock behavior, spring animations,
 * theme selection, auto-hide triggers, and notification defaults.
 */
@Composable
fun SettingsScreen(
    settings: OverlaySettings,
    callbacks: SettingsCallbacks,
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
        GeometrySettingsCard(settings, callbacks)
        AppearanceMotionCard(settings, callbacks)
        AutoHideSettingsCard(settings.autoHide, callbacks.onAutoHideUpdate)
        NotificationDefaultsCard(settings.notificationRules, callbacks.onNotificationRulesUpdate)
    }
}

/**
 * Callback bundle for [SettingsScreen].
 */
data class SettingsCallbacks(
    val onOpenCalibration: () -> Unit,
    val onIdleIndicatorChange: (Boolean) -> Unit,
    val onPillPaddingChange: (Float) -> Unit,
    val onOffsetsChange: (Float, Float) -> Unit,
    val onClockModeChange: (ClockHandlingMode) -> Unit,
    val onClockReserveChange: (Float) -> Unit,
    val onAnimationStyleChange: (AnimationStyle) -> Unit,
    val onAnimationSpeedChange: (Float) -> Unit,
    val onThemeModeChange: (ThemeMode) -> Unit,
    val onAutoHideUpdate: ((AutoHideRules) -> AutoHideRules) -> Unit,
    val onNotificationRulesUpdate: ((NotificationRules) -> NotificationRules) -> Unit,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeometrySettingsCard(
    settings: OverlaySettings,
    callbacks: SettingsCallbacks,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Position & Size", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            LabeledToggleRow("Idle ring around hole", settings.idleIndicatorEnabled, callbacks.onIdleIndicatorChange)

            Text("Hole padding: ${settings.pillPaddingDp.roundToInt()} dp", style = MaterialTheme.typography.bodySmall)
            Slider(
                value = settings.pillPaddingDp,
                onValueChange = callbacks.onPillPaddingChange,
                valueRange = 2f..14f,
            )

            Text(
                text =
                    "Fine offset X=${settings.horizontalOffsetDp.roundToInt()}dp  " +
                        "Y=${settings.verticalOffsetDp.roundToInt()}dp",
                style = MaterialTheme.typography.bodySmall,
            )
            Slider(
                value = settings.horizontalOffsetDp,
                onValueChange = { callbacks.onOffsetsChange(it, settings.verticalOffsetDp) },
                valueRange = -20f..20f,
            )
            Slider(
                value = settings.verticalOffsetDp,
                onValueChange = { callbacks.onOffsetsChange(settings.horizontalOffsetDp, it) },
                valueRange = -12f..24f,
            )

            Text("Status bar clock handling", style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.clockHandlingMode == ClockHandlingMode.OVERLAP,
                    onClick = { callbacks.onClockModeChange(ClockHandlingMode.OVERLAP) },
                    label = { Text("Overlap clock") },
                )
                FilterChip(
                    selected = settings.clockHandlingMode == ClockHandlingMode.SHIFT,
                    onClick = { callbacks.onClockModeChange(ClockHandlingMode.SHIFT) },
                    label = { Text("Shift past clock") },
                )
            }
            if (settings.clockHandlingMode == ClockHandlingMode.SHIFT) {
                Text(
                    "Clock clearance: ${settings.clockReserveWidthDp.roundToInt()} dp",
                    style = MaterialTheme.typography.bodySmall,
                )
                Slider(
                    value = settings.clockReserveWidthDp,
                    onValueChange = callbacks.onClockReserveChange,
                    valueRange = 32f..96f,
                )
            }

            FilledTonalButton(onClick = callbacks.onOpenCalibration, modifier = Modifier.fillMaxWidth()) {
                Text("Open Cutout Calibration")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceMotionCard(
    settings: OverlaySettings,
    callbacks: SettingsCallbacks,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Theme & Motion", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { callbacks.onThemeModeChange(mode) },
                        label = { Text(mode.name.lowercase().replace('_', ' ')) },
                    )
                }
            }
            Text("Spring animation style", style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnimationStyle.entries.forEach { style ->
                    FilterChip(
                        selected = settings.animationStyle == style,
                        onClick = { callbacks.onAnimationStyleChange(style) },
                        label = { Text(style.name.lowercase()) },
                    )
                }
            }
            Text(
                text = "Animation speed: ${(settings.animationSpeed * 100).roundToInt()}%",
                style = MaterialTheme.typography.bodySmall,
            )
            Slider(
                value = settings.animationSpeed,
                onValueChange = callbacks.onAnimationSpeedChange,
                valueRange = 0.6f..1.6f,
            )
        }
    }
}

@Composable
private fun AutoHideSettingsCard(
    autoHide: AutoHideRules,
    onUpdate: ((AutoHideRules) -> AutoHideRules) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Auto-Hide Rules", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            LabeledToggleRow("Hide in landscape", autoHide.hideInLandscape) { v ->
                onUpdate { it.copy(hideInLandscape = v) }
            }
            LabeledToggleRow("Hide in fullscreen video", autoHide.hideInFullscreen) { v ->
                onUpdate { it.copy(hideInFullscreen = v) }
            }
            LabeledToggleRow("Hide in games", autoHide.hideInGames) { v ->
                onUpdate { it.copy(hideInGames = v) }
            }
            LabeledToggleRow("Hide when keyboard is open", autoHide.hideOnKeyboard) { v ->
                onUpdate { it.copy(hideOnKeyboard = v) }
            }
            LabeledToggleRow("Hide on lock screen", autoHide.hideOnLockScreen) { v ->
                onUpdate { it.copy(hideOnLockScreen = v) }
            }
        }
    }
}

@Composable
private fun NotificationDefaultsCard(
    rules: NotificationRules,
    onUpdate: ((NotificationRules) -> NotificationRules) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Notification Filtering",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            LabeledToggleRow("Ignore ongoing notifications", rules.ignoreOngoing) { v ->
                onUpdate { it.copy(ignoreOngoing = v) }
            }
            LabeledToggleRow("Ignore silent notifications", rules.ignoreSilent) { v ->
                onUpdate { it.copy(ignoreSilent = v) }
            }
            LabeledToggleRow("Ignore group summaries", rules.ignoreGroupSummaries) { v ->
                onUpdate { it.copy(ignoreGroupSummaries = v) }
            }
            LabeledToggleRow("Respect Do Not Disturb", rules.respectDoNotDisturb) { v ->
                onUpdate { it.copy(respectDoNotDisturb = v) }
            }
        }
    }
}

@Composable
private fun LabeledToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
