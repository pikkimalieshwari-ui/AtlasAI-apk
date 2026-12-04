package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AtlasDarkColorScheme = darkColorScheme(
    primary = AtlasCyan,
    onPrimary = AtlasVoidNavy,
    primaryContainer = AtlasPanelBlue,
    onPrimaryContainer = AtlasCyan,
    secondary = AtlasCobalt,
    onSecondary = AtlasTextPrimary,
    secondaryContainer = AtlasSurfaceHighlight,
    onSecondaryContainer = AtlasTextPrimary,
    tertiary = AtlasEmerald,
    onTertiary = AtlasVoidNavy,
    background = AtlasVoidNavy,
    onBackground = AtlasTextPrimary,
    surface = AtlasDeepSlate,
    onSurface = AtlasTextPrimary,
    surfaceVariant = AtlasPanelBlue,
    onSurfaceVariant = AtlasTextSecondary,
    outline = AtlasBorderSubtle,
    outlineVariant = AtlasBorderCyan,
    error = AtlasCrimson,
    onError = AtlasTextPrimary,
    errorContainer = AtlasCrimsonDark,
    onErrorContainer = AtlasTextPrimary,
)

private val AtlasShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun AtlasTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AtlasDarkColorScheme,
        typography = AtlasTypography,
        shapes = AtlasShapes,
        content = content,
    )
}
