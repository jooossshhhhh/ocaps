package io.github.owner.ocaps.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.owner.ocaps.core.events.NotificationRules
import io.github.owner.ocaps.core.events.NotificationStyleMode
import io.github.owner.ocaps.core.overlay.preferences.FeatureToggles
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettings
import io.github.owner.ocaps.ui.OcapsDestination
import io.github.owner.ocaps.ui.components.OcapsChoiceDialog
import io.github.owner.ocaps.ui.components.OcapsColorSwatchRow
import io.github.owner.ocaps.ui.components.OcapsDivider
import io.github.owner.ocaps.ui.components.OcapsLiveCapsulePreview
import io.github.owner.ocaps.ui.components.OcapsNavRow
import io.github.owner.ocaps.ui.components.OcapsPage
import io.github.owner.ocaps.ui.components.OcapsSectionHeader
import io.github.owner.ocaps.ui.components.OcapsSettingsGroup
import io.github.owner.ocaps.ui.components.OcapsStepSliderRow
import io.github.owner.ocaps.ui.components.OcapsToggleRow
import io.github.owner.ocaps.ui.theme.CategoryTileColors
import kotlin.math.roundToInt

/**
 * Features tab: organizes Dynamic Cards, Notifications, System Events, Gestures, and Behavior.
 */
