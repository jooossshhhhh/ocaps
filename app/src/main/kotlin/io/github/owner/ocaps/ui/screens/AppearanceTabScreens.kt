package io.github.owner.ocaps.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BorderOuter
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LineWeight
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.WidthNormal
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.owner.ocaps.core.events.BorderStyle
import io.github.owner.ocaps.core.events.CapsuleMaterial
import io.github.owner.ocaps.core.events.ClockHandlingMode
import io.github.owner.ocaps.core.events.ThemeMode
import io.github.owner.ocaps.core.overlay.cutout.CutoutCalibration
import io.github.owner.ocaps.core.overlay.cutout.CutoutGeometry
import io.github.owner.ocaps.core.overlay.preferences.AppearanceSettings
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettings
import io.github.owner.ocaps.core.overlay.preferences.PlacementSettings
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
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Appearance tab: OPPO A76 placement studio, card sizing, material/glass, player look, font, motion & effects.
 */
@Suppress("LongMethod")
@Composable
fun AppearanceTabScreen(
    settings: OverlaySettings,
    cutout: CutoutGeometry,
    onNavigate: (OcapsDestination) -> Unit,
) {
    var previewExpanded by remember { mutableStateOf(false) }

    OcapsPage(
        title = "Appearance",
        action = {
            IconButton(onClick = { onNavigate(OcapsDestination.SEARCH) }) {
                Icon(Icons.Rounded.Search, contentDescription = "Search settings")
            }
        },
        preview = {
            OcapsLiveCapsulePreview(
                settings = settings,
                expanded = previewExpanded,
                onToggleExpanded = { previewExpanded = !previewExpanded },
            )
        },
    ) {
        OcapsSectionHeader("OPPO A76 Placement & Size")
        OcapsSettingsGroup {
            OcapsNavRow(
                icon = Icons.Rounded.OpenWith,
                iconColor = CategoryTileColors.Indigo,
                title = "Position & Size Studio",
                subtitle =
                    "Live red ring • X=${cutout.centerXPx.toInt()}px " +
                        "Y=${cutout.centerYPx.toInt()}px R=${cutout.radiusPx.toInt()}px",
                onClick = { onNavigate(OcapsDestination.POSITION_AND_SIZE) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.SwapHoriz,
                iconColor = CategoryTileColors.Purple,
                title = "Size & Shape",
                subtitle =
                    "Card width ${settings.placement.expandedWidthPercent}% • " +
                        "Scale ${settings.placement.contentScalePercent}%",
                onClick = { onNavigate(OcapsDestination.SIZE_AND_SHAPE) },
            )
        }

        OcapsSectionHeader("Material & Style")
        OcapsSettingsGroup {
            OcapsNavRow(
                icon = Icons.Rounded.FormatColorFill,
                iconColor = CategoryTileColors.Orange,
                title = "Color & Material",
                subtitle = "${settings.appearance.capsuleMaterial.name.replace(
                    '_',
                    ' ',
                )} • ${settings.appearance.themeMode.name.replace('_', ' ')}",
                onClick = { onNavigate(OcapsDestination.COLOR_AND_MATERIAL) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.MusicNote,
                iconColor = CategoryTileColors.Pink,
                title = "Player Appearance",
                subtitle =
                    "${settings.appearance.playerStyle.name} • " +
                        "Vinyl ${if (settings.appearance.vinylArtworkEnabled) "On" else "Off"}",
                onClick = { onNavigate(OcapsDestination.PLAYER_APPEARANCE) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.FontDownload,
                iconColor = CategoryTileColors.Blue,
                title = "Typography",
                subtitle = "${settings.appearance.fontChoice.name.replace(
                    '_',
                    ' ',
                )} • Weight ${settings.appearance.fontWeightShift}",
                onClick = { onNavigate(OcapsDestination.TYPOGRAPHY) },
            )
        }

        OcapsSectionHeader("Motion & Effects")
        OcapsSettingsGroup {
            OcapsNavRow(
                icon = Icons.Rounded.Animation,
                iconColor = CategoryTileColors.Teal,
                title = "Island Expansion",
                subtitle =
                    "${settings.motion.animationStyle.name} • " +
                        "${(settings.motion.animationSpeed * 100).roundToInt()}%",
                onClick = { onNavigate(OcapsDestination.ANIMATIONS) },
            )
            OcapsDivider()
            OcapsNavRow(
                icon = Icons.Rounded.AutoAwesome,
                iconColor = CategoryTileColors.Purple,
                title = "Effects & 90Hz Tuning",
                subtitle =
                    if (settings.motion.reduceEffects) {
                        "Reduced effects active"
                    } else {
                        "Equalizer ${settings.motion.equalizerRate.label}"
                    },
                onClick = { onNavigate(OcapsDestination.EFFECTS) },
            )
        }
    }
}

