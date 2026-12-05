package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MetalDetectorDarkScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = DeepBlack,
    primaryContainer = GlassCardElevated,
    onPrimaryContainer = ElectricCyan,
    secondary = NeonBlue,
    onSecondary = TextPrimary,
    secondaryContainer = SpaceSlate,
    onSecondaryContainer = TextPrimary,
    tertiary = GoldAccent,
    onTertiary = DeepBlack,
    background = DeepBlack,
    onBackground = TextPrimary,
    surface = SpaceSlate,
    onSurface = TextPrimary,
    surfaceVariant = GlassCardBase,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    error = AlertCrimson,
    onError = TextPrimary
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun MetalDetectorProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MetalDetectorDarkScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
