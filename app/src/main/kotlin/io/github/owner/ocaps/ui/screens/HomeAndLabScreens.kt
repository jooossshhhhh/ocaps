package io.github.owner.ocaps.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.owner.ocaps.core.events.IslandUiState
import io.github.owner.ocaps.core.overlay.cutout.CutoutGeometry
import io.github.owner.ocaps.core.overlay.host.OverlayHostMode
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettings
import io.github.owner.ocaps.setup.PermissionStatusSnapshot
import io.github.owner.ocaps.ui.OcapsDestination
import io.github.owner.ocaps.ui.components.CategoryIconTile
import io.github.owner.ocaps.ui.components.OcapsDivider
import io.github.owner.ocaps.ui.components.OcapsLiveCapsulePreview
import io.github.owner.ocaps.ui.components.OcapsNavRow
import io.github.owner.ocaps.ui.components.OcapsPage
import io.github.owner.ocaps.ui.components.OcapsSectionHeader
import io.github.owner.ocaps.ui.components.OcapsSettingsGroup
import io.github.owner.ocaps.ui.components.OcapsToggleRow
import io.github.owner.ocaps.ui.theme.CategoryTileColors

/**
 * Primary Home tab modeled around live capsule preview, master status switch,
 * permission setup card, OPPO A76 cutout quick link, and Try-It demo lab.
 */
