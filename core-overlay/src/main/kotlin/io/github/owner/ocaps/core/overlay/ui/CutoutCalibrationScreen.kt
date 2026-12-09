package io.github.owner.ocaps.core.overlay.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.owner.ocaps.core.events.ClockHandlingMode
import io.github.owner.ocaps.core.events.IslandVisualState
import io.github.owner.ocaps.core.overlay.cutout.CutoutCalibration
import io.github.owner.ocaps.core.overlay.cutout.CutoutGeometry
import io.github.owner.ocaps.core.overlay.cutout.CutoutSource
import io.github.owner.ocaps.core.overlay.cutout.PillGeometryCalculator
import io.github.owner.ocaps.core.overlay.cutout.PillLayoutSpec
import kotlin.math.roundToInt

/**
 * Interactive full-screen camera cutout calibration experience.
 */
@Composable
fun CutoutCalibrationScreen(
    initialCutout: CutoutGeometry,
    pillPaddingDp: Float,
    clockHandlingMode: ClockHandlingMode,
    clockReserveWidthDp: Float,
    onSaveCalibration: (CutoutCalibration) -> Unit,
    onResetCalibration: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var centerX by remember(initialCutout) { mutableFloatStateOf(initialCutout.centerXPx) }
    var centerY by remember(initialCutout) { mutableFloatStateOf(initialCutout.centerYPx) }
    var radius by remember(initialCutout) { mutableFloatStateOf(initialCutout.radiusPx) }
    var previewExpanded by remember { mutableStateOf(false) }
    var canvasOriginInWindow by remember { mutableStateOf(Offset.Zero) }

    val previewCutout = initialCutout.copy(centerXPx = centerX, centerYPx = centerY, radiusPx = radius)
    val previewSpec =
        with(density) {
            PillGeometryCalculator.calculate(
                cutout = previewCutout,
                visualState = if (previewExpanded) IslandVisualState.EXPANDED else IslandVisualState.COMPACT,
                paddingPx = pillPaddingDp.dp.toPx(),
                compactContentWidthPx = 120.dp.toPx(),
                expandedWidthPx = 300.dp.toPx(),
                expandedHeightPx = 140.dp.toPx(),
                quickActionsHeightPx = 112.dp.toPx(),
                expandedCornerRadiusPx = 28.dp.toPx(),
                clockHandlingMode = clockHandlingMode,
                clockReserveWidthPx = clockReserveWidthDp.dp.toPx(),
                screenEdgeMarginPx = 12.dp.toPx(),
            )
        }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color(0xFF0A0D12))
                .onGloballyPositioned { canvasOriginInWindow = it.positionInWindow() }
                .pointerInput(initialCutout.screenWidthPx, initialCutout.screenHeightPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        centerX = (centerX + dragAmount.x).coerceIn(12f, (initialCutout.screenWidthPx - 12).toFloat())
                        centerY =
                            (centerY + dragAmount.y).coerceIn(
                                12f,
                                (initialCutout.screenHeightPx / 2f).coerceAtLeast(48f),
                            )
                    }
                },
    ) {
        CalibrationCanvasPreview(previewSpec, canvasOriginInWindow, centerX, centerY, radius)

        CalibrationControlSheet(
            source = initialCutout.source,
            centerX = centerX,
            centerY = centerY,
            radius = radius,
            previewExpanded = previewExpanded,
            onCenterChange = { nx, ny ->
                centerX = nx.coerceAtLeast(8f)
                centerY = ny.coerceAtLeast(8f)
            },
            onRadiusChange = { radius = it.coerceIn(8f, 56f) },
            onTogglePreview = { previewExpanded = !previewExpanded },
            onReset = onResetCalibration,
            onSave = {
                onSaveCalibration(
                    CutoutCalibration.fromActiveRotation(
                        centerXPx = centerX,
                        centerYPx = centerY,
                        radiusPx = radius,
                        screenWidthPx = initialCutout.screenWidthPx,
                        screenHeightPx = initialCutout.screenHeightPx,
                        rotation = initialCutout.rotation,
                    ),
                )
            },
            onBack = onBack,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .navigationBarsPadding(),
        )
    }
}