/**
 * Live OPPO A76 Position & Size Studio: activates the live red-ring alignment overlay over the real
 * camera punch hole while providing 0.1 dp steppers, OPPO A76 preset, and Clock mode selection.
 */
@Suppress("LongMethod")
@Composable
fun PositionAndSizeScreen(
    settings: OverlaySettings,
    cutout: CutoutGeometry,
    onLiveCalibrationToggle: (Boolean) -> Unit,
    onUpdatePlacement: ((PlacementSettings) -> PlacementSettings) -> Unit,
    onSaveCalibration: (CutoutCalibration) -> Unit,
    onApplyOppoA76Preset: () -> Unit,
    onResetCalibration: () -> Unit,
    onOpenDragCanvas: () -> Unit,
    onBack: () -> Unit,
) {
    val placement = settings.placement
    var clockDialog by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onLiveCalibrationToggle(true)
        onDispose { onLiveCalibrationToggle(false) }
    }

    OcapsPage(
        title = "OPPO A76 Position & Size",
        subtitle = "Red ring is live on your top-left camera hole. Tune in 0.1 dp steps.",
        onBack = onBack,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onApplyOppoA76Preset,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            ) { Text("OPPO A76 Preset") }
            OutlinedButton(
                onClick = onResetCalibration,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            ) { Text("Auto Detect") }
        }

        OcapsSectionHeader("Fine Position (0.1 dp Steps)")
        OcapsSettingsGroup {
            OcapsStepSliderRow(
                icon = Icons.Rounded.SwapHoriz,
                iconColor = CategoryTileColors.Blue,
                title = "Horizontal Offset X",
                value = placement.horizontalOffsetDp,
                valueRange = -24f..48f,
                step = 0.1f,
                valueLabel = formatDp1(placement.horizontalOffsetDp),
            ) { v -> onUpdatePlacement { it.copy(horizontalOffsetDp = v) } }
            OcapsDivider()
            OcapsStepSliderRow(
                icon = Icons.Rounded.SwapVert,
                iconColor = CategoryTileColors.Indigo,
                title = "Top Offset Y",
                value = placement.verticalOffsetDp,
                valueRange = -16f..36f,
                step = 0.1f,
                valueLabel = formatDp1(placement.verticalOffsetDp),
            ) { v -> onUpdatePlacement { it.copy(verticalOffsetDp = v) } }
            OcapsDivider()
            OcapsStepSliderRow(
                icon = Icons.Rounded.RadioButtonUnchecked,
                iconColor = CategoryTileColors.Purple,
                title = "Hole Padding",
                value = placement.pillPaddingDp,
                valueRange = 1.0f..14.0f,
                step = 0.1f,
                valueLabel = formatDp1(placement.pillPaddingDp),
            ) { v -> onUpdatePlacement { it.copy(pillPaddingDp = v) } }
            OcapsDivider()
            OcapsStepSliderRow(
                icon = Icons.Rounded.CenterFocusStrong,
                iconColor = CategoryTileColors.Pink,
                title = "Camera Hole Radius",
                value = cutout.radiusPx,
                valueRange = 12f..40f,
                step = 0.5f,
                valueLabel = "${String.format(Locale.US, "%.1f", cutout.radiusPx)} px",
            ) { newRadius ->
                onSaveCalibration(
                    CutoutCalibration.fromActiveRotation(
                        centerXPx = cutout.centerXPx,
                        centerYPx = cutout.centerYPx,
                        radiusPx = newRadius,
                        screenWidthPx = cutout.screenWidthPx,
                        screenHeightPx = cutout.screenHeightPx,
                        rotation = cutout.rotation,
                    ),
                )
            }
        }

        OcapsSectionHeader("ColorOS Status Bar Clock")
        OcapsSettingsGroup {
            OcapsNavRow(
                icon = Icons.Rounded.Schedule,
                iconColor = CategoryTileColors.Teal,
                title = "Clock Handling Mode",
                subtitle =
                    if (placement.clockHandlingMode == ClockHandlingMode.OVERLAP) {
                        "Overlap clock cleanly"
                    } else {
                        "Shift pill right of clock"
                    },
                onClick = { clockDialog = true },
            )
            if (placement.clockHandlingMode == ClockHandlingMode.SHIFT) {
                OcapsDivider()
                OcapsStepSliderRow(
                    icon = Icons.Rounded.WidthNormal,
                    iconColor = CategoryTileColors.Amber,
                    title = "Clock Clearance Gap",
                    value = placement.clockReserveWidthDp,
                    valueRange = 32f..96f,
                    step = 1f,
                    valueLabel = "${placement.clockReserveWidthDp.roundToInt()} dp",
                ) { v -> onUpdatePlacement { it.copy(clockReserveWidthDp = v) } }
            }
        }

        FilledTonalButton(
            onClick = {
                onLiveCalibrationToggle(false)
                onOpenDragCanvas()
            },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            shape = RoundedCornerShape(16.dp),
        ) { Text("Open Interactive Drag Calibration Canvas") }
    }

    if (clockDialog) {
        OcapsChoiceDialog(
            title = "Status Bar Clock Handling",
            options = ClockHandlingMode.entries,
            selected = placement.clockHandlingMode,
            labelOf = {
                if (it == ClockHandlingMode.OVERLAP) "Overlap status bar clock" else "Shift compact pill past clock"
            },
            onSelect = { mode -> onUpdatePlacement { it.copy(clockHandlingMode = mode) } },
            onDismiss = { clockDialog = false },
        )
    }
}

