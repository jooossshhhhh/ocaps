package io.github.owner.ocaps.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.owner.ocaps.core.events.ThemeMode

private val LightColorScheme =
    lightColorScheme(
        primary = Color(0xFF009E76),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFCFF7EA),
        onPrimaryContainer = Color(0xFF002117),
        secondary = Color(0xFF3E6373),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFC2E8FA),
        onSecondaryContainer = Color(0xFF001F2A),
        background = Color(0xFFF3F6FA),
        onBackground = Color(0xFF14181F),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF14181F),
        surfaceVariant = Color(0xFFE6ECF4),
        onSurfaceVariant = Color(0xFF4F5968),
        outline = Color(0xFFD0D8E4),
    )

private val DarkColorScheme =
    darkColorScheme(
        primary = Color(0xFF2AE3B1),
        onPrimary = Color(0xFF003828),
        primaryContainer = Color(0xFF00513B),
        onPrimaryContainer = Color(0xFFCFF7EA),
        secondary = Color(0xFFA6CCE0),
        onSecondary = Color(0xFF0A3444),
        secondaryContainer = Color(0xFF264B5B),
        onSecondaryContainer = Color(0xFFC2E8FA),
        background = Color(0xFF0B0E14),
        onBackground = Color(0xFFF0F4FA),
        surface = Color(0xFF151A22),
        onSurface = Color(0xFFF0F4FA),
        surfaceVariant = Color(0xFF212834),
        onSurfaceVariant = Color(0xFFA6B1C2),
        outline = Color(0xFF2F3847),
    )

private val AmoledColorScheme =
    DarkColorScheme.copy(
        background = Color(0xFF000000),
        surface = Color(0xFF0D1015),
        surfaceVariant = Color(0xFF171C24),
    )

private val OcapsShapes =
    Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

/**
 * ColorOS-inspired Material 3 theme supporting System, Light, Dark, and AMOLED Capsule modes.
 */
@Composable
fun OcapsTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val colors =
        when (themeMode) {
            ThemeMode.SYSTEM -> if (systemDark) DarkColorScheme else LightColorScheme
            ThemeMode.LIGHT -> LightColorScheme
            ThemeMode.DARK -> DarkColorScheme
            ThemeMode.AMOLED_CAPSULE -> AmoledColorScheme
        }

    MaterialTheme(
        colorScheme = colors,
        shapes = OcapsShapes,
        content = content,
    )
}
