package io.github.owner.ocaps.core.overlay.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.owner.ocaps.core.events.AnimationStyle
import io.github.owner.ocaps.core.events.BorderStyle
import io.github.owner.ocaps.core.events.CapsuleFontChoice
import io.github.owner.ocaps.core.events.CapsuleMaterial
import io.github.owner.ocaps.core.events.ClockHandlingMode
import io.github.owner.ocaps.core.events.EqualizerRate
import io.github.owner.ocaps.core.events.GlowColorMode
import io.github.owner.ocaps.core.events.IdleDisplayMode
import io.github.owner.ocaps.core.events.IdleQuickAction
import io.github.owner.ocaps.core.events.IslandVisualState
import io.github.owner.ocaps.core.events.PlayerStyle
import io.github.owner.ocaps.core.events.ThemeMode
import io.github.owner.ocaps.core.overlay.cutout.PillLayoutSpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Styling, motion, and appearance options passed to [CapsuleOverlayContent].
 */
data class CapsuleStyleConfig(
    val themeMode: ThemeMode,
    val animationStyle: AnimationStyle,
    val animationSpeed: Float,
    val animationsDisabled: Boolean,
    val clockHandlingMode: ClockHandlingMode,
    val capsuleMaterial: CapsuleMaterial = CapsuleMaterial.AMOLED_BLACK,
    val glassAlpha: Float = 0.78f,
    val borderStyle: BorderStyle = BorderStyle.SUBTLE,
    val borderWidthDp: Float = 1.0f,
    val customBorderColorArgb: Long = 0xFF00C896L,
    val shadowEnabled: Boolean = true,
    val playerStyle: PlayerStyle = PlayerStyle.WAVES,
    val vinylArtworkEnabled: Boolean = true,
    val glowEnabled: Boolean = true,
    val glowColorMode: GlowColorMode = GlowColorMode.ARTWORK,
    val glowColorArgb: Long = 0xFF00C896L,
    val glowStrength: Float = 0.6f,
    val fontChoice: CapsuleFontChoice = CapsuleFontChoice.SANS_GEOMETRIC,
    val fontWeightShift: Int = 0,
    val contentScalePercent: Int = 100,
    val reduceEffects: Boolean = false,
    val liveEqualizer: Boolean = true,
    val equalizerRate: EqualizerRate = EqualizerRate.FPS_60,
    val shakeEffects: Boolean = true,
    val idleDisplayMode: IdleDisplayMode = IdleDisplayMode.HOLE_RING,
    val idleQuickActions: Set<IdleQuickAction> = emptySet(),
    val notificationMaxLines: Int = 3,
    val batteryPercent: Int = 100,
    val isLiveCalibrating: Boolean = false,
)

/**
 * Callbacks invoked on capsule touch gestures, quick-actions, secondary bubble, and inline replies.
 */
data class CapsuleCallbacks(
    val onTap: () -> Unit,
    val onDoubleTap: () -> Unit = {},
    val onLongPress: () -> Unit,
    val onSwipeUpDismiss: () -> Unit,
    val onPullDownExpand: () -> Unit = {},
    val onHorizontalSwipe: (isNext: Boolean) -> Unit = {},
    val onSecondaryBubbleTap: () -> Unit = {},
    val onActionClick: (CapsuleActionItem) -> Unit,
    val onReplySubmit: (String) -> Unit = {},
    val onReplyFocusChange: (Boolean) -> Unit = {},
    val onSeek: (Float) -> Unit = {},
    val onFlashlightBrightness: (Float) -> Unit = {},
    val onIdleQuickAction: (IdleQuickAction) -> Unit = {},
)

/**
 * Lightweight 90Hz-friendly Compose renderer for the Ocaps capsule overlay, supporting
 * top-left OPPO A76 cutout wrapping, right-side secondary activity bubble, and live calibration ring.
 */