@Composable
private fun CalibrationCanvasPreview(
    previewSpec: PillLayoutSpec,
    originInWindow: Offset,
    centerX: Float,
    centerY: Float,
    radius: Float,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val ox = originInWindow.x
        val oy = originInWindow.y
        val pillTopLeft = Offset(previewSpec.leftPx - ox, previewSpec.topPx - oy)
        drawRoundRect(
            color = Color(0xFF00C896).copy(alpha = 0.18f),
            topLeft = pillTopLeft,
            size = Size(previewSpec.widthPx, previewSpec.heightPx),
            cornerRadius = CornerRadius(previewSpec.cornerRadiusPx, previewSpec.cornerRadiusPx),
        )
        drawRoundRect(
            color = Color(0xFF00C896),
            topLeft = pillTopLeft,
            size = Size(previewSpec.widthPx, previewSpec.heightPx),
            cornerRadius = CornerRadius(previewSpec.cornerRadiusPx, previewSpec.cornerRadiusPx),
            style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
        )
        val holeCenter = Offset(centerX - ox, centerY - oy)
        drawCircle(color = Color(0xFFFFD166).copy(alpha = 0.25f), radius = radius, center = holeCenter)
        drawCircle(color = Color(0xFFFFD166), radius = radius, center = holeCenter, style = Stroke(width = 3f))
        drawLine(
            Color(0xFFFFD166),
            Offset(holeCenter.x - radius - 14f, holeCenter.y),
            Offset(
                holeCenter.x + radius + 14f,
                holeCenter.y,
            ),
            1.5f,
        )
        drawLine(
            Color(0xFFFFD166),
            Offset(holeCenter.x, holeCenter.y - radius - 14f),
            Offset(
                holeCenter.x,
                holeCenter.y + radius + 14f,
            ),
            1.5f,
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun CalibrationControlSheet(
    source: CutoutSource,
    centerX: Float,
    centerY: Float,
    radius: Float,
    previewExpanded: Boolean,
    onCenterChange: (Float, Float) -> Unit,
    onRadiusChange: (Float) -> Unit,
    onTogglePreview: () -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CalibrationSheetHeader(onBack)
            Text(
                text =
                    "Source: ${source.name}  •  " +
                        "X=${centerX.roundToInt()}px  Y=${centerY.roundToInt()}px  " +
                        "R=${radius.roundToInt()}px",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            CalibrationRadiusControls(radius, onRadiusChange)
            CalibrationNudgeRow(
                previewExpanded = previewExpanded,
                onNudge = { dx, dy -> onCenterChange(centerX + dx, centerY + dy) },
                onTogglePreview = onTogglePreview,
            )
            Spacer(Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("System Auto")
                }
                Button(onClick = onSave, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Check, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Save Ring")
                }
            }
        }
    }
}

@Composable
private fun CalibrationSheetHeader(onBack: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Camera Cutout Calibration",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Drag anywhere above or use nudges to wrap the camera lens",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CalibrationRadiusControls(
    radius: Float,
    onRadiusChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Hole radius: ${radius.roundToInt()} px", style = MaterialTheme.typography.bodySmall)
            Slider(value = radius, onValueChange = onRadiusChange, valueRange = 10f..48f)
        }
        Spacer(Modifier.width(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FilledTonalIconButton(onClick = { onRadiusChange(radius - 1f) }) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease radius")
            }
            FilledTonalIconButton(onClick = { onRadiusChange(radius + 1f) }) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase radius")
            }
        }
    }
}

@Composable
private fun CalibrationNudgeRow(
    previewExpanded: Boolean,
    onNudge: (Float, Float) -> Unit,
    onTogglePreview: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(onClick = { onNudge(-1f, 0f) }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Nudge left")
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FilledTonalIconButton(onClick = { onNudge(0f, -1f) }) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Nudge up")
            }
            FilledTonalIconButton(onClick = { onNudge(0f, 1f) }) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Nudge down")
            }
        }
        FilledTonalIconButton(onClick = { onNudge(1f, 0f) }) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Nudge right")
        }
        FilledTonalButton(onClick = onTogglePreview) {
            Text(if (previewExpanded) "Preview Compact" else "Preview Expanded")
        }
    }
}