@Suppress("LongMethod")
@Composable
fun FeaturesTabScreen(
    onNavigate: (OcapsDestination) -> Unit,
    onResetAllSettings: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }

    OcapsPage(
        title = "Features",
        action = {
            IconButton(onClick = { onNavigate(OcapsDestination.SEARCH) }) {
                Icon(Icons.Rounded.Search, contentDescription = "Search settings")
            }
        },
    ) {
        OcapsSectionHeader("What the Capsule Shows")
        OcapsSettingsGroup {
            OcapsNavRow(
                icon = Icons.Rounded.Dashboard,
                iconColor = CategoryTileColors.Purple,
                title = "Dynamic Cards",
                subtitle = "Music, timers, charging, flashlight, downloads, calls, navigation",
                onClick = { onNavigate(OcapsDestination.DYNAMIC_CARDS) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.ChatBubble,
                iconColor = CategoryTileColors.Blue,
                title = "Notifications",
                subtitle = "Reply buttons, lines, duration, per-app rules & diagnostics",
                onClick = { onNavigate(OcapsDestination.NOTIFICATIONS_SETTINGS) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.NotificationsActive,
                iconColor = CategoryTileColors.Orange,
                title = "System Events",
                subtitle = "Wi-Fi, Bluetooth headphones, ring mode, DND, airplane, USB",
                onClick = { onNavigate(OcapsDestination.SYSTEM_EVENTS) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.Timer,
                iconColor = CategoryTileColors.Teal,
                title = "Timer & Stopwatch",
                subtitle = "Launch countdowns or stopwatches synchronized to the capsule",
                onClick = { onNavigate(OcapsDestination.TIMER_STUDIO) },
            )
        }

        OcapsSectionHeader("Controls & Rules")
        OcapsSettingsGroup {
            OcapsNavRow(
                icon = Icons.Rounded.Gesture,
                iconColor = CategoryTileColors.Teal,
                title = "Gestures",
                subtitle = "Tap, double tap, long press, pull down, horizontal swipes",
                onClick = { onNavigate(OcapsDestination.GESTURES) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.Tune,
                iconColor = CategoryTileColors.Indigo,
                title = "Behavior & Auto-Hide",
                subtitle = "Idle capsule, dual bubble, quick tiles, schedule & game auto-hide",
                onClick = { onNavigate(OcapsDestination.BEHAVIOR) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.Apps,
                iconColor = CategoryTileColors.Emerald,
                title = "Per-App Rules & VIP Priority",
                subtitle = "Choose allowed/blocked apps and boost VIP senders",
                onClick = { onNavigate(OcapsDestination.APP_RULES) },
            )
        }

        OcapsSectionHeader("General")
        OcapsSettingsGroup {
            OcapsNavRow(
                icon = Icons.Rounded.Restore,
                iconColor = CategoryTileColors.Slate,
                title = "Reset All Settings",
                subtitle = "Restore factory OPPO A76 defaults",
                onClick = { confirmReset = true },
            )
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset all settings?") },
            text = { Text("Placement, colors, animations, gestures, and toggles will return to defaults.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetAllSettings()
                        confirmReset = false
                    },
                ) { Text("Reset") }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}

@Suppress("LongMethod")
@Composable
fun DynamicCardsScreen(
    features: FeatureToggles,
    onUpdateFeatures: ((FeatureToggles) -> FeatureToggles) -> Unit,
    onBack: () -> Unit,
) {
    OcapsPage(
        title = "Dynamic Cards",
        subtitle = "Toggle individual live activities displayed in your capsule.",
        onBack = onBack,
    ) {
        OcapsSettingsGroup {
            OcapsToggleRow(
                Icons.Rounded.MusicNote,
                CategoryTileColors.Pink,
                "Music & Media",
                "Album art, Waves/Vinyl player, seekbar & equalizer",
                features.musicCard,
            ) { v -> onUpdateFeatures { it.copy(musicCard = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.ChatBubble,
                CategoryTileColors.Blue,
                "App Notifications",
                "Interactive banners with Direct Reply & Mark Read",
                features.notificationsCard,
            ) { v -> onUpdateFeatures { it.copy(notificationsCard = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.Timer,
                CategoryTileColors.Orange,
                "Timer & Stopwatch",
                "Live countdown pill & circular progress ring",
                features.timerCard,
            ) { v -> onUpdateFeatures { it.copy(timerCard = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.BatteryChargingFull,
                CategoryTileColors.Emerald,
                "Charging & SuperVOOC",
                "Charger plug-in banner and battery percentage",
                features.chargingCard,
            ) { v -> onUpdateFeatures { it.copy(chargingCard = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.FlashlightOn,
                CategoryTileColors.Amber,
                "Flashlight Card",
                "Active torch indicator with Android 13+ brightness slider",
                features.flashlightCard,
            ) { v -> onUpdateFeatures { it.copy(flashlightCard = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.Download,
                CategoryTileColors.Blue,
                "Downloads Progress",
                "Progress ring for Play Store, browsers, and downloads",
                features.downloadsCard,
            ) { v -> onUpdateFeatures { it.copy(downloadsCard = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.Navigation,
                CategoryTileColors.Teal,
                "Turn-by-Turn Navigation",
                "Compact direction & distance from Maps notifications",
                features.navigationCard,
            ) { v -> onUpdateFeatures { it.copy(navigationCard = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.Call,
                CategoryTileColors.Emerald,
                "Phone Calls",
                "Incoming & active call status banner",
                features.callsCard,
            ) { v -> onUpdateFeatures { it.copy(callsCard = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.Alarm,
                CategoryTileColors.Indigo,
                "Alarms",
                "Upcoming alarm & sleep time dial",
                features.alarmCard,
            ) { v -> onUpdateFeatures { it.copy(alarmCard = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.FiberManualRecord,
                CategoryTileColors.Red,
                "Screen Recording",
                "Red indicator while recording the screen",
                features.screenRecordingCard,
            ) { v -> onUpdateFeatures { it.copy(screenRecordingCard = v) } }
        }
    }
}

@Composable
fun SystemEventsScreen(
    features: FeatureToggles,
    onUpdateFeatures: ((FeatureToggles) -> FeatureToggles) -> Unit,
    onBack: () -> Unit,
) {
    OcapsPage(
        title = "System Events",
        subtitle = "Short offline capsule pulses for hardware & system state changes.",
        onBack = onBack,
    ) {
        OcapsSettingsGroup {
            OcapsToggleRow(
                Icons.Rounded.Wifi,
                CategoryTileColors.Blue,
                "Wi-Fi Connected / Disconnected",
                "Pulse when wireless network connects or drops",
                features.eventWifi,
            ) { v -> onUpdateFeatures { it.copy(eventWifi = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.Bluetooth,
                CategoryTileColors.Indigo,
                "Bluetooth Headphones",
                "Device name and battery percentage on connect",
                features.eventBluetooth,
            ) { v -> onUpdateFeatures { it.copy(eventBluetooth = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.AutoMirrored.Rounded.VolumeUp,
                CategoryTileColors.Red,
                "Ring / Vibrate / Silent",
                "Includes subtle capsule shake effect",
                features.eventRinger,
            ) { v -> onUpdateFeatures { it.copy(eventRinger = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.DoNotDisturbOn,
                CategoryTileColors.Purple,
                "Do Not Disturb",
                "Shows when DND turns on or off",
                features.eventDnd,
            ) { v -> onUpdateFeatures { it.copy(eventDnd = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.AirplanemodeActive,
                CategoryTileColors.Orange,
                "Airplane Mode",
                "Shows when radios toggle on or off",
                features.eventAirplane,
            ) { v -> onUpdateFeatures { it.copy(eventAirplane = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.Usb,
                CategoryTileColors.Teal,
                "USB Device",
                "Shows when a USB accessory attaches or detaches",
                features.eventUsb,
            ) { v -> onUpdateFeatures { it.copy(eventUsb = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.BatteryAlert,
                CategoryTileColors.Red,
                "Low Battery Warning",
                "Once-per-discharge critical alert at <= 15%",
                features.eventLowBattery,
            ) { v -> onUpdateFeatures { it.copy(eventLowBattery = v) } }
        }
    }
}

@Suppress("LongMethod")
@Composable
fun NotificationSettingsScreen(
    settings: OverlaySettings,
    onUpdateRules: ((NotificationRules) -> NotificationRules) -> Unit,
    onNavigate: (OcapsDestination) -> Unit,
    onBack: () -> Unit,
) {
    val rules = settings.notificationRules
    var styleDialog by remember { mutableStateOf(false) }

    OcapsPage(
        title = "Notifications",
        onBack = onBack,
        preview = {
            OcapsLiveCapsulePreview(
                settings = settings,
                expanded =
                    rules.notificationStyle == NotificationStyleMode.CARD,
            )
        },
    ) {
        OcapsSectionHeader("Presentation & Actions")
        OcapsSettingsGroup {
            OcapsNavRow(
                icon = Icons.Rounded.ViewAgenda,
                iconColor = CategoryTileColors.Blue,
                title = "Notification Style",
                subtitle =
                    if (rules.notificationStyle ==
                        NotificationStyleMode.CARD
                    ) {
                        "Expanded card banner"
                    } else {
                        "Compact pill"
                    },
                onClick = { styleDialog = true },
            )
            OcapsDivider()
            OcapsToggleRow(
                Icons.AutoMirrored.Rounded.Reply,
                CategoryTileColors.Indigo,
                "Action Buttons & Direct Reply",
                "Show inline Reply and Mark as Read right inside the capsule",
                rules.showActionButtons,
            ) { v -> onUpdateRules { it.copy(showActionButtons = v) } }
            OcapsDivider()
            OcapsStepSliderRow(
                icon = Icons.Rounded.FormatLineSpacing,
                iconColor = CategoryTileColors.Emerald,
                title = "Max Text Lines",
                value = rules.maxTextLines.toFloat(),
                valueRange = 1f..6f,
                step = 1f,
                valueLabel = "${rules.maxTextLines}",
            ) { v -> onUpdateRules { it.copy(maxTextLines = v.roundToInt()) } }
            OcapsDivider()
            OcapsStepSliderRow(
                icon = Icons.Rounded.Timer,
                iconColor = CategoryTileColors.Orange,
                title = "Display Duration",
                value = rules.displayDurationSec.toFloat(),
                valueRange = 0f..20f,
                step = 1f,
                valueLabel = if (rules.displayDurationSec == 0) "Manual" else "${rules.displayDurationSec}s",
            ) { v -> onUpdateRules { it.copy(displayDurationSec = v.roundToInt()) } }
        }

        OcapsSectionHeader("Filtering & Apps")
        OcapsSettingsGroup {
            OcapsToggleRow(
                Icons.Rounded.Repeat,
                CategoryTileColors.Teal,
                "Skip Duplicate Messages",
                "Avoid repeating identical alerts within 8 seconds",
                rules.skipDuplicates,
            ) { v -> onUpdateRules { it.copy(skipDuplicates = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.NotificationsOff,
                CategoryTileColors.Slate,
                "Ignore Ongoing Notifications",
                "Skip persistent background service notifications",
                rules.ignoreOngoing,
            ) { v -> onUpdateRules { it.copy(ignoreOngoing = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.NotificationsOff,
                CategoryTileColors.Purple,
                "Ignore Silent Notifications",
                "Skip low-importance silent alerts",
                rules.ignoreSilent,
            ) { v -> onUpdateRules { it.copy(ignoreSilent = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.DoNotDisturbOn,
                CategoryTileColors.Indigo,
                "Respect Do Not Disturb",
                "Suppress capsule alerts when DND is active",
                rules.respectDoNotDisturb,
            ) { v -> onUpdateRules { it.copy(respectDoNotDisturb = v) } }
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.Apps,
                iconColor = CategoryTileColors.Blue,
                title = "Per-App Allow / Block Rules",
                subtitle = "Customize apps and VIP priority bonuses",
                onClick = { onNavigate(OcapsDestination.APP_RULES) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.ManageSearch,
                iconColor = CategoryTileColors.Slate,
                title = "Why Didn't It Show?",
                subtitle = "Inspect recent notification filter decisions",
                onClick = { onNavigate(OcapsDestination.NOTIFICATION_DIAGNOSTICS) },
            )
        }

        OcapsSectionHeader("Button Accent Color")
        OcapsSettingsGroup {
            OcapsColorSwatchRow(
                colors = NOTIFICATION_ACCENT_SWATCHES,
                selectedArgb = rules.buttonAccentArgb,
                onSelect = { c -> onUpdateRules { it.copy(buttonAccentArgb = c) } },
            )
        }
    }

    if (styleDialog) {
        OcapsChoiceDialog(
            title = "Notification Style",
            options = NotificationStyleMode.entries,
            selected = rules.notificationStyle,
            labelOf = { if (it == NotificationStyleMode.CARD) "Card Banner" else "Compact Pill" },
            onSelect = { mode -> onUpdateRules { it.copy(notificationStyle = mode) } },
            onDismiss = { styleDialog = false },
        )
    }
}

private val NOTIFICATION_ACCENT_SWATCHES =
    listOf(0xFF00C896L, 0xFF3B82F6L, 0xFFA855F7L, 0xFFEC4899L, 0xFFF97316L, 0xFFEF4444L, 0xFF22D3EEL)
