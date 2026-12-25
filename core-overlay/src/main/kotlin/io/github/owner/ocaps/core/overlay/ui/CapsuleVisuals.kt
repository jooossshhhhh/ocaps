@file:Suppress("MatchingDeclarationName")

package io.github.owner.ocaps.core.overlay.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.owner.ocaps.core.events.AnimationStyle
import io.github.owner.ocaps.core.events.BorderStyle
import io.github.owner.ocaps.core.events.CapsuleFontChoice
import io.github.owner.ocaps.core.events.CapsuleMaterial
import io.github.owner.ocaps.core.events.EqualizerRate
import io.github.owner.ocaps.core.events.GlowColorMode
import io.github.owner.ocaps.core.events.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.sin

internal data class CapsulePalette(
    val container: Color,
    val onContainer: Color,
    val mutedText: Color,
    val border: Color,
    val accent: Color,
    val glow: Color,
    val borderWidthDp: Float,
    val isGlass: Boolean,
)

@Suppress("LongParameterList", "CyclomaticComplexMethod")
internal fun resolveCapsulePalette(
    themeMode: ThemeMode,
    material: CapsuleMaterial,
    glassAlpha: Float,
    borderStyle: BorderStyle,
    borderWidthDp: Float,
    customBorderColorArgb: Long,
    glowColorMode: GlowColorMode,
    glowColorArgb: Long,
    systemDark: Boolean,
    accent: Color,
): CapsulePalette {
    val useLightSurface =
        material == CapsuleMaterial.ADAPTIVE_LIGHT &&
            (themeMode == ThemeMode.LIGHT || (themeMode == ThemeMode.SYSTEM && !systemDark))

    val baseContainer =
        when {
            material == CapsuleMaterial.AMOLED_BLACK -> Color(0xFF000000)
            material == CapsuleMaterial.FROSTED_GLASS ->
                if (useLightSurface) {
                    Color(0xFFF2F6FC).copy(alpha = glassAlpha.coerceIn(0.55f, 0.92f))
                } else {
                    Color(0xFF10141C).copy(alpha = glassAlpha.coerceIn(0.55f, 0.92f))
                }

            useLightSurface -> Color(0xFFF7F9FC)
            else -> Color(0xFF12161E)
        }

    val onContainer = if (useLightSurface) Color(0xFF12161C) else Color(0xFFF5F7FA)
    val muted = if (useLightSurface) Color(0xFF56606E) else Color(0xFFA9B2BE)
    val resolvedBorder =
        when (borderStyle) {
            BorderStyle.NONE -> Color.Transparent
            BorderStyle.SUBTLE ->
                if (material == CapsuleMaterial.FROSTED_GLASS) {
                    Color.White.copy(alpha = if (useLightSurface) 0.55f else 0.18f)
                } else if (useLightSurface) {
                    Color(0xFFD5DCE8)
                } else {
                    Color(0xFF28303D)
                }

            BorderStyle.ARTWORK_ACCENT -> accent.copy(alpha = 0.65f)
            BorderStyle.CUSTOM -> Color(customBorderColorArgb)
        }
    val resolvedGlow =
        when (glowColorMode) {
            GlowColorMode.ARTWORK -> accent
            GlowColorMode.AMBIENT -> Color(0xFF7C6BFF)
            GlowColorMode.CUSTOM -> Color(glowColorArgb)
        }

    return CapsulePalette(
        container = baseContainer,
        onContainer = onContainer,
        mutedText = muted,
        border = resolvedBorder,
        accent = accent,
        glow = resolvedGlow,
        borderWidthDp = if (borderStyle == BorderStyle.NONE) 0f else borderWidthDp.coerceIn(0.5f, 3f),
        isGlass = material == CapsuleMaterial.FROSTED_GLASS,
    )
}

internal fun resolveFontFamily(choice: CapsuleFontChoice): FontFamily =
    when (choice) {
        CapsuleFontChoice.SYSTEM -> FontFamily.Default
        CapsuleFontChoice.SANS_GEOMETRIC -> FontFamily.SansSerif
        CapsuleFontChoice.ROUNDED -> FontFamily.SansSerif
    }

internal fun resolveFontWeight(
    base: FontWeight,
    shift: Int,
): FontWeight {
    val weight = (base.weight + shift * 100).coerceIn(300, 900)
    return FontWeight(weight)
}

internal fun buildSpringSpec(
    style: AnimationStyle,
    speed: Float,
): SpringSpec<Float> {
    val clampedSpeed = speed.coerceIn(0.5f, 1.8f)
    val baseStiffness =
        when (style) {
            AnimationStyle.BOUNCY -> Spring.StiffnessMediumLow
            AnimationStyle.JELLY -> Spring.StiffnessLow
            AnimationStyle.SMOOTH -> Spring.StiffnessLow
            AnimationStyle.SNAPPY -> Spring.StiffnessMedium
            AnimationStyle.NONE -> Spring.StiffnessHigh
        }
    val damping =
        when (style) {
            AnimationStyle.BOUNCY -> 0.68f
            AnimationStyle.JELLY -> 0.54f
            AnimationStyle.SMOOTH -> Spring.DampingRatioNoBouncy
            AnimationStyle.SNAPPY -> 0.86f
            AnimationStyle.NONE -> Spring.DampingRatioNoBouncy
        }
    return spring(dampingRatio = damping, stiffness = baseStiffness * clampedSpeed)
}