@Suppress("LongMethod", "CyclomaticComplexMethod")
@Composable
fun CapsuleOverlayContent(
    model: CapsuleRenderModel,
    layoutSpec: PillLayoutSpec,
    styleConfig: CapsuleStyleConfig,
    iconBitmap: Bitmap?,
    callbacks: CapsuleCallbacks,
    modifier: Modifier = Modifier,
    secondaryBitmap: Bitmap? = null,
    useWindowSpaceOffset: Boolean = false,
) {
    if (!styleConfig.isLiveCalibrating && (model.visualState == IslandVisualState.HIDDEN || layoutSpec.widthPx <= 0f)) {
        return
    }

    val widthAnim = remember { Animatable(layoutSpec.widthPx.coerceAtLeast(1f)) }
    val heightAnim = remember { Animatable(layoutSpec.heightPx.coerceAtLeast(1f)) }
    val cornerAnim = remember { Animatable(layoutSpec.cornerRadiusPx) }
    val shakeX = remember { Animatable(0f) }

    val noMotion = styleConfig.animationsDisabled || styleConfig.animationStyle == AnimationStyle.NONE
    val springSpec =
        remember(styleConfig.animationStyle, styleConfig.animationSpeed) {
            buildSpringSpec(styleConfig.animationStyle, styleConfig.animationSpeed)
        }

    AnimateLayoutBounds(layoutSpec, noMotion, springSpec, widthAnim, heightAnim, cornerAnim)
    TriggerShakeIfNeeded(model, styleConfig, noMotion, shakeX)

    val density = LocalDensity.current
    val palette =
        resolveCapsulePalette(
            themeMode = styleConfig.themeMode,
            material = styleConfig.capsuleMaterial,
            glassAlpha = styleConfig.glassAlpha,
            borderStyle = styleConfig.borderStyle,
            borderWidthDp = styleConfig.borderWidthDp,
            customBorderColorArgb = styleConfig.customBorderColorArgb,
            glowColorMode = styleConfig.glowColorMode,
            glowColorArgb = styleConfig.glowColorArgb,
            systemDark = isSystemInDarkTheme(),
            accent = Color(model.accentColorArgb),
        )

    val animWidthDp = with(density) { widthAnim.value.coerceAtLeast(1f).toDp() }
    val animHeightDp = with(density) { heightAnim.value.coerceAtLeast(1f).toDp() }
    val animCornerDp = with(density) { cornerAnim.value.coerceAtLeast(1f).toDp() }
    val offsetX = if (useWindowSpaceOffset) layoutSpec.leftPx.roundToInt() else 0
    val offsetY = if (useWindowSpaceOffset) layoutSpec.topPx.roundToInt() else 0

    Box(modifier = modifier) {
        if (styleConfig.isLiveCalibrating) {
            LiveCalibrationRedOverlay(
                layoutSpec = layoutSpec,
                modifier = Modifier.offset { IntOffset(offsetX, offsetY) }.size(animWidthDp, animHeightDp),
            )
            return
        }

        val isShiftedCompact =
            model.visualState == IslandVisualState.COMPACT &&
                styleConfig.clockHandlingMode == ClockHandlingMode.SHIFT &&
                layoutSpec.clockGapWidthPx > 0f

        val capsuleModifier =
            Modifier
                .offset { IntOffset(offsetX + shakeX.value.roundToInt(), offsetY) }
                .size(width = animWidthDp, height = animHeightDp)

        if (isShiftedCompact) {
            ShiftedCompactCapsule(
                model = model,
                layoutSpec = layoutSpec,
                styleConfig = styleConfig,
                palette = palette,
                iconBitmap = iconBitmap,
                animationsDisabled = noMotion,
                callbacks = callbacks,
                modifier = capsuleModifier,
            )
        } else {
            val showGlow =
                styleConfig.glowEnabled &&
                    !styleConfig.reduceEffects &&
                    model.visualState != IslandVisualState.IDLE
            val borderStroke =
                when {
                    showGlow ->
                        BorderStroke(
                            width = (palette.borderWidthDp.coerceAtLeast(1.2f)).dp,
                            color =
                                palette.glow.copy(
                                    alpha = (0.35f + styleConfig.glowStrength * 0.55f).coerceIn(0f, 1f),
                                ),
                        )

                    palette.borderWidthDp > 0f -> BorderStroke(palette.borderWidthDp.dp, palette.border)
                    else -> null
                }

            Surface(
                modifier = capsuleModifier.capsuleTouchModifier(model, callbacks),
                shape = RoundedCornerShape(animCornerDp),
                color = palette.container,
                contentColor = palette.onContainer,
                border = borderStroke,
                shadowElevation = if (styleConfig.shadowEnabled && !styleConfig.reduceEffects) 6.dp else 0.dp,
            ) {
                CapsuleBodyContent(
                    model = model,
                    layoutSpec = layoutSpec,
                    styleConfig = styleConfig,
                    palette = palette,
                    iconBitmap = iconBitmap,
                    animationsDisabled = noMotion,
                    callbacks = callbacks,
                )
            }
        }

        // Right-side Secondary Activity Bubble (specifically anchored right of the top-left OPPO A76 pill)
        val secondary = model.secondaryBubble
        if (secondary != null && layoutSpec.hasSecondaryBubble && model.visualState == IslandVisualState.COMPACT) {
            val bubbleSizeDp = with(density) { layoutSpec.bubbleSizePx.toDp() }
            val bOffX =
                if (useWindowSpaceOffset) {
                    layoutSpec.bubbleLeftPx.roundToInt()
                } else {
                    (layoutSpec.bubbleLeftPx - layoutSpec.leftPx).roundToInt()
                }
            val bOffY =
                if (useWindowSpaceOffset) {
                    layoutSpec.bubbleTopPx.roundToInt()
                } else {
                    (layoutSpec.bubbleTopPx - layoutSpec.topPx).roundToInt()
                }
            SecondaryActivityBubble(
                bubble = secondary,
                bitmap = secondaryBitmap,
                palette = palette,
                onTap = callbacks.onSecondaryBubbleTap,
                modifier = Modifier.offset { IntOffset(bOffX, bOffY) }.size(bubbleSizeDp),
            )
        }
    }
}

