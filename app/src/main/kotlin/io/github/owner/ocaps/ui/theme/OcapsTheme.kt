@file:Suppress("MatchingDeclarationName")

package io.github.owner.ocaps.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.owner.ocaps.core.events.ThemeMode

/**
 * Distinct category icon tile hues used across grouped settings rows.
 */
object CategoryTileColors {
    val Emerald = Color(0xFF10B981)
    val Blue = Color(0xFF3B82F6)
    val Indigo = Color(0xFF6366F1)
    val Purple = Color(0xFFA855F7)
    val Pink = Color(0xFFEC4899)
    val Orange = Color(0xFFF97316)
    val Amber = Color(0xFFF59E0B)
    val Red = Color(0xFFEF4444)
    val Teal = Color(0xFF14B8A6)
    val Slate = Color(0xFF64748B)
}

private val LightColorScheme =
    lightColorScheme(
        primary = Color(0xFF008F6B),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFCFF7EA),
        onPrimaryContainer = Color(0xFF002117),
        secondary = Color(0xFF4F5D75),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFDCE4F2),
        onSecondaryContainer = Color(0xFF152033),
        background = Color(0xFFF2F5FA),
        onBackground = Color(0xFF12161E),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF12161E),
        surfaceVariant = Color(0xFFE6ECF5),
        onSurfaceVariant = Color(0xFF525D6E),
        outline = Color(0xFFD0D8E6),
        outlineVariant = Color(0xFFE1E7F2),
    )

private val DarkColorScheme =
    darkColorScheme(
        primary = Color(0xFF34E8B6),
        onPrimary = Color(0xFF003828),
        primaryContainer = Color(0xFF00513B),
        onPrimaryContainer = Color(0xFFCFF7EA),
        secondary = Color(0xFFB4A7F5),
        onSecondary = Color(0xFF21184A),
        secondaryContainer = Color(0xFF2C2552),
        onSecondaryContainer = Color(0xFFE5DEFF),
        background = Color(0xFF11131A),
        onBackground = Color(0xFFF3F5FA),
        surface = Color(0xFF1B1E28),
        onSurface = Color(0xFFF3F5FA),
        surfaceVariant = Color(0xFF262B38),
        onSurfaceVariant = Color(0xFFADB6C7),
        outline = Color(0xFF3B4354),
        outlineVariant = Color(0xFF2A303E),
    )

private val AmoledColorScheme =
    DarkColorScheme.copy(
        background = Color(0xFF000000),
        surface = Color(0xFF101218),
        surfaceVariant = Color(0xFF1B1F29),
        outlineVariant = Color(0xFF232834),
    )

private val OcapsShapes =
    Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(22.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

/**
 * Material 3 theme supporting Android 12+ Material You Dynamic Color, Aurora Dark,
 * AMOLED Black, and Clean Light palettes.
 */
@Composable
fun OcapsTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val colors =
        when (themeMode) {
            ThemeMode.DYNAMIC_YOU ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                } else {
                    if (systemDark) DarkColorScheme else LightColorScheme
                }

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
