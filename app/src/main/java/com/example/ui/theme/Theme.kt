package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SonaroDarkColorScheme = darkColorScheme(
    primary = SonicEmerald,
    onPrimary = OnEmerald,
    primaryContainer = SonicEmeraldDark,
    onPrimaryContainer = TextPrimary,
    secondary = SonicCyan,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElevatedCard,
    onSecondaryContainer = TextPrimary,
    tertiary = SonicGold,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCard,
    onSurfaceVariant = TextSecondary,
    outline = SubtleBorder,
    outlineVariant = GlassCard,
    error = SonicCoral,
    onError = ObsidianBlack
)

val SonaroShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SonaroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SonaroDarkColorScheme,
        typography = SonaroTypography,
        shapes = SonaroShapes,
        content = content
    )
}