@Suppress("LongMethod")
@Composable
fun SizeAndShapeScreen(
    settings: OverlaySettings,
    onUpdatePlacement: ((PlacementSettings) -> PlacementSettings) -> Unit,
    onBack: () -> Unit,
) {
    val placement = settings.placement
    var previewExpanded by remember { mutableStateOf(true) }

    OcapsPage(
        title = "Size & Shape",
        onBack = onBack,
        preview = {
            OcapsLiveCapsulePreview(
                settings = settings,
                expanded = previewExpanded,
                onToggleExpanded = { previewExpanded = !previewExpanded },
            )
        },
    ) {
        OcapsSectionHeader("Active Compact Capsule")
        OcapsSettingsGroup {
            OcapsStepSliderRow(
                Icons.Rounded.SwapHoriz,
                CategoryTileColors.Blue,
                "Extra Compact Width",
                placement.activeExtraWidthDp,
                0f..100f,
                2f,
                "+${placement.activeExtraWidthDp.roundToInt()} dp",
            ) { v -> onUpdatePlacement { it.copy(activeExtraWidthDp = v) } }
            OcapsDivider()
            OcapsStepSliderRow(
                Icons.Rounded.LineWeight,
                CategoryTileColors.Purple,
                "Extra Compact Height",
                placement.activeExtraHeightDp,
                0f..12f,
                0.5f,
                "+${formatDp1(placement.activeExtraHeightDp)}",
            ) { v -> onUpdatePlacement { it.copy(activeExtraHeightDp = v) } }
        }

        OcapsSectionHeader("Expanded Cards")
        OcapsSettingsGroup {
            OcapsStepSliderRow(
                Icons.Rounded.WidthNormal,
                CategoryTileColors.Indigo,
                "Expanded Card Width",
                placement.expandedWidthPercent.toFloat(),
                70f..98f,
                2f,
                "${placement.expandedWidthPercent}%",
            ) { v -> onUpdatePlacement { it.copy(expandedWidthPercent = v.roundToInt()) } }
            OcapsDivider()
            OcapsStepSliderRow(
                Icons.Rounded.TextIncrease,
                CategoryTileColors.Pink,
                "Text & Icon Scale",
                placement.contentScalePercent.toFloat(),
                80f..120f,
                5f,
                "${placement.contentScalePercent}%",
            ) { v -> onUpdatePlacement { it.copy(contentScalePercent = v.roundToInt()) } }
            OcapsDivider()
            OcapsStepSliderRow(
                Icons.Rounded.Height,
                CategoryTileColors.Teal,
                "Max Card Height",
                placement.expandedMaxHeightDp.toFloat(),
                180f..380f,
                10f,
                "${placement.expandedMaxHeightDp} dp",
            ) { v -> onUpdatePlacement { it.copy(expandedMaxHeightDp = v.roundToInt()) } }
            OcapsDivider()
            OcapsStepSliderRow(
                Icons.Rounded.RoundedCorner,
                CategoryTileColors.Orange,
                "Expanded Corner Radius",
                placement.expandedCornerRadiusDp,
                14f..40f,
                1f,
                "${placement.expandedCornerRadiusDp.roundToInt()} dp",
            ) { v -> onUpdatePlacement { it.copy(expandedCornerRadiusDp = v) } }
        }
    }
}

