package io.github.owner.ocaps.core.overlay.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.owner.ocaps.core.events.AnimationStyle
import io.github.owner.ocaps.core.events.ClockHandlingMode
import io.github.owner.ocaps.core.events.IslandVisualState
import io.github.owner.ocaps.core.events.ThemeMode
import io.github.owner.ocaps.core.overlay.cutout.PillLayoutSpec
import kotlin.math.roundToInt

/**
 * Styling and motion options passed to [CapsuleOverlayContent].
 */
data class CapsuleStyleConfig(
    val themeMode: ThemeMode,
    val animationStyle: AnimationStyle,
    val animationSpeed: Float,
    val animationsDisabled: Boolean,
    val clockHandlingMode: ClockHandlingMode,
)

/**
 * Callbacks invoked on capsule touch gestures and quick-action clicks.
 */
data class CapsuleCallbacks(
    val onTap: () -> Unit,
    val onLongPress: () -> Unit,
    val onSwipeUpDismiss: () -> Unit,
    val onActionClick: (CapsuleActionItem) -> Unit,
)

/**
 * Lightweight 90Hz-friendly Compose renderer for the Ocaps capsule overlay.
 *
 * Avoids heavy blur/shaders and keeps overdraw minimal while preserving concentric
 * alignment around the top-left camera hole.
 */
@Composable
fun CapsuleOverlayContent(
    model: CapsuleRenderModel,
    layoutSpec: PillLayoutSpec,
    styleConfig: CapsuleStyleConfig,
    iconBitmap: Bitmap?,
    callbacks: CapsuleCallbacks,
    modifier: Modifier = Modifier,
) {
    if (model.visualState == IslandVisualState.HIDDEN || layoutSpec.widthPx <= 0f) {
        return
    }

    val widthAnim = remember { Animatable(layoutSpec.widthPx) }
    val heightAnim = remember { Animatable(layoutSpec.heightPx) }
    val cornerAnim = remember { Animatable(layoutSpec.cornerRadiusPx) }
    val springSpec =
        remember(styleConfig.animationStyle, styleConfig.animationSpeed) {
            buildSpringSpec(styleConfig.animationStyle, styleConfig.animationSpeed)
        }

    AnimateLayoutBounds(layoutSpec, styleConfig.animationsDisabled, springSpec, widthAnim, heightAnim, cornerAnim)

    val density = LocalDensity.current
    val palette = resolveCapsulePalette(styleConfig.themeMode, isSystemInDarkTheme(), Color(model.accentColorArgb))
    val animWidthDp = with(density) { widthAnim.value.coerceAtLeast(1f).toDp() }
    val animHeightDp = with(density) { heightAnim.value.coerceAtLeast(1f).toDp() }
    val animCornerDp = with(density) { cornerAnim.value.coerceAtLeast(1f).toDp() }

    val isShiftedCompact =
        model.visualState == IslandVisualState.COMPACT &&
            styleConfig.clockHandlingMode == ClockHandlingMode.SHIFT &&
            layoutSpec.clockGapWidthPx > 0f

    if (isShiftedCompact) {
        ShiftedCompactCapsule(
            model = model,
            layoutSpec = layoutSpec,
            palette = palette,
            iconBitmap = iconBitmap,
            animationsDisabled = styleConfig.animationsDisabled,
            callbacks = callbacks,
            modifier = modifier.size(width = animWidthDp, height = animHeightDp),
        )
    } else {
        Surface(
            modifier =
                modifier
                    .size(width = animWidthDp, height = animHeightDp)
                    .capsuleTouchModifier(model, callbacks),
            shape = RoundedCornerShape(animCornerDp),
            color = palette.container,
            contentColor = palette.onContainer,
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 4.dp,
        ) {
            CapsuleBodyContent(
                model = model,
                layoutSpec = layoutSpec,
                palette = palette,
                iconBitmap = iconBitmap,
                animationsDisabled = styleConfig.animationsDisabled,
                onActionClick = callbacks.onActionClick,
            )
        }
    }
}

