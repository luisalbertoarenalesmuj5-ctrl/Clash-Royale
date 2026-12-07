package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RoyaleColorScheme = darkColorScheme(
    primary = ImperialGold,
    onPrimary = Color(0xFF1E1300),
    primaryContainer = DeepBronze,
    onPrimaryContainer = Color(0xFFFEF3C7),
    secondary = RoyalCobalt,
    onSecondary = TextPrimary,
    secondaryContainer = Color(0xFF1E3A8A),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = ElixirMagenta,
    onTertiary = TextPrimary,
    tertiaryContainer = ElixirDeep,
    onTertiaryContainer = Color(0xFFFDF4FF),
    background = RoyalNavy,
    onBackground = TextPrimary,
    surface = RoyalNavySurface,
    onSurface = TextPrimary,
    surfaceVariant = RoyalNavyCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerHigh = RoyalNavyElevated,
    outline = OutlineSubtle,
    error = CrimsonRival,
    onError = TextPrimary
)

private val RoyaleShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ClashRoyaleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RoyaleColorScheme,
        typography = ClashTypography,
        shapes = RoyaleShapes,
        content = content
    )
}
