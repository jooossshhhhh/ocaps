package io.github.owner.ocaps.core.overlay.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.owner.ocaps.core.events.IdleQuickAction
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.PlayerStyle
import io.github.owner.ocaps.core.overlay.cutout.PillLayoutSpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ExpandedCapsuleRouter(
    model: CapsuleRenderModel,
    layoutSpec: PillLayoutSpec,
    styleConfig: CapsuleStyleConfig,
    palette: CapsulePalette,
    iconBitmap: Bitmap?,
    callbacks: CapsuleCallbacks,
) {
    val density = LocalDensity.current
    val topReserveDp =
        if (layoutSpec.isBelowStatusBar) {
            14.dp
        } else {
            with(density) { (layoutSpec.holeCenterInPillYPx - layoutSpec.holeRadiusPx).coerceAtLeast(10f).toDp() }
        }
    val headerStartDp =
        if (layoutSpec.isBelowStatusBar) {
            0.dp
        } else {
            with(density) { (layoutSpec.contentStartInPillXPx - 14.dp.toPx()).coerceAtLeast(0f).toDp() }
        }

    when {
        model.isIdlePanel ->
            ExpandedIdleQuickPanel(
                styleConfig = styleConfig,
                palette = palette,
                topReserveDp = topReserveDp,
                headerStartDp = headerStartDp,
                onQuickAction = callbacks.onIdleQuickAction,
            )

        model.eventType == IslandEventType.MEDIA ->
            ExpandedMediaPlayerCard(
                model = model,
                styleConfig = styleConfig,
                palette = palette,
                iconBitmap = iconBitmap,
                topReserveDp = topReserveDp,
                headerStartDp = headerStartDp,
                callbacks = callbacks,
            )

        model.eventType == IslandEventType.FLASHLIGHT ->
            ExpandedFlashlightCard(
                model = model,
                styleConfig = styleConfig,
                palette = palette,
                topReserveDp = topReserveDp,
                headerStartDp = headerStartDp,
                callbacks = callbacks,
            )

        model.isRingProgress ->
            ExpandedRingProgressCard(
                model = model,
                styleConfig = styleConfig,
                palette = palette,
                topReserveDp = topReserveDp,
                headerStartDp = headerStartDp,
                callbacks = callbacks,
            )

        else ->
            ExpandedStandardCard(
                model = model,
                styleConfig = styleConfig,
                palette = palette,
                iconBitmap = iconBitmap,
                topReserveDp = topReserveDp,
                headerStartDp = headerStartDp,
                callbacks = callbacks,
            )
    }
}