@Composable
private fun LiveCalibrationRedOverlay(
    layoutSpec: PillLayoutSpec,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(layoutSpec.holeCenterInPillXPx, layoutSpec.holeCenterInPillYPx)
        drawRoundRect(
            color = Color(0xCCEF4444),
            cornerRadius =
                androidx.compose.ui.geometry
                    .CornerRadius(layoutSpec.cornerRadiusPx),
        )
        drawRoundRect(
            color = Color.White,
            cornerRadius =
                androidx.compose.ui.geometry
                    .CornerRadius(layoutSpec.cornerRadiusPx),
            style = Stroke(width = 2.5f),
        )
        drawCircle(
            color = Color(0xFFFFD166),
            radius = layoutSpec.holeRadiusPx,
            center = center,
            style = Stroke(width = 2.5f),
        )
        drawLine(
            Color.White,
            Offset(center.x - layoutSpec.holeRadiusPx - 8f, center.y),
            Offset(center.x + layoutSpec.holeRadiusPx + 8f, center.y),
            1.5f,
        )
        drawLine(
            Color.White,
            Offset(center.x, center.y - layoutSpec.holeRadiusPx - 8f),
            Offset(center.x, center.y + layoutSpec.holeRadiusPx + 8f),
            1.5f,
        )
    }
}

@Composable
private fun SecondaryActivityBubble(
    bubble: SecondaryBubbleModel,
    bitmap: Bitmap?,
    palette: CapsulePalette,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = Color(bubble.accentColorArgb)
    Surface(
        modifier = modifier.clickable(onClick = onTap),
        shape = CircleShape,
        color = palette.container,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.6f)),
        shadowElevation = 4.dp,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            bubble.progressFraction?.let { frac ->
                Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 360f * frac.coerceIn(0f, 1f),
                        useCenter = false,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
            CapsuleLeadingArtwork(
                iconKey = bubble.iconKey,
                iconBitmap = bitmap,
                accent = accent,
                sizeDp = 16,
            )
        }
    }
}