@Composable
internal fun CapsuleLeadingArtwork(
    iconKey: CapsuleIconKey,
    iconBitmap: Bitmap?,
    accent: Color,
    sizeDp: Int,
    vinylSpin: Boolean = false,
    isPlaying: Boolean = false,
    reduceEffects: Boolean = false,
) {
    val rotation =
        if (vinylSpin && isPlaying && !reduceEffects) {
            val transition = rememberInfiniteTransition(label = "vinyl_spin")
            val angle by transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(7_000, easing = LinearEasing), RepeatMode.Restart),
                label = "vinyl_angle",
            )
            angle
        } else {
            0f
        }

    val shape = if (vinylSpin) CircleShape else RoundedCornerShape((sizeDp * 0.28f).dp)
    Box(
        modifier =
            Modifier
                .size(sizeDp.dp)
                .graphicsLayer { rotationZ = rotation }
                .clip(shape)
                .background(if (vinylSpin) Color(0xFF181B22) else accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        if (iconBitmap != null && !iconBitmap.isRecycled) {
            Image(
                bitmap = iconBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size((if (vinylSpin) sizeDp - 2 else sizeDp).dp).clip(shape),
            )
            if (vinylSpin && sizeDp >= 32) {
                Box(
                    modifier =
                        Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A0D12))
                            .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                )
            }
        } else {
            Icon(
                imageVector = vectorForIconKey(iconKey),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size((sizeDp * 0.62f).dp),
            )
        }
    }
}

@Composable
internal fun AnimatedWaveformBars(
    isPlaying: Boolean,
    liveEqualizer: Boolean,
    rate: EqualizerRate,
    color: Color,
    barCount: Int = 4,
    maxHeightDp: Float = 14f,
) {
    var frame by remember { mutableIntStateOf(0) }
    LaunchedEffect(isPlaying, liveEqualizer, rate) {
        if (!isPlaying || !liveEqualizer) return@LaunchedEffect
        while (isActive) {
            delay(rate.frameDelayMs)
            frame = (frame + 1) % 360
        }
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(barCount) { idx ->
            val phase = (frame * 0.24f) + idx * 1.35f
            val h =
                if (isPlaying && liveEqualizer) {
                    val wave = abs(sin(phase.toDouble())).toFloat()
                    (3.5f + wave * (maxHeightDp - 3.5f))
                } else if (isPlaying) {
                    val staticPattern = floatArrayOf(0.55f, 0.95f, 0.65f, 0.85f, 0.45f)
                    3.5f + staticPattern[idx % staticPattern.size] * (maxHeightDp - 3.5f)
                } else {
                    3.5f
                }
            Box(
                modifier =
                    Modifier
                        .width(2.5.dp)
                        .height(h.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(color),
            )
        }
    }
}

@Composable
internal fun WavesArtworkBackdrop(
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        drawRect(
            brush =
                Brush.radialGradient(
                    colors =
                        listOf(
                            accent.copy(alpha = 0.30f),
                            accent.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                    center =
                        androidx.compose.ui.geometry
                            .Offset(size.width * 0.22f, size.height * 0.25f),
                    radius = size.maxDimension * 0.85f,
                ),
        )
    }
}

@Suppress("CyclomaticComplexMethod")
internal fun vectorForIconKey(key: CapsuleIconKey): ImageVector =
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
        CapsuleIconKey.PHONE_ACCEPT -> Icons.Rounded.Call
        CapsuleIconKey.PHONE_END -> Icons.Rounded.CallEnd
        CapsuleIconKey.WIFI -> Icons.Rounded.Wifi
        CapsuleIconKey.BLUETOOTH -> Icons.Rounded.Bluetooth
        CapsuleIconKey.FLASHLIGHT -> Icons.Rounded.FlashlightOn
        CapsuleIconKey.DOWNLOAD -> Icons.Rounded.Download
        CapsuleIconKey.ALARM -> Icons.Rounded.Alarm
        CapsuleIconKey.NAVIGATION -> Icons.Rounded.Navigation
        CapsuleIconKey.VOLUME_OFF -> Icons.AutoMirrored.Rounded.VolumeOff
        CapsuleIconKey.VOLUME_UP -> Icons.AutoMirrored.Rounded.VolumeUp
        CapsuleIconKey.AIRPLANE -> Icons.Rounded.AirplanemodeActive
        CapsuleIconKey.DND -> Icons.Rounded.DoNotDisturbOn
        CapsuleIconKey.USB -> Icons.Rounded.Usb
        CapsuleIconKey.REPLY -> Icons.AutoMirrored.Rounded.Reply
        CapsuleIconKey.CHECK -> Icons.Rounded.Check
        CapsuleIconKey.RECORD -> Icons.Rounded.FiberManualRecord
    }