@Suppress("LongMethod", "LongParameterList")
@Composable
fun HomeTabScreen(
    settings: OverlaySettings,
    cutout: CutoutGeometry,
    hostMode: OverlayHostMode,
    islandState: IslandUiState,
    permissions: PermissionStatusSnapshot,
    onToggleOverlay: (Boolean) -> Unit,
    onStartService: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onNavigate: (OcapsDestination) -> Unit,
) {
    var previewExpanded by remember { mutableStateOf(false) }

    OcapsPage(
        title = "Ocaps",
        subtitle = "OPPO A76 Dynamic Capsule • 90Hz Offline",
    ) {
        OcapsLiveCapsulePreview(
            settings = settings,
            expanded = previewExpanded,
            onToggleExpanded = { previewExpanded = !previewExpanded },
        )

        if (!permissions.hasAnyOverlayHost) {
            EnableAccessibilityHeroCard(
                onOpenAccessibility = onOpenAccessibility,
                onOpenAppInfo = onOpenAppInfo,
            )
        }

        OcapsSettingsGroup {
            OcapsToggleRow(
                icon = Icons.Rounded.PowerSettingsNew,
                iconColor = CategoryTileColors.Emerald,
                title = "Capsule Active",
                subtitle = hostModeLabel(hostMode, islandState),
                checked = settings.overlayEnabled,
                onCheckedChange = { enabled ->
                    onToggleOverlay(enabled)
                    if (enabled) onStartService()
                },
            )
        }

        OcapsSectionHeader("Quick Setup & Lab")
        OcapsSettingsGroup {
            OcapsNavRow(
                icon = Icons.Rounded.VerifiedUser,
                iconColor =
                    if (permissions.missingEssentialCount ==
                        0
                    ) {
                        CategoryTileColors.Emerald
                    } else {
                        CategoryTileColors.Orange
                    },
                title = "Permissions",
                subtitle =
                    if (permissions.missingEssentialCount == 0) {
                        "All core permissions granted"
                    } else {
                        "${permissions.missingEssentialCount} recommended permission(s) pending"
                    },
                badgeCount = permissions.missingEssentialCount,
                onClick = { onNavigate(OcapsDestination.PERMISSIONS) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.BatterySaver,
                iconColor = CategoryTileColors.Amber,
                title = "Keep Capsule Running",
                subtitle = "ColorOS battery, Auto-start, and Recents lock",
                onClick = { onNavigate(OcapsDestination.COLOROS_GUIDE) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.CenterFocusStrong,
                iconColor = CategoryTileColors.Indigo,
                title = "OPPO A76 Punch-Hole Fit",
                subtitle =
                    "X=${cutout.centerXPx.toInt()}px Y=${cutout.centerYPx.toInt()}px " +
                        "R=${cutout.radiusPx.toInt()}px (${cutout.source.name})",
                onClick = { onNavigate(OcapsDestination.POSITION_AND_SIZE) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.Science,
                iconColor = CategoryTileColors.Purple,
                title = "Try It — Live Demos",
                subtitle = "Test notifications, calls, music, timers & dual bubble",
                onClick = { onNavigate(OcapsDestination.TRY_IT_LAB) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.Timer,
                iconColor = CategoryTileColors.Teal,
                title = "Timer & Stopwatch",
                subtitle = "Start a live countdown or stopwatch in the capsule",
                onClick = { onNavigate(OcapsDestination.TIMER_STUDIO) },
            )
        }

        Button(
            onClick = onStartService,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Start / Refresh Overlay Service")
        }
    }
}

@Composable
private fun EnableAccessibilityHeroCard(
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Turn on Accessibility Overlay",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text =
                    "ColorOS requires Accessibility Service so Ocaps can draw smoothly over " +
                        "the status bar and wrap the OPPO A76 top-left punch-hole camera.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onOpenAccessibility,
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
            ) {
                Text("Open Accessibility Settings")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Text(
                    text = "Android 13+ Restricted Setting? Open App Info -> ⋮ -> Allow restricted settings first.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onOpenAppInfo,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                ) {
                    Text("Open App Info")
                }
            }
        }
    }
}

private fun hostModeLabel(
    hostMode: OverlayHostMode,
    islandState: IslandUiState,
): String =
    when (hostMode) {
        OverlayHostMode.ACCESSIBILITY ->
            "Drawing over status bar • State: ${islandState.visualState.name}"

        OverlayHostMode.APPLICATION_OVERLAY ->
            "Fallback window overlay • State: ${islandState.visualState.name}"

        OverlayHostMode.UNAVAILABLE ->
            "Enable Accessibility or Overlay permission to start"
    }

/**
 * Dedicated Permissions hub explaining every required and optional offline permission.
 */
@Suppress("LongMethod", "LongParameterList")
@Composable
fun PermissionsScreen(
    permissions: PermissionStatusSnapshot,
    onBack: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenOverlay: () -> Unit,
    onOpenNotifications: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    onRequestBluetooth: () -> Unit,
    onRequestPhoneState: () -> Unit,
    onOpenColorOsGuide: () -> Unit,
    onOpenAppInfo: () -> Unit,
) {
    OcapsPage(
        title = "Permissions",
        subtitle = "Ocaps has zero INTERNET permission — all data stays on your OPPO A76.",
        onBack = onBack,
    ) {
        OcapsSectionHeader("Essential")
        OcapsSettingsGroup {
            PermissionRow(
                icon = Icons.Rounded.AccessibilityNew,
                color = CategoryTileColors.Blue,
                title = "Accessibility Service",
                subtitle = "Draws capsule over status bar & detects fullscreen/games",
                granted = permissions.accessibilityEnabled,
                onClick = onOpenAccessibility,
            )
            OcapsDivider()
            PermissionRow(
                icon = Icons.Rounded.Layers,
                color = CategoryTileColors.Indigo,
                title = "Display Over Other Apps",
                subtitle = "Automatic fallback host if Accessibility is off",
                granted = permissions.overlayEnabled,
                onClick = onOpenOverlay,
            )
            OcapsDivider()
            PermissionRow(
                icon = Icons.Rounded.Notifications,
                color = CategoryTileColors.Red,
                title = "Notification Access",
                subtitle = "Powers notifications, music, downloads, and navigation",
                granted = permissions.notificationAccessEnabled,
                onClick = onOpenNotifications,
            )
            OcapsDivider()
            PermissionRow(
                icon = Icons.Rounded.NotificationsActive,
                color = CategoryTileColors.Orange,
                title = "App Notifications",
                subtitle = "Quiet ongoing service status & crash recovery alerts",
                granted = permissions.postNotificationsGranted,
                onClick = onRequestPostNotifications,
            )
        }

        OcapsSectionHeader("Optional Offline Features")
        OcapsSettingsGroup {
            PermissionRow(
                icon = Icons.Rounded.Bluetooth,
                color = CategoryTileColors.Blue,
                title = "Bluetooth Devices",
                subtitle = "Show headphone name & battery when connecting",
                granted = permissions.bluetoothGranted,
                onClick = onRequestBluetooth,
            )
            OcapsDivider()
            PermissionRow(
                icon = Icons.Rounded.Call,
                color = CategoryTileColors.Emerald,
                title = "Phone Call State",
                subtitle = "Show incoming & active call capsule banner",
                granted = permissions.phoneStateGranted,
                onClick = onRequestPhoneState,
            )
        }

        OcapsSectionHeader("ColorOS Reliability")
        OcapsSettingsGroup {
            OcapsNavRow(
                icon = Icons.Rounded.BatterySaver,
                iconColor = CategoryTileColors.Amber,
                title = "ColorOS Keep-Alive Guide",
                subtitle =
                    if (permissions.ignoringBatteryOptimizations) {
                        "Battery unrestricted"
                    } else {
                        "Action recommended"
                    },
                onClick = onOpenColorOsGuide,
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.SettingsApplications,
                iconColor = CategoryTileColors.Slate,
                title = "Open App Info",
                subtitle = "Manage restricted settings & Auto-start",
                onClick = onOpenAppInfo,
            )
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    color: Color,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CategoryIconTile(icon = icon, color = color)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val badgeColor = if (granted) CategoryTileColors.Emerald else CategoryTileColors.Orange
        Box(
            modifier =
                Modifier
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.18f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = if (granted) "On" else "Setup",
                color = badgeColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

private data class DemoCardItem(
    val id: String,
    val title: String,
    val caption: String,
    val icon: ImageVector,
    val color: Color,
)

/**
 * Interactive 2-column Demo Lab allowing instant testing of every live capsule card & animation.
 */
@Suppress("LongMethod")
@Composable
fun TryItDemoScreen(
    onTriggerDemo: (String) -> Unit,
    onBack: () -> Unit,
) {
    val demos =
        remember {
            listOf(
                DemoCardItem(
                    "notification",
                    "Message + Reply",
                    "Banner with inline Reply & Mark Read",
                    Icons.Rounded.ChatBubble,
                    CategoryTileColors.Blue,
                ),
                DemoCardItem(
                    "media",
                    "Music Player",
                    "Waves player, vinyl disc & equalizer",
                    Icons.Rounded.MusicNote,
                    CategoryTileColors.Purple,
                ),
                DemoCardItem(
                    "bubble",
                    "Dual Activity",
                    "Music pill + right-side Timer bubble",
                    Icons.Rounded.BubbleChart,
                    CategoryTileColors.Indigo,
                ),
                DemoCardItem(
                    "charging",
                    "SuperVOOC 33W",
                    "Fast charging pulse & progress bar",
                    Icons.Rounded.Bolt,
                    CategoryTileColors.Emerald,
                ),
                DemoCardItem(
                    "ringer",
                    "Silent Shake",
                    "Bell shake animation on mode switch",
                    Icons.AutoMirrored.Rounded.VolumeOff,
                    CategoryTileColors.Red,
                ),
                DemoCardItem(
                    "timer",
                    "1-Min Timer",
                    "Countdown pill & circular ring card",
                    Icons.Rounded.HourglassBottom,
                    CategoryTileColors.Orange,
                ),
                DemoCardItem(
                    "call",
                    "Incoming Call",
                    "Caller banner with Accept / Decline",
                    Icons.Rounded.Call,
                    CategoryTileColors.Emerald,
                ),
                DemoCardItem(
                    "download",
                    "Download Ring",
                    "Progress ring card (68%)",
                    Icons.Rounded.Download,
                    CategoryTileColors.Blue,
                ),
                DemoCardItem(
                    "navigation",
                    "Turn-by-Turn",
                    "Navigation instruction & distance",
                    Icons.Rounded.Navigation,
                    CategoryTileColors.Teal,
                ),
                DemoCardItem(
                    "alarm",
                    "Wake-Up Alarm",
                    "Alarm time & sleep arc dial",
                    Icons.Rounded.Alarm,
                    CategoryTileColors.Amber,
                ),
                DemoCardItem(
                    "flashlight",
                    "Flashlight",
                    "Toggle live torch & brightness bar",
                    Icons.Rounded.FlashlightOn,
                    CategoryTileColors.Amber,
                ),
                DemoCardItem(
                    "clear",
                    "Return to Idle",
                    "Clear active & queued demos",
                    Icons.Rounded.Close,
                    CategoryTileColors.Slate,
                ),
            )
        }

    OcapsPage(
        title = "Try It — Demo Lab",
        subtitle = "Tap any tile to trigger a live capsule right over your OPPO A76 camera hole.",
        onBack = onBack,
    ) {
        demos.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { demo ->
                    Surface(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onTriggerDemo(demo.id) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CategoryIconTile(icon = demo.icon, color = demo.color)
                            Spacer(Modifier.height(2.dp))
                            Text(demo.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = demo.caption,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
