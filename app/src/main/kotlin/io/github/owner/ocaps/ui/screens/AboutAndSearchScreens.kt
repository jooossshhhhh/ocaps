package io.github.owner.ocaps.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.owner.ocaps.BuildConfig
import io.github.owner.ocaps.core.overlay.cutout.CutoutDiagnostics
import io.github.owner.ocaps.feature.notifications.NotificationDecisionEntry
import io.github.owner.ocaps.ui.OcapsDestination
import io.github.owner.ocaps.ui.components.OcapsDivider
import io.github.owner.ocaps.ui.components.OcapsNavRow
import io.github.owner.ocaps.ui.components.OcapsPage
import io.github.owner.ocaps.ui.components.OcapsSectionHeader
import io.github.owner.ocaps.ui.components.OcapsSettingsGroup
import io.github.owner.ocaps.ui.theme.CategoryTileColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * About tab: version card, OPPO A76 cutout diagnostics, notification filter log, setup guides,
 * and offline Apache-2.0 privacy summary.
 */
@Suppress("LongMethod")
@Composable
fun AboutTabScreen(
    onNavigate: (OcapsDestination) -> Unit,
    onOpenSetupWizard: () -> Unit,
) {
    OcapsPage(title = "About") {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Ocaps • OPPO Capsule",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text =
                        "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • " +
                            "Apache-2.0 Open Source",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text =
                        "Designed clean-room for the OPPO A76 (CPH2375) 6.56\" 720×1612 90Hz " +
                            "top-left punch-hole display with strictly zero INTERNET permission.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        OcapsSectionHeader("Diagnostics & Calibration")
        OcapsSettingsGroup {
            OcapsNavRow(
                icon = Icons.Rounded.CenterFocusStrong,
                iconColor = CategoryTileColors.Indigo,
                title = "OPPO A76 Cutout Diagnostics",
                subtitle = "Inspect live DisplayCutout, cutoutPath & Oplus screenhole telemetry",
                onClick = { onNavigate(OcapsDestination.CUTOUT_DIAGNOSTICS) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.ManageSearch,
                iconColor = CategoryTileColors.Blue,
                title = "Notification Filter Log",
                subtitle = "See why recent notifications were shown or skipped",
                onClick = { onNavigate(OcapsDestination.NOTIFICATION_DIAGNOSTICS) },
            )
        }

        OcapsSectionHeader("Guides & Setup")
        OcapsSettingsGroup {
            OcapsNavRow(
                icon = Icons.Rounded.Security,
                iconColor = CategoryTileColors.Emerald,
                title = "Re-run Setup Wizard",
                subtitle = "Walk through permissions, privacy, and camera alignment",
                onClick = onOpenSetupWizard,
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.BatterySaver,
                iconColor = CategoryTileColors.Amber,
                title = "ColorOS Keep-Alive Guide",
                subtitle = "Unrestricted battery, Auto-start & Recents lock",
                onClick = { onNavigate(OcapsDestination.COLOROS_GUIDE) },
            )
        }

        OcapsSectionHeader("Privacy Guarantee")
        OcapsSettingsGroup {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = CategoryTileColors.Emerald)
                    Text(
                        "100% Strictly Offline",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text =
                        "Ocaps does not declare android.permission.INTERNET (enforced automatically by CI). " +
                            "Notifications, media metadata, and calibration stay exclusively " +
                            "in local memory and DataStore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Displays live hardware cutout metrics on the user's OPPO A76 so alignment can be verified
 * down to the single pixel.
 */
@Composable
fun CutoutDiagnosticsScreen(
    diagnostics: CutoutDiagnostics,
    onRefresh: () -> Unit,
    onApplyOppoA76Preset: () -> Unit,
    onOpenPositionStudio: () -> Unit,
    onBack: () -> Unit,
) {
    val g = diagnostics.resolvedGeometry
    OcapsPage(
        title = "Cutout Diagnostics",
        subtitle = "Live hardware metrics for verifying OPPO A76 punch-hole placement.",
        onBack = onBack,
        action = {
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh telemetry")
            }
        },
    ) {
        OcapsSettingsGroup {
            DiagnosticRow("Device Model", diagnostics.deviceModel)
            OcapsDivider()
            DiagnosticRow("Display Resolution", "${diagnostics.screenWidthPx} × ${diagnostics.screenHeightPx} px")
            OcapsDivider()
            DiagnosticRow("Logical Density", "${diagnostics.densityDpi} dpi (${diagnostics.density}x)")
            OcapsDivider()
            DiagnosticRow("Active Source", g.source.name)
            OcapsDivider()
            DiagnosticRow(
                "Resolved Center & Size",
                "X=${g.centerXPx.toInt()}px Y=${g.centerYPx.toInt()}px " +
                    "D=${g.diameterPx.toInt()}px (R=${g.radiusPx.toInt()}px)",
            )
            OcapsDivider()
            DiagnosticRow("Status Bar Safe Bottom", "${g.statusBarBottomPx.toInt()} px")
            OcapsDivider()
            DiagnosticRow("API 31+ cutoutPath Bounds", diagnostics.cutoutPathBounds)
            OcapsDivider()
            DiagnosticRow("DisplayCutout boundingRect", diagnostics.boundingRectsSummary)
            OcapsDivider()
            DiagnosticRow("Oplus screenhole.positon", diagnostics.oplusPropertyRaw)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onApplyOppoA76Preset,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Apply A76 Preset") }
            OutlinedButton(
                onClick = onOpenPositionStudio,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Tune Live") }
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Displays recent notification listener filter outcomes ("Why didn't it show?").
 */
@Composable
fun NotificationDiagnosticsScreen(
    decisions: List<NotificationDecisionEntry>,
    onClear: () -> Unit,
    onBack: () -> Unit,
) {
    val formatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    OcapsPage(
        title = "Notification Filter Log",
        subtitle = "Recent notifications evaluated in memory (never saved to disk).",
        onBack = onBack,
        action = {
            IconButton(onClick = onClear) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear log")
            }
        },
    ) {
        if (decisions.isEmpty()) {
            OcapsSettingsGroup {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("No notifications logged yet", fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Incoming notifications will appear here with their accept or filter reason.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            OcapsSettingsGroup {
                decisions.forEachIndexed { idx, entry ->
                    if (idx > 0) OcapsDivider()
                    val statusColor = if (entry.accepted) CategoryTileColors.Emerald else CategoryTileColors.Orange
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                entry.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = formatter.format(Date(entry.timestampMs)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val statusText = if (entry.accepted) "Shown" else "Filtered"
                        Text(
                            text = "${entry.packageName} • $statusText (${entry.reason})",
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor,
                        )
                    }
                }
            }
        }
    }
}

private data class SearchEntry(
    val title: String,
    val keywords: String,
    val destination: OcapsDestination,
    val icon: ImageVector,
)

/**
 * Global instant search across every Ocaps menu destination.
 */
@Suppress("LongMethod")
@Composable
fun SettingsSearchScreen(
    onSelect: (OcapsDestination) -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val allEntries =
        remember {
            listOf(
                SearchEntry(
                    "Position & Size (OPPO A76 Punch-Hole)",
                    "cutout hole camera offset x y radius clock shift overlap",
                    OcapsDestination.POSITION_AND_SIZE,
                    Icons.Rounded.CenterFocusStrong,
                ),
                SearchEntry(
                    "Size & Shape",
                    "width height scale corner radius expanded compact",
                    OcapsDestination.SIZE_AND_SHAPE,
                    Icons.Rounded.Info,
                ),
                SearchEntry(
                    "Color & Material",
                    "theme dynamic glass frosted amoled border shadow",
                    OcapsDestination.COLOR_AND_MATERIAL,
                    Icons.Rounded.Info,
                ),
                SearchEntry(
                    "Player Appearance",
                    "music waves vinyl spinning battery album art",
                    OcapsDestination.PLAYER_APPEARANCE,
                    Icons.Rounded.Info,
                ),
                SearchEntry(
                    "Typography",
                    "font weight bold text style",
                    OcapsDestination.TYPOGRAPHY,
                    Icons.Rounded.Info,
                ),
                SearchEntry(
                    "Island Expansion & Motion",
                    "spring jelly bouncy smooth speed below status bar",
                    OcapsDestination.ANIMATIONS,
                    Icons.Rounded.Info,
                ),
                SearchEntry(
                    "Effects & 90Hz Tuning",
                    "equalizer fps 90hz glow halo shake battery saver",
                    OcapsDestination.EFFECTS,
                    Icons.Rounded.Info,
                ),
                SearchEntry(
                    "Dynamic Cards",
                    "music timer charging flashlight download navigation call alarm recording",
                    OcapsDestination.DYNAMIC_CARDS,
                    Icons.Rounded.Info,
                ),
                SearchEntry(
                    "Notifications Settings",
                    "reply mark read lines duration duplicate silent dnd",
                    OcapsDestination.NOTIFICATIONS_SETTINGS,
                    Icons.Rounded.Info,
                ),
                SearchEntry(
                    "Per-App Rules & VIP Priority",
                    "allow block filter apps vip priority",
                    OcapsDestination.APP_RULES,
                    Icons.Rounded.Info,
                ),
                SearchEntry(
                    "System Events",
                    "wifi bluetooth headphones ring vibrate silent dnd airplane usb",
                    OcapsDestination.SYSTEM_EVENTS,
                    Icons.Rounded.Info,
                ),
                SearchEntry(
                    "Gestures",
                    "tap double long press swipe pull haptics",
                    OcapsDestination.GESTURES,
                    Icons.Rounded.Info,
                ),
                SearchEntry(
                    "Behavior & Auto-Hide",
                    "idle bubble quick panel schedule landscape game keyboard lockscreen",
                    OcapsDestination.BEHAVIOR,
                    Icons.Rounded.Info,
                ),
                SearchEntry(
                    "Permissions",
                    "accessibility overlay notification bluetooth call",
                    OcapsDestination.PERMISSIONS,
                    Icons.Rounded.Security,
                ),
                SearchEntry(
                    "Try It — Demo Lab",
                    "test preview demo sample",
                    OcapsDestination.TRY_IT_LAB,
                    Icons.Rounded.Info,
                ),
                SearchEntry(
                    "OPPO A76 Cutout Diagnostics",
                    "debug telemetry oplus screenhole path rect",
                    OcapsDestination.CUTOUT_DIAGNOSTICS,
                    Icons.Rounded.CenterFocusStrong,
                ),
                SearchEntry(
                    "Notification Filter Log",
                    "why didnt show diagnostics history",
                    OcapsDestination.NOTIFICATION_DIAGNOSTICS,
                    Icons.Rounded.ManageSearch,
                ),
                SearchEntry(
                    "ColorOS Keep-Alive Guide",
                    "battery autostart recents lock background kill",
                    OcapsDestination.COLOROS_GUIDE,
                    Icons.Rounded.BatterySaver,
                ),
            )
        }
    val matches =
        remember(query) {
            val q = query.trim().lowercase()
            if (q.isEmpty()) {
                allEntries
            } else {
                allEntries.filter {
                    it.title.lowercase().contains(q) ||
                        it.keywords.contains(q)
                }
            }
        }

    OcapsPage(title = "Search Settings", onBack = onBack) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search punch-hole, waves, gestures, glow…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        OcapsSettingsGroup {
            matches.forEachIndexed { idx, entry ->
                if (idx > 0) OcapsDivider()
                OcapsNavRow(
                    icon = entry.icon,
                    iconColor = CategoryTileColors.Blue,
                    title = entry.title,
                    onClick = { onSelect(entry.destination) },
                )
            }
        }
    }
}