@Composable
private fun AnimateLayoutBounds(
    layoutSpec: PillLayoutSpec,
    animationsDisabled: Boolean,
    springSpec: SpringSpec<Float>,
    widthAnim: Animatable<Float, AnimationVector1D>,
    heightAnim: Animatable<Float, AnimationVector1D>,
    cornerAnim: Animatable<Float, AnimationVector1D>,
) {
    LaunchedEffect(layoutSpec.widthPx, animationsDisabled, springSpec) {
        if (animationsDisabled) {
            widthAnim.snapTo(
                layoutSpec.widthPx,
            )
        } else {
            widthAnim.animateTo(layoutSpec.widthPx, springSpec)
        }
    }
    LaunchedEffect(layoutSpec.heightPx, animationsDisabled, springSpec) {
        if (animationsDisabled) {
            heightAnim.snapTo(
                layoutSpec.heightPx,
            )
        } else {
            heightAnim.animateTo(layoutSpec.heightPx, springSpec)
        }
    }
    LaunchedEffect(layoutSpec.cornerRadiusPx, animationsDisabled, springSpec) {
        if (animationsDisabled) {
            cornerAnim.snapTo(
                layoutSpec.cornerRadiusPx,
            )
        } else {
            cornerAnim.animateTo(layoutSpec.cornerRadiusPx, springSpec)
        }
    }
}

private fun Modifier.capsuleTouchModifier(
    model: CapsuleRenderModel,
    callbacks: CapsuleCallbacks,
): Modifier =
    this
        .pointerInput(model.eventId, model.visualState) {
            var accumulatedDragY = 0f
            detectVerticalDragGestures(
                onDragStart = { accumulatedDragY = 0f },
                onVerticalDrag = { _, dragAmount ->
                    accumulatedDragY += dragAmount
                    if (accumulatedDragY < -28f) {
                        accumulatedDragY = 0f
                        callbacks.onSwipeUpDismiss()
                    }
                },
            )
        }.combinedClickable(
            onClick = callbacks.onTap,
            onLongClick = callbacks.onLongPress,
        )

