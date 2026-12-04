package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NeoDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = MidnightAbyss,
    primaryContainer = DeepJadeSlate,
    onPrimaryContainer = ElectricCyan,
    secondary = NeonMagenta,
    onSecondary = FrostWhite,
    secondaryContainer = ElevatedSlate,
    onSecondaryContainer = NeonMagenta,
    tertiary = ImperialGold,
    onTertiary = MidnightAbyss,
    background = MidnightAbyss,
    onBackground = FrostWhite,
    surface = ObsidianGlass,
    onSurface = FrostWhite,
    surfaceVariant = DeepJadeSlate,
    onSurfaceVariant = MistSilver,
    outline = GlassBorder,
    outlineVariant = ElevatedSlate,
    error = NeonMagenta,
    onError = FrostWhite
)

private val NeoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TikTokNeoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NeoDarkColorScheme,
        typography = TikTokNeoTypography,
        shapes = NeoShapes,
        content = content
    )
}
