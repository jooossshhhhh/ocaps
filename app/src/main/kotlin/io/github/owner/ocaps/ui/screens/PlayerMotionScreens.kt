package io.github.owner.ocaps.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BlurOff
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import io.github.owner.ocaps.core.events.AnimationStyle
import io.github.owner.ocaps.core.events.CapsuleFontChoice
import io.github.owner.ocaps.core.events.EqualizerRate
import io.github.owner.ocaps.core.events.GlowColorMode
import io.github.owner.ocaps.core.events.PlayerStyle
import io.github.owner.ocaps.core.overlay.preferences.AppearanceSettings
import io.github.owner.ocaps.core.overlay.preferences.MotionSettings
import io.github.owner.ocaps.core.overlay.preferences.OverlaySettings
import io.github.owner.ocaps.core.overlay.preferences.PlacementSettings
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

@Composable
fun PlayerAppearanceScreen(
    settings: OverlaySettings,
    onUpdateAppearance: ((AppearanceSettings) -> AppearanceSettings) -> Unit,
    onBack: () -> Unit,
) {
    val appearance = settings.appearance
    var styleDialog by remember { mutableStateOf(false) }

    OcapsPage(
        title = "Player Appearance",
        onBack = onBack,
        preview = { OcapsLiveCapsulePreview(settings = settings, expanded = true) },
    ) {
        OcapsSectionHeader("Music Card Layout")
        OcapsSettingsGroup {
            OcapsNavRow(
                Icons.Rounded.MusicNote,
                CategoryTileColors.Pink,
                "Player Style",
                if (appearance.playerStyle ==
                    PlayerStyle.WAVES
                ) {
                    "Waves (Artwork-tinted backdrop)"
                } else {
                    "Classic (Clean minimal)"
                },
                onClick = { styleDialog = true },
            )
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.Album,
                CategoryTileColors.Purple,
                "Spinning Vinyl Artwork",
                "Rotate circular album cover while music plays",
                appearance.vinylArtworkEnabled,
            ) { v -> onUpdateAppearance { it.copy(vinylArtworkEnabled = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.BatteryFull,
                CategoryTileColors.Emerald,
                "Show Battery in Player",
                "Display battery percentage alongside media info",
                appearance.showPlayerBattery,
            ) { v -> onUpdateAppearance { it.copy(showPlayerBattery = v) } }
        }
    }

    if (styleDialog) {
        OcapsChoiceDialog(
            title = "Player Style",
            options = PlayerStyle.entries,
            selected = appearance.playerStyle,
            labelOf = { if (it == PlayerStyle.WAVES) "Waves (Artwork Glow)" else "Classic" },
            onSelect = { style -> onUpdateAppearance { it.copy(playerStyle = style) } },
            onDismiss = { styleDialog = false },
        )
    }
}

@Composable
fun TypographyScreen(
    settings: OverlaySettings,
    onUpdateAppearance: ((AppearanceSettings) -> AppearanceSettings) -> Unit,
    onBack: () -> Unit,
) {
    val appearance = settings.appearance
    var fontDialog by remember { mutableStateOf(false) }

    OcapsPage(
        title = "Typography",
        onBack = onBack,
        preview = { OcapsLiveCapsulePreview(settings = settings, expanded = true) },
    ) {
        OcapsSettingsGroup {
            OcapsNavRow(
                Icons.Rounded.FontDownload,
                CategoryTileColors.Blue,
                "Capsule Font",
                appearance.fontChoice.name.replace('_', ' '),
                onClick = { fontDialog = true },
            )
            OcapsDivider()
            OcapsStepSliderRow(
                Icons.Rounded.FormatBold,
                CategoryTileColors.Indigo,
                "Font Weight Shift",
                appearance.fontWeightShift.toFloat(),
                -1f..2f,
                1f,
                weightLabel(appearance.fontWeightShift),
            ) { v -> onUpdateAppearance { it.copy(fontWeightShift = v.roundToInt()) } }
        }
    }

    if (fontDialog) {
        OcapsChoiceDialog(
            title = "Capsule Font",
            options = CapsuleFontChoice.entries,
            selected = appearance.fontChoice,
            labelOf = { it.name.replace('_', ' ') },
            onSelect = { choice -> onUpdateAppearance { it.copy(fontChoice = choice) } },
            onDismiss = { fontDialog = false },
        )
    }
}

private fun weightLabel(shift: Int): String =
    when (shift) {
        -1 -> "Lighter"
        1 -> "Bolder"
        2 -> "Boldest"
        else -> "Regular"
    }

@Composable
fun AnimationsScreen(
    settings: OverlaySettings,
    onUpdateMotion: ((MotionSettings) -> MotionSettings) -> Unit,
    onUpdatePlacement: ((PlacementSettings) -> PlacementSettings) -> Unit,
    onBack: () -> Unit,
) {
    val motion = settings.motion
    var styleDialog by remember { mutableStateOf(false) }
    var previewExpanded by remember { mutableStateOf(true) }

    OcapsPage(
        title = "Island Expansion",
        onBack = onBack,
        preview = {
            OcapsLiveCapsulePreview(
                settings = settings,
                expanded = previewExpanded,
                onToggleExpanded = { previewExpanded = !previewExpanded },
            )
        },
    ) {
        OcapsSectionHeader("OPPO A76 Expanded Placement")
        OcapsSettingsGroup {
            OcapsToggleRow(
                Icons.Rounded.Height,
                CategoryTileColors.Blue,
                "Cards Below Status Bar",
                "Drop wide expanded cards just below the top-left punch-hole strip for symmetrical layout",
                settings.placement.expandBelowStatusBar,
            ) { v -> onUpdatePlacement { it.copy(expandBelowStatusBar = v) } }
        }

        OcapsSectionHeader("Spring Physics")
        OcapsSettingsGroup {
            OcapsNavRow(
                Icons.Rounded.Animation,
                CategoryTileColors.Purple,
                "Expansion Style",
                motion.animationStyle.name,
                onClick = { styleDialog = true },
            )
            OcapsDivider()
            OcapsStepSliderRow(
                Icons.Rounded.Speed,
                CategoryTileColors.Indigo,
                "Animation Speed",
                motion.animationSpeed * 100f,
                50f..180f,
                10f,
                "${(motion.animationSpeed * 100).roundToInt()}%",
            ) { v -> onUpdateMotion { it.copy(animationSpeed = v / 100f) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.BlurOff,
                CategoryTileColors.Slate,
                "Reduce Effects",
                "Disable continuous animations for maximum Snapdragon 680 efficiency",
                motion.reduceEffects,
            ) { v -> onUpdateMotion { it.copy(reduceEffects = v) } }
        }
    }

    if (styleDialog) {
        OcapsChoiceDialog(
            title = "Expansion Style",
            options = AnimationStyle.entries,
            selected = motion.animationStyle,
            labelOf = { it.name },
            onSelect = { style -> onUpdateMotion { it.copy(animationStyle = style) } },
            onDismiss = { styleDialog = false },
        )
    }
}

@Suppress("LongMethod")
@Composable
fun EffectsScreen(
    settings: OverlaySettings,
    onUpdateMotion: ((MotionSettings) -> MotionSettings) -> Unit,
    onUpdateAppearance: ((AppearanceSettings) -> AppearanceSettings) -> Unit,
    onBack: () -> Unit,
) {
    val motion = settings.motion
    val appearance = settings.appearance
    var rateDialog by remember { mutableStateOf(false) }
    var glowModeDialog by remember { mutableStateOf(false) }

    OcapsPage(
        title = "Effects & 90Hz Tuning",
        onBack = onBack,
        preview = { OcapsLiveCapsulePreview(settings = settings, expanded = false) },
    ) {
        OcapsSectionHeader("Motion Effects")
        OcapsSettingsGroup {
            OcapsToggleRow(
                Icons.Rounded.GraphicEq,
                CategoryTileColors.Pink,
                "Live Equalizer",
                "Animated waveform bars beside active music & calls",
                motion.liveEqualizer,
            ) { v -> onUpdateMotion { it.copy(liveEqualizer = v) } }
            OcapsDivider()
            OcapsNavRow(
                Icons.Rounded.Speed,
                CategoryTileColors.Indigo,
                "Equalizer Frame Rate",
                motion.equalizerRate.label,
                onClick = { rateDialog = true },
            )
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.NotificationsActive,
                CategoryTileColors.Orange,
                "Ring & Timer Shake",
                "Subtle horizontal nudge on ringer mode switch or finished timer",
                motion.shakeEffects,
            ) { v -> onUpdateMotion { it.copy(shakeEffects = v) } }
            OcapsDivider()
            OcapsToggleRow(
                Icons.Rounded.BatterySaver,
                CategoryTileColors.Emerald,
                "Pause Effects in Battery Saver",
                "Automatically disable glow & live equalizer when Android Battery Saver is on",
                motion.batterySaverEffects,
            ) { v -> onUpdateMotion { it.copy(batterySaverEffects = v) } }
        }

        OcapsSectionHeader("Artwork & Ambient Glow")
        OcapsSettingsGroup {
            OcapsToggleRow(
                Icons.Rounded.Flare,
                CategoryTileColors.Purple,
                "Capsule Halo Glow",
                "Soft accent rim around the active capsule",
                appearance.glowEnabled,
            ) { v -> onUpdateAppearance { it.copy(glowEnabled = v) } }
            if (appearance.glowEnabled) {
                OcapsDivider()
                OcapsNavRow(
                    Icons.Rounded.Palette,
                    CategoryTileColors.Blue,
                    "Glow Color Source",
                    appearance.glowColorMode.name,
                    onClick = { glowModeDialog = true },
                )
                if (appearance.glowColorMode == GlowColorMode.CUSTOM) {
                    OcapsColorSwatchRow(
                        colors = GLOW_SWATCHES,
                        selectedArgb = appearance.glowColorArgb,
                        onSelect = { c -> onUpdateAppearance { it.copy(glowColorArgb = c) } },
                    )
                }
                OcapsDivider()
                OcapsStepSliderRow(
                    Icons.Rounded.Opacity,
                    CategoryTileColors.Purple,
                    "Glow Intensity",
                    appearance.glowStrength * 100f,
                    10f..100f,
                    5f,
                    "${(appearance.glowStrength * 100).roundToInt()}%",
                ) { v -> onUpdateAppearance { it.copy(glowStrength = v / 100f) } }
            }
        }
    }

    if (rateDialog) {
        OcapsChoiceDialog(
            title = "Equalizer Frame Rate",
            options = EqualizerRate.entries,
            selected = motion.equalizerRate,
            labelOf = { it.label },
            onSelect = { r -> onUpdateMotion { it.copy(equalizerRate = r) } },
            onDismiss = { rateDialog = false },
        )
    }
    if (glowModeDialog) {
        OcapsChoiceDialog(
            title = "Glow Color Source",
            options = GlowColorMode.entries,
            selected = appearance.glowColorMode,
            labelOf = { it.name },
            onSelect = { m -> onUpdateAppearance { it.copy(glowColorMode = m) } },
            onDismiss = { glowModeDialog = false },
        )
    }
}

private val GLOW_SWATCHES =
    listOf(0xFF00C896L, 0xFFA855F7L, 0xFF3B82F6L, 0xFFEC4899L, 0xFFF59E0BL, 0xFF22D3EEL, 0xFFFFFFFFL)
