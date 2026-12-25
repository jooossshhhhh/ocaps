package io.github.owner.ocaps.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwipeDown
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.owner.ocaps.core.events.GestureAction
import io.github.owner.ocaps.core.events.IdleDisplayMode
import io.github.owner.ocaps.core.events.IdleQuickAction
import io.github.owner.ocaps.core.overlay.preferences.AutoHideRules
import io.github.owner.ocaps.core.overlay.preferences.BehaviorSettings
import io.github.owner.ocaps.core.overlay.preferences.GestureSettings
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettings
import io.github.owner.ocaps.ui.components.OcapsChoiceDialog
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
 * Gestures configuration screen mapping tap, double-tap, long-press, swipes, and haptics.
 */
@Suppress("LongMethod")
@Composable
fun GesturesScreen(
    gestures: GestureSettings,
    onUpdateGestures: ((GestureSettings) -> GestureSettings) -> Unit,
    onBack: () -> Unit,
) {
    var editingSlot by remember { mutableStateOf<String?>(null) }

    OcapsPage(
        title = "Gestures",
        subtitle = "Customize how taps, pulls, and swipes interact with the capsule.",
        onBack = onBack,
    ) {
        OcapsSectionHeader("Tap Actions")
        OcapsSettingsGroup {
            OcapsNavRow(
                icon = Icons.Rounded.TouchApp,
                iconColor = CategoryTileColors.Blue,
                title = "Single Tap",
                subtitle = gestureLabel(gestures.tapAction),
                onClick = { editingSlot = "tap" },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.TouchApp,
                iconColor = CategoryTileColors.Purple,
                title = "Double Tap",
                subtitle = gestureLabel(gestures.doubleTapAction),
                onClick = { editingSlot = "double" },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.TouchApp,
                iconColor = CategoryTileColors.Indigo,
                title = "Long Press",
                subtitle = gestureLabel(gestures.longPressAction),
                onClick = { editingSlot = "long" },
            )
        }

        OcapsSectionHeader("Swipe Gestures & Haptics")
        OcapsSettingsGroup {
            OcapsToggleRow(
                Icons.Rounded.SwipeDown,
                CategoryTileColors.Emerald,
                "Pull Down to Expand",
                "Drag down on the compact capsule to expand",
                gestures.pullDownToExpand,
            ) { v -> onUpdateGestures { it.copy(pullDownToExpand = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.SwipeUp,
                CategoryTileColors.Orange,
                "Swipe Up to Collapse / Dismiss",
                "Quickly close or dismiss the active capsule",
                gestures.swipeUpToDismiss,
            ) { v -> onUpdateGestures { it.copy(swipeUpToDismiss = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.SwipeLeft,
                CategoryTileColors.Pink,
                "Swipe Left / Right for Music Tracks",
                "Push horizontally to skip to previous or next track",
                gestures.horizontalSwipeTracks,
            ) { v -> onUpdateGestures { it.copy(horizontalSwipeTracks = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.Vibration,
                CategoryTileColors.Teal,
                "Haptic Feedback",
                "Crisp tactile feedback on taps and swipes",
                gestures.hapticsEnabled,
            ) { v -> onUpdateGestures { it.copy(hapticsEnabled = v) } }
        }
    }

    editingSlot?.let { slot ->
        val current =
            when (slot) {
                "double" -> gestures.doubleTapAction
                "long" -> gestures.longPressAction
                else -> gestures.tapAction
            }
        OcapsChoiceDialog(
            title =
                when (slot) {
                    "double" -> "Double Tap Action"
                    "long" -> "Long Press Action"
                    else -> "Single Tap Action"
                },
            options = GestureAction.entries,
            selected = current,
            labelOf = ::gestureLabel,
            onSelect = { chosen ->
                onUpdateGestures {
                    when (slot) {
                        "double" -> it.copy(doubleTapAction = chosen)
                        "long" -> it.copy(longPressAction = chosen)
                        else -> it.copy(tapAction = chosen)
                    }
                }
            },
            onDismiss = { editingSlot = null },
        )
    }
}

private fun gestureLabel(action: GestureAction): String =
    when (action) {
        GestureAction.EXPAND -> "Expand / Collapse capsule"
        GestureAction.QUICK_ACTIONS -> "Open Quick Actions"
        GestureAction.OPEN_APP -> "Open source app"
        GestureAction.PLAY_PAUSE -> "Play / Pause media"
        GestureAction.NEXT_TRACK -> "Next track"
        GestureAction.DISMISS -> "Dismiss active event"
        GestureAction.NONE -> "Do nothing"
    }

/**
 * Behavior screen covering idle capsule presentation, dual-activity bubble, quick tiles,
 * auto-collapse timing, schedule hours, and auto-hide triggers.
 */
@Suppress("LongMethod")
@Composable
fun BehaviorScreen(
    settings: OverlaySettings,
    onUpdateBehavior: ((BehaviorSettings) -> BehaviorSettings) -> Unit,
    onUpdateAutoHide: ((AutoHideRules) -> AutoHideRules) -> Unit,
    onBack: () -> Unit,
) {
    val behavior = settings.behavior
    val autoHide = settings.autoHide
    var idleDialog by remember { mutableStateOf(false) }

    OcapsPage(
        title = "Behavior & Auto-Hide",
        onBack = onBack,
        preview = { OcapsLiveCapsulePreview(settings = settings, expanded = false) },
    ) {
        OcapsSectionHeader("Idle & Dual Activity")
        OcapsSettingsGroup {
            OcapsNavRow(
                icon = Icons.Rounded.Schedule,
                iconColor = CategoryTileColors.Blue,
                title = "When No Activity Is Active",
                subtitle = idleModeLabel(behavior.idleDisplayMode),
                onClick = { idleDialog = true },
            )
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.Circle,
                CategoryTileColors.Purple,
                "Second-Activity Bubble",
                "Show a second live activity as a circular bubble to the right of the top-left capsule",
                behavior.secondActivityBubble,
            ) { v -> onUpdateBehavior { it.copy(secondActivityBubble = v) } }
            OcapsDivider()
            OcapsStepSliderRow(
                icon = Icons.Rounded.UnfoldLess,
                iconColor = CategoryTileColors.Indigo,
                title = "Auto-Collapse Expanded Card",
                value = behavior.autoCollapseSec.toFloat(),
                valueRange = 0f..30f,
                step = 5f,
                valueLabel = if (behavior.autoCollapseSec == 0) "Never" else "${behavior.autoCollapseSec}s",
            ) { v -> onUpdateBehavior { it.copy(autoCollapseSec = v.roundToInt()) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.TouchApp,
                CategoryTileColors.Teal,
                "Keep Open on Outside Touch",
                "Require swipe up or auto-collapse instead of closing on background tap",
                behavior.keepOpenOnOutsideTouch,
            ) { v -> onUpdateBehavior { it.copy(keepOpenOnOutsideTouch = v) } }
        }

        OcapsSectionHeader("Idle Quick Panel")
        OcapsSettingsGroup {
            OcapsToggleRow(
                Icons.Rounded.UnfoldMore,
                CategoryTileColors.Blue,
                "Expand Empty Capsule on Tap",
                "Shows clock, date, battery, and offline quick utilities below",
                behavior.idleExpandEnabled,
            ) { v -> onUpdateBehavior { it.copy(idleExpandEnabled = v) } }
            if (behavior.idleExpandEnabled) {
                IdleQuickAction.entries.forEach { quick ->
                    OcapsDivider()
                    val (label, icon) = quickTileMeta(quick)
                    OcapsToggleRow(
                        icon = icon,
                        iconColor = CategoryTileColors.Orange,
                        title = label,
                        checked = quick in behavior.idleQuickActions,
                        onCheckedChange = { enabled ->
                            onUpdateBehavior { current ->
                                val next =
                                    if (enabled) {
                                        current.idleQuickActions + quick
                                    } else {
                                        current.idleQuickActions - quick
                                    }
                                current.copy(idleQuickActions = next)
                            }
                        },
                    )
                }
            }
        }

        OcapsSectionHeader("Active Schedule")
        OcapsSettingsGroup {
            OcapsToggleRow(
                Icons.Rounded.Schedule,
                CategoryTileColors.Indigo,
                "Run on a Schedule",
                "Visible only from ${behavior.scheduleFromHour}:00 to ${behavior.scheduleToHour}:00",
                behavior.scheduleEnabled,
            ) { v -> onUpdateBehavior { it.copy(scheduleEnabled = v) } }
            if (behavior.scheduleEnabled) {
                OcapsDivider()
                OcapsStepSliderRow(
                    Icons.Rounded.WbSunny,
                    CategoryTileColors.Orange,
                    "From Hour",
                    behavior.scheduleFromHour.toFloat(),
                    0f..23f,
                    1f,
                    "${behavior.scheduleFromHour}:00",
                ) { v -> onUpdateBehavior { it.copy(scheduleFromHour = v.roundToInt()) } }
                OcapsDivider()
                OcapsStepSliderRow(
                    Icons.Rounded.Bedtime,
                    CategoryTileColors.Purple,
                    "To Hour",
                    behavior.scheduleToHour.toFloat(),
                    0f..23f,
                    1f,
                    "${behavior.scheduleToHour}:00",
                ) { v -> onUpdateBehavior { it.copy(scheduleToHour = v.roundToInt()) } }
            }
        }

        OcapsSectionHeader("Auto-Hide Rules")
        OcapsSettingsGroup {
            OcapsToggleRow(
                Icons.Rounded.ScreenRotation,
                CategoryTileColors.Slate,
                "Hide in Landscape",
                null,
                autoHide.hideInLandscape,
            ) { v ->
                onUpdateAutoHide { it.copy(hideInLandscape = v) }
            }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.Fullscreen,
                CategoryTileColors.Blue,
                "Hide in Fullscreen Video",
                null,
                autoHide.hideInFullscreen,
            ) { v ->
                onUpdateAutoHide { it.copy(hideInFullscreen = v) }
            }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.SportsEsports,
                CategoryTileColors.Purple,
                "Hide in Games",
                null,
                autoHide.hideInGames,
            ) { v ->
                onUpdateAutoHide { it.copy(hideInGames = v) }
            }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.Keyboard,
                CategoryTileColors.Teal,
                "Hide When Keyboard Is Open",
                null,
                autoHide.hideOnKeyboard,
            ) { v ->
                onUpdateAutoHide { it.copy(hideOnKeyboard = v) }
            }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.ScreenLockPortrait,
                CategoryTileColors.Indigo,
                "Hide on Lock Screen",
                null,
                autoHide.hideOnLockScreen,
            ) { v ->
                onUpdateAutoHide { it.copy(hideOnLockScreen = v) }
            }
        }
    }

    if (idleDialog) {
        OcapsChoiceDialog(
            title = "Idle Capsule Mode",
            options = IdleDisplayMode.entries,
            selected = behavior.idleDisplayMode,
            labelOf = ::idleModeLabel,
            onSelect = { mode -> onUpdateBehavior { it.copy(idleDisplayMode = mode) } },
            onDismiss = { idleDialog = false },
        )
    }
}

private fun idleModeLabel(mode: IdleDisplayMode): String =
    when (mode) {
        IdleDisplayMode.HIDDEN -> "Hidden until an activity starts"
        IdleDisplayMode.HOLE_RING -> "Concentric ring around OPPO A76 hole"
        IdleDisplayMode.CLOCK_BATTERY -> "Mini Clock & Battery pill"
    }

private fun quickTileMeta(action: IdleQuickAction) =
    when (action) {
        IdleQuickAction.TIMER -> "Quick 5m Timer" to Icons.Rounded.HourglassBottom
        IdleQuickAction.STOPWATCH -> "Stopwatch" to Icons.Rounded.Timer
        IdleQuickAction.FLASHLIGHT -> "Flashlight" to Icons.Rounded.FlashlightOn
        IdleQuickAction.RINGER -> "Sound Mode Cycle" to Icons.Rounded.VolumeUp
        IdleQuickAction.DND -> "Do Not Disturb" to Icons.Rounded.DoNotDisturbOn
        IdleQuickAction.LOCK_SCREEN -> "Lock Screen" to Icons.Rounded.Lock
    }
