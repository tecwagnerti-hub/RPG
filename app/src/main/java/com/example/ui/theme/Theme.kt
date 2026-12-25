package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LaminaNegraColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = IronDark,
    primaryContainer = StoneSurfaceHigh,
    onPrimaryContainer = AmberGlow,
    secondary = StealthEmerald,
    onSecondary = IronDark,
    secondaryContainer = BarkSurface,
    onSecondaryContainer = StealthEmerald,
    tertiary = EmberCrimson,
    onTertiary = ParchmentWhite,
    background = ObsidianVoid,
    onBackground = ParchmentWhite,
    surface = ForestSlate,
    onSurface = ParchmentWhite,
    surfaceVariant = BarkSurface,
    onSurfaceVariant = AshMuted,
    outline = MistOutline,
    error = BloodBright,
    onError = IronDark,
)

private val LaminaNegraShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
)

@Composable
fun LaminaNegraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LaminaNegraColorScheme,
        typography = Typography,
        shapes = LaminaNegraShapes,
        content = content,
    )
}
