package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BooyahColorScheme = darkColorScheme(
    primary = BooyahFlame,
    onPrimary = TextPrimary,
    primaryContainer = BooyahFlameDark,
    onPrimaryContainer = TextPrimary,
    secondary = NeonMagenta,
    onSecondary = TextPrimary,
    secondaryContainer = ChampionGoldSoft,
    onSecondaryContainer = ChampionGold,
    tertiary = TacticalCyan,
    onTertiary = ObsidianBg,
    tertiaryContainer = TacticalCyanSoft,
    onTertiaryContainer = TacticalCyan,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = CarbonSurfaceHigh,
    surfaceContainerHigh = CarbonSurfaceHighest,
    surfaceContainerHighest = CarbonSurfaceHighest,
    outline = CarbonBorder,
    outlineVariant = CarbonSurfaceHighest,
    error = CrimsonAlert,
    onError = TextPrimary,
    errorContainer = CrimsonAlertSoft,
    onErrorContainer = CrimsonAlert,
)

val BooyahShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BooyahArenaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BooyahColorScheme,
        typography = AppTypography,
        shapes = BooyahShapes,
        content = content,
    )
}