@Suppress("LongMethod")
@Composable
fun ColorAndMaterialScreen(
    settings: OverlaySettings,
    onUpdateAppearance: ((AppearanceSettings) -> AppearanceSettings) -> Unit,
    onBack: () -> Unit,
) {
    val appearance = settings.appearance
    var themeDialog by remember { mutableStateOf(false) }
    var materialDialog by remember { mutableStateOf(false) }
    var borderDialog by remember { mutableStateOf(false) }

    OcapsPage(
        title = "Color & Material",
        onBack = onBack,
        preview = { OcapsLiveCapsulePreview(settings = settings, expanded = true) },
    ) {
        OcapsSectionHeader("Companion App Palette")
        OcapsSettingsGroup {
            OcapsNavRow(
                Icons.Rounded.Palette,
                CategoryTileColors.Purple,
                "App Theme",
                appearance.themeMode.name.replace('_', ' '),
                onClick = { themeDialog = true },
            )
        }

        OcapsSectionHeader("Capsule Surface & Glass")
        OcapsSettingsGroup {
            OcapsNavRow(
                Icons.Rounded.Layers,
                CategoryTileColors.Blue,
                "Capsule Material",
                appearance.capsuleMaterial.name.replace('_', ' '),
                onClick = { materialDialog = true },
            )
            if (appearance.capsuleMaterial == CapsuleMaterial.FROSTED_GLASS) {
                OcapsDivider()
                OcapsStepSliderRow(
                    Icons.Rounded.Opacity,
                    CategoryTileColors.Teal,
                    "Frosted Glass Density",
                    appearance.glassAlpha * 100f,
                    55f..92f,
                    2f,
                    "${(appearance.glassAlpha * 100).roundToInt()}%",
                ) { v -> onUpdateAppearance { it.copy(glassAlpha = v / 100f) } }
            }
            OcapsDivider()
            OcapsNavRow(
                Icons.Rounded.BorderOuter,
                CategoryTileColors.Orange,
                "Capsule Border",
                appearance.borderStyle.name.replace('_', ' '),
                onClick = { borderDialog = true },
            )
            if (appearance.borderStyle != BorderStyle.NONE) {
                OcapsDivider()
                OcapsStepSliderRow(
                    Icons.Rounded.LineWeight,
                    CategoryTileColors.Indigo,
                    "Border Thickness",
                    appearance.borderWidthDp,
                    0.5f..3.0f,
                    0.5f,
                    formatDp1(appearance.borderWidthDp),
                ) { v -> onUpdateAppearance { it.copy(borderWidthDp = v) } }
            }
            if (appearance.borderStyle == BorderStyle.CUSTOM) {
                OcapsColorSwatchRow(
                    colors = BORDER_SWATCHES,
                    selectedArgb = appearance.customBorderColorArgb,
                    onSelect = { c -> onUpdateAppearance { it.copy(customBorderColorArgb = c) } },
                )
            }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.Layers,
                CategoryTileColors.Slate,
                "Capsule Shadow",
                "Subtle elevation shadow around the pill",
                appearance.shadowEnabled,
            ) { v -> onUpdateAppearance { it.copy(shadowEnabled = v) } }
        }
    }

    if (themeDialog) {
        OcapsChoiceDialog(
            title = "App Theme",
            options = ThemeMode.entries,
            selected = appearance.themeMode,
            labelOf = { it.name.replace('_', ' ') },
            onSelect = { m -> onUpdateAppearance { it.copy(themeMode = m) } },
            onDismiss = { themeDialog = false },
        )
    }
    if (materialDialog) {
        OcapsChoiceDialog(
            title = "Capsule Material",
            options = CapsuleMaterial.entries,
            selected = appearance.capsuleMaterial,
            labelOf = { it.name.replace('_', ' ') },
            onSelect = { m -> onUpdateAppearance { it.copy(capsuleMaterial = m) } },
            onDismiss = { materialDialog = false },
        )
    }
    if (borderDialog) {
        OcapsChoiceDialog(
            title = "Capsule Border",
            options = BorderStyle.entries,
            selected = appearance.borderStyle,
            labelOf = { it.name.replace('_', ' ') },
            onSelect = { m -> onUpdateAppearance { it.copy(borderStyle = m) } },
            onDismiss = { borderDialog = false },
        )
    }
}

private fun formatDp1(value: Float): String = "${String.format(Locale.US, "%.1f", value)} dp"

private val BORDER_SWATCHES =
    listOf(0xFF00C896L, 0xFF3B82F6L, 0xFFA855F7L, 0xFFEC4899L, 0xFFF59E0BL, 0xFFEF4444L, 0xFFFFFFFFL)