@Composable
private fun CapsuleBodyContent(
    model: CapsuleRenderModel,
    layoutSpec: PillLayoutSpec,
    palette: CapsulePalette,
    iconBitmap: Bitmap?,
    animationsDisabled: Boolean,
    onActionClick: (CapsuleActionItem) -> Unit,
) {
    AnimatedContent(
        targetState = model.visualState,
        transitionSpec = {
            val dur = if (animationsDisabled) 0 else 150
            fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
        },
        label = "capsule_state_transition",
    ) { targetState ->
        when (targetState) {
            IslandVisualState.IDLE -> IdleRingContent(layoutSpec = layoutSpec, accent = palette.accent)
            IslandVisualState.COMPACT -> CompactCapsuleContent(model, layoutSpec, palette, iconBitmap)
            IslandVisualState.EXPANDED -> ExpandedCapsuleContent(model, layoutSpec, palette, iconBitmap, onActionClick)
            IslandVisualState.QUICK_ACTIONS -> QuickActionsCapsuleContent(model, layoutSpec, palette, onActionClick)
            IslandVisualState.HIDDEN -> Spacer(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun ShiftedCompactCapsule(
    model: CapsuleRenderModel,
    layoutSpec: PillLayoutSpec,
    palette: CapsulePalette,
    iconBitmap: Bitmap?,
    animationsDisabled: Boolean,
    callbacks: CapsuleCallbacks,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val ringSizeDp = with(density) { layoutSpec.heightPx.toDp() }
    val gapDp = with(density) { layoutSpec.clockGapWidthPx.toDp() }
    val chipWidthDp =
        with(density) {
            (layoutSpec.widthPx - layoutSpec.contentStartInPillXPx).coerceAtLeast(24f).toDp()
        }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier =
                Modifier
                    .size(ringSizeDp)
                    .capsuleTouchModifier(model, callbacks),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, palette.accent.copy(alpha = 0.85f)),
        ) {
            IdleRingContent(layoutSpec = layoutSpec, accent = palette.accent)
        }
        Spacer(modifier = Modifier.width(gapDp))
        Surface(
            modifier =
                Modifier
                    .width(chipWidthDp)
                    .fillMaxHeight()
                    .capsuleTouchModifier(model, callbacks),
            shape = RoundedCornerShape(ringSizeDp / 2f),
            color = palette.container,
            contentColor = palette.onContainer,
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 3.dp,
        ) {
            AnimatedContent(
                targetState = model,
                contentKey = { "${it.eventId}:${it.title}:${it.badgeText}:${it.iconKey}" },
                transitionSpec = {
                    val dur = if (animationsDisabled) 0 else 120
                    fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
                },
                label = "shifted_compact_content",
            ) { animatedModel ->
                ShiftedCompactRow(animatedModel, palette, iconBitmap)
            }
        }
    }
}

@Composable
private fun ShiftedCompactRow(
    model: CapsuleRenderModel,
    palette: CapsulePalette,
    iconBitmap: Bitmap?,
) {
    Row(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CapsuleLeadingIcon(
            iconKey = model.iconKey,
            iconBitmap = iconBitmap,
            accent = palette.accent,
            sizeDp = 16,
        )
        Text(
            text = model.title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        model.badgeText?.let { badge ->
            Text(
                text = badge,
                color = palette.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun IdleRingContent(
    layoutSpec: PillLayoutSpec,
    accent: Color,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(layoutSpec.holeCenterInPillXPx, layoutSpec.holeCenterInPillYPx)
        val ringRadius = layoutSpec.holeRadiusPx + 2.5f
        drawCircle(
            color = accent.copy(alpha = 0.72f),
            radius = ringRadius,
            center = center,
            style = Stroke(width = 2.2f, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun CompactCapsuleContent(
    model: CapsuleRenderModel,
    layoutSpec: PillLayoutSpec,
    palette: CapsulePalette,
    iconBitmap: Bitmap?,
) {
    val density = LocalDensity.current
    val contentStartDp = with(density) { layoutSpec.contentStartInPillXPx.toDp() }
    val holeRadiusDp = with(density) { layoutSpec.holeRadiusPx.toDp() }
    val holeOffsetX = (layoutSpec.holeCenterInPillXPx - layoutSpec.holeRadiusPx).roundToInt()
    val holeOffsetY = (layoutSpec.holeCenterInPillYPx - layoutSpec.holeRadiusPx).roundToInt()

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier =
                Modifier
                    .offset { IntOffset(holeOffsetX, holeOffsetY) }
                    .size(holeRadiusDp * 2)
                    .border(1.dp, palette.accent.copy(alpha = 0.28f), CircleShape),
        )

        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(start = contentStartDp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CapsuleLeadingIcon(model.iconKey, iconBitmap, palette.accent, sizeDp = 16)
            Text(
                text = model.title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (model.showWaveform) {
                MiniWaveformIndicator(model.isPlayingWaveform, palette.accent)
            } else {
                model.badgeText?.let { badge ->
                    Text(
                        text = badge,
                        color = palette.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedCapsuleContent(
    model: CapsuleRenderModel,
    layoutSpec: PillLayoutSpec,
    palette: CapsulePalette,
    iconBitmap: Bitmap?,
    onActionClick: (CapsuleActionItem) -> Unit,
) {
    val density = LocalDensity.current
    val holeTopReserveDp =
        with(density) {
            (layoutSpec.holeCenterInPillYPx - layoutSpec.holeRadiusPx).coerceAtLeast(8f).toDp()
        }
    val holeLeftReserveDp =
        with(density) {
            layoutSpec.contentStartInPillXPx.coerceAtLeast(36f).toDp()
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 14.dp, top = holeTopReserveDp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        ExpandedHeaderRow(
            model = model,
            palette = palette,
            iconBitmap = iconBitmap,
            startPaddingDp = (holeLeftReserveDp - 14.dp).coerceAtLeast(0.dp),
        )

        model.progressFraction?.let { progress ->
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                color = palette.accent,
                trackColor = palette.onContainer.copy(alpha = 0.16f),
            )
        }

        if (model.actions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                model.actions.take(4).forEach { action ->
                    ActionChipButton(action = action, palette = palette, onClick = { onActionClick(action) })
                }
            }
        }
    }
}

@Composable
private fun ExpandedHeaderRow(
    model: CapsuleRenderModel,
    palette: CapsulePalette,
    iconBitmap: Bitmap?,
    startPaddingDp: androidx.compose.ui.unit.Dp,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = startPaddingDp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CapsuleLeadingIcon(model.iconKey, iconBitmap, palette.accent, sizeDp = 34)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = model.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (model.subtitle.isNotBlank()) {
                Text(
                    text = model.subtitle,
                    fontSize = 12.sp,
                    color = palette.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        model.badgeText?.let { badge ->
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.accent.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = badge,
                    color = palette.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun QuickActionsCapsuleContent(
    model: CapsuleRenderModel,
    layoutSpec: PillLayoutSpec,
    palette: CapsulePalette,
    onActionClick: (CapsuleActionItem) -> Unit,
) {
    val density = LocalDensity.current
    val holeLeftReserveDp =
        with(density) {
            layoutSpec.contentStartInPillXPx.coerceAtLeast(36f).toDp()
        }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = (holeLeftReserveDp - 14.dp).coerceAtLeast(0.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = model.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "Quick Actions",
                fontSize = 11.sp,
                color = palette.accent,
                fontWeight = FontWeight.Medium,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val actions =
                model.actions.ifEmpty {
                    listOf(CapsuleActionItem("dismiss", "Dismiss", CapsuleIconKey.DISMISS, isPrimary = true))
                }
            actions.take(3).forEach { action ->
                ActionChipButton(
                    action = action,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = { onActionClick(action) },
                )
            }
        }
    }
}

@Composable
private fun ActionChipButton(
    action: CapsuleActionItem,
    palette: CapsulePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (action.isPrimary) palette.accent.copy(alpha = 0.22f) else palette.onContainer.copy(alpha = 0.1f)
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(14.dp))
                .background(bg)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        Icon(
            imageVector = vectorForIconKey(action.iconKey),
            contentDescription = action.label,
            tint = if (action.isPrimary) palette.accent else palette.onContainer,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = action.label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CapsuleLeadingIcon(
    iconKey: CapsuleIconKey,
    iconBitmap: Bitmap?,
    accent: Color,
    sizeDp: Int,
) {
    if (iconBitmap != null && !iconBitmap.isRecycled) {
        Image(
            bitmap = iconBitmap.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .size(sizeDp.dp)
                    .clip(CircleShape),
        )
    } else {
        Icon(
            imageVector = vectorForIconKey(iconKey),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(sizeDp.dp),
        )
    }
}

@Composable
private fun MiniWaveformIndicator(
    isPlaying: Boolean,
    color: Color,
) {
    val heights = if (isPlaying) listOf(6.dp, 12.dp, 8.dp, 11.dp) else listOf(4.dp, 4.dp, 4.dp, 4.dp)
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        heights.forEach { barHeight ->
            Box(
                modifier =
                    Modifier
                        .width(2.5.dp)
                        .height(barHeight)
                        .clip(RoundedCornerShape(1.dp))
                        .background(color),
            )
        }
    }
}

private fun vectorForIconKey(key: CapsuleIconKey): ImageVector =
    when (key) {
        CapsuleIconKey.CAPSULE -> Icons.Rounded.RadioButtonChecked
        CapsuleIconKey.NOTIFICATION -> Icons.Rounded.Notifications
        CapsuleIconKey.PLAY -> Icons.Rounded.PlayArrow
        CapsuleIconKey.PAUSE -> Icons.Rounded.Pause
        CapsuleIconKey.NEXT -> Icons.Rounded.SkipNext
        CapsuleIconKey.PREVIOUS -> Icons.Rounded.SkipPrevious
        CapsuleIconKey.BATTERY_CHARGING -> Icons.Rounded.BatteryChargingFull
        CapsuleIconKey.BATTERY_LOW -> Icons.Rounded.BatteryAlert
        CapsuleIconKey.TIMER -> Icons.Rounded.Timer
        CapsuleIconKey.STOP -> Icons.Rounded.Stop
        CapsuleIconKey.DISMISS -> Icons.Rounded.Close
        CapsuleIconKey.OPEN -> Icons.AutoMirrored.Rounded.OpenInNew
    }

private data class CapsulePalette(
    val container: Color,
    val onContainer: Color,
    val mutedText: Color,
    val border: Color,
    val accent: Color,
)

private fun resolveCapsulePalette(
    themeMode: ThemeMode,
    systemDark: Boolean,
    accent: Color,
): CapsulePalette {
    val useDark =
        when (themeMode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK, ThemeMode.AMOLED_CAPSULE -> true
        }
    return when {
        themeMode == ThemeMode.AMOLED_CAPSULE ->
            CapsulePalette(
                container = Color(0xFF000000),
                onContainer = Color(0xFFF5F7FA),
                mutedText = Color(0xFFA9B2BE),
                border = Color(0xFF232830),
                accent = accent,
            )

        useDark ->
            CapsulePalette(
                container = Color(0xFF14181E),
                onContainer = Color(0xFFF3F6FB),
                mutedText = Color(0xFFB4BDC9),
                border = Color(0xFF2A313C),
                accent = accent,
            )

        else ->
            CapsulePalette(
                container = Color(0xFFF7F9FC),
                onContainer = Color(0xFF12161C),
                mutedText = Color(0xFF56606E),
                border = Color(0xFFDCE2EC),
                accent = accent,
            )
    }
}

private fun buildSpringSpec(
    style: AnimationStyle,
    speed: Float,
): SpringSpec<Float> {
    val clampedSpeed = speed.coerceIn(0.5f, 1.8f)
    val baseStiffness =
        when (style) {
            AnimationStyle.BOUNCY -> Spring.StiffnessMediumLow
            AnimationStyle.SMOOTH -> Spring.StiffnessLow
            AnimationStyle.SNAPPY -> Spring.StiffnessMedium
        }
    val damping =
        when (style) {
            AnimationStyle.BOUNCY -> 0.68f
            AnimationStyle.SMOOTH -> Spring.DampingRatioNoBouncy
            AnimationStyle.SNAPPY -> 0.85f
        }
    return spring(dampingRatio = damping, stiffness = baseStiffness * clampedSpeed)
}