@Suppress("LongMethod")
@Composable
private fun ExpandedMediaPlayerCard(
    model: CapsuleRenderModel,
    styleConfig: CapsuleStyleConfig,
    palette: CapsulePalette,
    iconBitmap: Bitmap?,
    topReserveDp: Dp,
    headerStartDp: Dp,
    callbacks: CapsuleCallbacks,
) {
    val fontFamily = resolveFontFamily(styleConfig.fontChoice)
    val scale = styleConfig.contentScalePercent / 100f
    Box(modifier = Modifier.fillMaxSize()) {
        if (styleConfig.playerStyle == PlayerStyle.WAVES && !styleConfig.reduceEffects) {
            WavesArtworkBackdrop(accent = palette.accent, modifier = Modifier.fillMaxSize())
        }
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(start = 14.dp, end = 14.dp, top = topReserveDp, bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = headerStartDp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CapsuleLeadingArtwork(
                    iconKey = model.iconKey,
                    iconBitmap = iconBitmap,
                    accent = palette.accent,
                    sizeDp = if (styleConfig.playerStyle == PlayerStyle.WAVES) 42 else 36,
                    vinylSpin = styleConfig.vinylArtworkEnabled,
                    isPlaying = model.isPlayingWaveform,
                    reduceEffects = styleConfig.reduceEffects,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = model.title,
                        color = palette.onContainer,
                        fontSize = (14f * scale).sp,
                        fontFamily = fontFamily,
                        fontWeight = resolveFontWeight(FontWeight.Bold, styleConfig.fontWeightShift),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (model.subtitle.isNotBlank()) {
                        Text(
                            text = model.subtitle,
                            color = palette.mutedText,
                            fontSize = (12f * scale).sp,
                            fontFamily = fontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                AnimatedWaveformBars(
                    isPlaying = model.isPlayingWaveform,
                    liveEqualizer = styleConfig.liveEqualizer && !styleConfig.reduceEffects,
                    rate = styleConfig.equalizerRate,
                    color = palette.accent,
                    barCount = 4,
                    maxHeightDp = 16f,
                )
            }

            model.progressFraction?.let { progress ->
                var dragValue by remember(progress) { mutableFloatStateOf(progress) }
                Slider(
                    value = dragValue,
                    onValueChange = { dragValue = it },
                    onValueChangeFinished = { callbacks.onSeek(dragValue) },
                    modifier = Modifier.fillMaxWidth().height(20.dp),
                    colors =
                        SliderDefaults.colors(
                            thumbColor = palette.onContainer,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.onContainer.copy(alpha = 0.18f),
                        ),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                model.actions.take(4).forEach { action ->
                    ActionChipButton(
                        action = action,
                        palette = palette,
                        fontFamily = fontFamily,
                        onClick = { callbacks.onActionClick(action) },
                    )
                }
            }
        }
    }
}

@Suppress("LongMethod")
@Composable
private fun ExpandedStandardCard(
    model: CapsuleRenderModel,
    styleConfig: CapsuleStyleConfig,
    palette: CapsulePalette,
    iconBitmap: Bitmap?,
    topReserveDp: Dp,
    headerStartDp: Dp,
    callbacks: CapsuleCallbacks,
) {
    val fontFamily = resolveFontFamily(styleConfig.fontChoice)
    val scale = styleConfig.contentScalePercent / 100f
    var replying by remember(model.eventId) { mutableStateOf(false) }
    var replyDraft by remember(model.eventId) { mutableStateOf("") }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 14.dp, top = topReserveDp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = headerStartDp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CapsuleLeadingArtwork(model.iconKey, iconBitmap, palette.accent, sizeDp = 34)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.title,
                    color = palette.onContainer,
                    fontSize = (14f * scale).sp,
                    fontFamily = fontFamily,
                    fontWeight = resolveFontWeight(FontWeight.Bold, styleConfig.fontWeightShift),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (model.subtitle.isNotBlank()) {
                    Text(
                        text = model.subtitle,
                        color = palette.mutedText,
                        fontSize = (12f * scale).sp,
                        fontFamily = fontFamily,
                        maxLines = styleConfig.notificationMaxLines.coerceIn(1, 4),
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            model.badgeText?.let { badge ->
                Box(
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accent.copy(alpha = 0.18f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = badge,
                        color = palette.accent,
                        fontSize = 11.sp,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }

        model.progressFraction?.let { progress ->
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                color = palette.accent,
                trackColor = palette.onContainer.copy(alpha = 0.16f),
            )
        }

        if (replying) {
            InlineReplyRow(
                draft = replyDraft,
                palette = palette,
                onDraftChange = { replyDraft = it },
                onSend = {
                    val trimmed = replyDraft.trim()
                    if (trimmed.isNotEmpty()) {
                        callbacks.onReplySubmit(trimmed)
                    }
                    replyDraft = ""
                    replying = false
                    callbacks.onReplyFocusChange(false)
                },
            )
        } else if (model.actions.isNotEmpty() || model.canReply) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (model.canReply) {
                    ActionChipButton(
                        action = CapsuleActionItem("inline_reply", "Reply", CapsuleIconKey.REPLY, isPrimary = true),
                        palette = palette,
                        fontFamily = fontFamily,
                        onClick = {
                            replying = true
                            callbacks.onReplyFocusChange(true)
                        },
                    )
                }
                model.actions.take(3).forEach { action ->
                    ActionChipButton(
                        action = action,
                        palette = palette,
                        fontFamily = fontFamily,
                        onClick = { callbacks.onActionClick(action) },
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineReplyRow(
    draft: String,
    palette: CapsulePalette,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.onContainer.copy(alpha = 0.12f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BasicTextField(
            value = draft,
            onValueChange = onDraftChange,
            singleLine = true,
            cursorBrush = SolidColor(palette.accent),
            textStyle = TextStyle(color = palette.onContainer, fontSize = 13.sp),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (draft.isEmpty()) {
                    Text("Type a reply…", color = palette.mutedText, fontSize = 13.sp)
                }
                inner()
            },
        )
        Box(
            modifier =
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .clickable(onClick = onSend),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = "Send reply",
                tint = Color.Black,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun ExpandedRingProgressCard(
    model: CapsuleRenderModel,
    styleConfig: CapsuleStyleConfig,
    palette: CapsulePalette,
    topReserveDp: Dp,
    headerStartDp: Dp,
    callbacks: CapsuleCallbacks,
) {
    val fontFamily = resolveFontFamily(styleConfig.fontChoice)
    val ringColor = if (model.isTimerUrgent) Color(0xFFEF4444) else palette.accent
    val fraction = (model.progressFraction ?: 0.7f).coerceIn(0f, 1f)

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 14.dp, top = topReserveDp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = headerStartDp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = palette.onContainer.copy(alpha = 0.16f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke,
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * fraction,
                        useCenter = false,
                        style = stroke,
                    )
                }
                Icon(
                    imageVector = vectorForIconKey(model.iconKey),
                    contentDescription = null,
                    tint = ringColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.badgeText ?: model.title,
                    color = ringColor,
                    fontSize = 18.sp,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                Text(
                    text = "${model.title} • ${model.subtitle}",
                    color = palette.mutedText,
                    fontSize = 12.sp,
                    fontFamily = fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (model.actions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                model.actions.take(3).forEach { action ->
                    ActionChipButton(
                        action = action,
                        palette = palette,
                        fontFamily = fontFamily,
                        onClick = { callbacks.onActionClick(action) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedFlashlightCard(
    model: CapsuleRenderModel,
    styleConfig: CapsuleStyleConfig,
    palette: CapsulePalette,
    topReserveDp: Dp,
    headerStartDp: Dp,
    callbacks: CapsuleCallbacks,
) {
    val fontFamily = resolveFontFamily(styleConfig.fontChoice)
    var brightness by remember(model.progressFraction) { mutableFloatStateOf(model.progressFraction ?: 1f) }
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 14.dp, top = topReserveDp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = headerStartDp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.FlashlightOn,
                contentDescription = null,
                tint = Color(0xFFFACC15),
                modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(model.title, color = palette.onContainer, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(model.subtitle, color = palette.mutedText, fontSize = 12.sp)
            }
            model.actions.firstOrNull()?.let { action ->
                ActionChipButton(
                    action = action,
                    palette = palette,
                    fontFamily = fontFamily,
                    onClick = { callbacks.onActionClick(action) },
                )
            }
        }
        Slider(
            value = brightness,
            onValueChange = {
                brightness = it
                callbacks.onFlashlightBrightness(it)
            },
            valueRange = 0.1f..1f,
            colors =
                SliderDefaults.colors(
                    thumbColor = Color(0xFFFACC15),
                    activeTrackColor = Color(0xFFFACC15),
                    inactiveTrackColor = palette.onContainer.copy(alpha = 0.18f),
                ),
        )
    }
}

@Composable
private fun ExpandedIdleQuickPanel(
    styleConfig: CapsuleStyleConfig,
    palette: CapsulePalette,
    topReserveDp: Dp,
    headerStartDp: Dp,
    onQuickAction: (IdleQuickAction) -> Unit,
) {
    val fontFamily = resolveFontFamily(styleConfig.fontChoice)
    val timeText = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateText = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date()) }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 14.dp, top = topReserveDp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = headerStartDp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = timeText,
                    color = palette.onContainer,
                    fontSize = 18.sp,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = dateText,
                    color = palette.mutedText,
                    fontSize = 11.sp,
                    fontFamily = fontFamily,
                )
            }
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.accent.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "${styleConfig.batteryPercent}%",
                    color = palette.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        val tiles = styleConfig.idleQuickActions.take(5)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tiles.forEach { quick ->
                val (label, icon) = idleQuickVisual(quick)
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.onContainer.copy(alpha = 0.10f))
                            .clickable { onQuickAction(quick) }
                            .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(icon, contentDescription = label, tint = palette.accent, modifier = Modifier.size(16.dp))
                    Text(
                        text = label,
                        color = palette.onContainer,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun idleQuickVisual(action: IdleQuickAction): Pair<String, ImageVector> =
    when (action) {
        IdleQuickAction.TIMER -> "Timer" to Icons.Rounded.HourglassBottom
        IdleQuickAction.STOPWATCH -> "Watch" to Icons.Rounded.Timer
        IdleQuickAction.FLASHLIGHT -> "Torch" to Icons.Rounded.FlashlightOn
        IdleQuickAction.RINGER -> "Sound" to Icons.AutoMirrored.Rounded.VolumeUp
        IdleQuickAction.DND -> "DND" to Icons.Rounded.DoNotDisturbOn
        IdleQuickAction.LOCK_SCREEN -> "Lock" to Icons.Rounded.Lock
    }

@Composable
internal fun ActionChipButton(
    action: CapsuleActionItem,
    palette: CapsulePalette,
    fontFamily: androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily.Default,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (action.isPrimary) palette.accent.copy(alpha = 0.24f) else palette.onContainer.copy(alpha = 0.11f)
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
            color = palette.onContainer,
            fontSize = 11.sp,
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