@Composable
private fun TriggerShakeIfNeeded(
    model: CapsuleRenderModel,
    styleConfig: CapsuleStyleConfig,
    noMotion: Boolean,
    shakeX: Animatable<Float, AnimationVector1D>,
) {
    LaunchedEffect(model.eventId, model.shakeCapsule, styleConfig.shakeEffects, noMotion) {
        if (!model.shakeCapsule ||
            !styleConfig.shakeEffects ||
            styleConfig.reduceEffects ||
            noMotion
        ) {
            return@LaunchedEffect
        }
        val offsets = floatArrayOf(-10f, 10f, -7f, 7f, -3f, 0f)
        offsets.forEach { target ->
            shakeX.animateTo(target, tween(45))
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
            widthAnim.snapTo(layoutSpec.widthPx)
        } else {
            widthAnim.animateTo(layoutSpec.widthPx, springSpec)
        }
    }
    LaunchedEffect(layoutSpec.heightPx, animationsDisabled, springSpec) {
        if (animationsDisabled) {
            heightAnim.snapTo(layoutSpec.heightPx)
        } else {
            heightAnim.animateTo(layoutSpec.heightPx, springSpec)
        }
    }
    LaunchedEffect(layoutSpec.cornerRadiusPx, animationsDisabled, springSpec) {
        if (animationsDisabled) {
            cornerAnim.snapTo(layoutSpec.cornerRadiusPx)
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
            var accumulatedY = 0f
            detectVerticalDragGestures(
                onDragStart = { accumulatedY = 0f },
                onVerticalDrag = { _, dragAmount ->
                    accumulatedY += dragAmount
                    when {
                        accumulatedY < -28f -> {
                            accumulatedY = 0f
                            callbacks.onSwipeUpDismiss()
                        }

                        accumulatedY > 36f -> {
                            accumulatedY = 0f
                            callbacks.onPullDownExpand()
                        }
                    }
                },
            )
        }.pointerInput(model.eventId, model.visualState) {
            var accumulatedX = 0f
            detectHorizontalDragGestures(
                onDragStart = { accumulatedX = 0f },
                onHorizontalDrag = { _, dragAmount ->
                    accumulatedX += dragAmount
                    if (accumulatedX > 42f) {
                        accumulatedX = 0f
                        callbacks.onHorizontalSwipe(true)
                    } else if (accumulatedX < -42f) {
                        accumulatedX = 0f
                        callbacks.onHorizontalSwipe(false)
                    }
                },
            )
        }.combinedClickable(
            onClick = callbacks.onTap,
            onDoubleClick = callbacks.onDoubleTap,
            onLongClick = callbacks.onLongPress,
        )

@Composable
private fun CapsuleBodyContent(
    model: CapsuleRenderModel,
    layoutSpec: PillLayoutSpec,
    styleConfig: CapsuleStyleConfig,
    palette: CapsulePalette,
    iconBitmap: Bitmap?,
    animationsDisabled: Boolean,
    callbacks: CapsuleCallbacks,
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
            IslandVisualState.IDLE ->
                IdleContent(
                    layoutSpec = layoutSpec,
                    styleConfig = styleConfig,
                    palette = palette,
                )

            IslandVisualState.COMPACT ->
                CompactCapsuleContent(model, layoutSpec, styleConfig, palette, iconBitmap)

            IslandVisualState.EXPANDED ->
                ExpandedCapsuleRouter(model, layoutSpec, styleConfig, palette, iconBitmap, callbacks)

            IslandVisualState.QUICK_ACTIONS ->
                QuickActionsCapsuleContent(model, layoutSpec, palette, callbacks.onActionClick)

            IslandVisualState.HIDDEN -> Spacer(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun IdleContent(
    layoutSpec: PillLayoutSpec,
    styleConfig: CapsuleStyleConfig,
    palette: CapsulePalette,
) {
    if (styleConfig.idleDisplayMode == IdleDisplayMode.CLOCK_BATTERY) {
        val density = LocalDensity.current
        val contentStartDp = with(density) { layoutSpec.contentStartInPillXPx.toDp() }
        val timeText = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
        Row(
            modifier = Modifier.fillMaxSize().padding(start = contentStartDp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(timeText, color = palette.onContainer, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "${styleConfig.batteryPercent}%",
                color = palette.accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    } else {
        IdleRingContent(layoutSpec = layoutSpec, accent = palette.accent)
    }
}

@Composable
private fun ShiftedCompactCapsule(
    model: CapsuleRenderModel,
    layoutSpec: PillLayoutSpec,
    styleConfig: CapsuleStyleConfig,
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

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Surface(
            modifier = Modifier.size(ringSizeDp).capsuleTouchModifier(model, callbacks),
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
            shadowElevation = if (styleConfig.shadowEnabled) 3.dp else 0.dp,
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
                ShiftedCompactRow(animatedModel, styleConfig, palette, iconBitmap)
            }
        }
    }
}

@Composable
private fun ShiftedCompactRow(
    model: CapsuleRenderModel,
    styleConfig: CapsuleStyleConfig,
    palette: CapsulePalette,
    iconBitmap: Bitmap?,
) {
    val fontFamily = resolveFontFamily(styleConfig.fontChoice)
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CapsuleLeadingArtwork(model.iconKey, iconBitmap, palette.accent, sizeDp = 16)
        Text(
            text = model.title,
            color = palette.onContainer,
            fontSize = 12.sp,
            fontFamily = fontFamily,
            fontWeight = resolveFontWeight(FontWeight.SemiBold, styleConfig.fontWeightShift),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        model.badgeText?.let { badge ->
            Text(
                text = badge,
                color = if (model.isTimerUrgent) Color(0xFFEF4444) else palette.accent,
                fontSize = 11.sp,
                fontFamily = fontFamily,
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
    styleConfig: CapsuleStyleConfig,
    palette: CapsulePalette,
    iconBitmap: Bitmap?,
) {
    val density = LocalDensity.current
    val contentStartDp = with(density) { layoutSpec.contentStartInPillXPx.toDp() }
    val holeRadiusDp = with(density) { layoutSpec.holeRadiusPx.toDp() }
    val holeOffsetX = (layoutSpec.holeCenterInPillXPx - layoutSpec.holeRadiusPx).roundToInt()
    val holeOffsetY = (layoutSpec.holeCenterInPillYPx - layoutSpec.holeRadiusPx).roundToInt()
    val fontFamily = resolveFontFamily(styleConfig.fontChoice)

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier =
                Modifier
                    .offset { IntOffset(holeOffsetX, holeOffsetY) }
                    .size(holeRadiusDp * 2)
                    .border(1.dp, palette.accent.copy(alpha = 0.28f), CircleShape),
        )

        Row(
            modifier = Modifier.fillMaxSize().padding(start = contentStartDp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CapsuleLeadingArtwork(
                iconKey = model.iconKey,
                iconBitmap = iconBitmap,
                accent = palette.accent,
                sizeDp = 16,
                vinylSpin = model.showWaveform && styleConfig.vinylArtworkEnabled,
                isPlaying = model.isPlayingWaveform,
                reduceEffects = styleConfig.reduceEffects,
            )
            Text(
                text = model.title,
                color = palette.onContainer,
                fontSize = 12.sp,
                fontFamily = fontFamily,
                fontWeight = resolveFontWeight(FontWeight.SemiBold, styleConfig.fontWeightShift),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (model.showWaveform) {
                AnimatedWaveformBars(
                    isPlaying = model.isPlayingWaveform,
                    liveEqualizer = styleConfig.liveEqualizer && !styleConfig.reduceEffects,
                    rate = styleConfig.equalizerRate,
                    color = palette.accent,
                )
            } else {
                model.badgeText?.let { badge ->
                    Text(
                        text = badge,
                        color = if (model.isTimerUrgent) Color(0xFFEF4444) else palette.accent,
                        fontSize = 11.sp,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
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
        if (layoutSpec.isBelowStatusBar) {
            0.dp
        } else {
            with(density) { (layoutSpec.contentStartInPillXPx - 14.dp.toPx()).coerceAtLeast(0f).toDp() }
        }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = holeLeftReserveDp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = model.title,
                color = palette.onContainer,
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
