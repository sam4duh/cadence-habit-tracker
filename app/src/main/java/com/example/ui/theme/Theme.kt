package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = InkPrimary,
    onPrimary = PaperSurface,
    primaryContainer = PaperSurfaceVariant,
    onPrimaryContainer = InkPrimary,
    secondary = AccentSage,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5F2EC),
    onSecondaryContainer = Color(0xFF1B4332),
    tertiary = InkSecondary,
    onTertiary = Color.White,
    background = PaperBackground,
    onBackground = InkPrimary,
    surface = PaperSurface,
    onSurface = InkPrimary,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = PaperOutline,
    outlineVariant = PaperOutline,
    error = AccentCrimson,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = ChalkPrimary,
    onPrimary = ObsidianBackground,
    primaryContainer = ObsidianSurfaceVariant,
    onPrimaryContainer = ChalkPrimary,
    secondary = AccentSage,
    onSecondary = ObsidianBackground,
    secondaryContainer = Color(0xFF1F382C),
    onSecondaryContainer = Color(0xFFA7DFC4),
    tertiary = ChalkSecondary,
    onTertiary = ObsidianBackground,
    background = ObsidianBackground,
    onBackground = ChalkPrimary,
    surface = ObsidianSurface,
    onSurface = ChalkPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ChalkSecondary,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutline,
    error = Color(0xFFE07A75),
    onError = ObsidianBackground,
)

val CadenceShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun CadenceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CadenceTypography,
        shapes = CadenceShapes,
        content = content
    )
}
