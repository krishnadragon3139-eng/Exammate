package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ExamMateLightColorScheme = lightColorScheme(
    primary = AccentSlateLight,
    onPrimary = Color.White,
    primaryContainer = AccentSlateLightContainer,
    onPrimaryContainer = AccentSlateLightOnContainer,
    secondary = LightInkMuted,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceContainer,
    onSecondaryContainer = LightInk,
    tertiary = SemanticSuccessLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDF3F0),
    onTertiaryContainer = Color(0xFF203D31),
    background = LightBg,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = LightInkMuted,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSidebar,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightHairline,
    error = SemanticErrorLight,
    onError = Color.White,
    errorContainer = SemanticErrorLightContainer,
    onErrorContainer = SemanticErrorLightOnContainer,
)

private val ExamMateDarkColorScheme = darkColorScheme(
    primary = AccentSlateDark,
    onPrimary = Color(0xFF0E1B23),
    primaryContainer = AccentSlateDarkContainer,
    onPrimaryContainer = AccentSlateDarkOnContainer,
    secondary = DarkInkMuted,
    onSecondary = DarkBg,
    secondaryContainer = DarkSurfaceHigh,
    onSecondaryContainer = DarkInk,
    tertiary = SemanticSuccessDark,
    onTertiary = Color(0xFF0E1F17),
    tertiaryContainer = Color(0xFF1A2E25),
    onTertiaryContainer = Color(0xFFCDE3D8),
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkInkMuted,
    surfaceContainerLowest = DarkBg,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSidebar,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = DarkHairline,
    error = SemanticErrorDark,
    onError = Color(0xFF2A1010),
    errorContainer = SemanticErrorDarkContainer,
    onErrorContainer = SemanticErrorDarkOnContainer,
)

val ExamMateShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun ExamMateTheme(
    themeMode: String = "LIGHT",
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (themeMode.uppercase()) {
        "DARK" -> true
        "SYSTEM" -> systemDark
        else -> false
    }

    val colorScheme = if (useDarkTheme) ExamMateDarkColorScheme else ExamMateLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ExamMateTypography,
        shapes = ExamMateShapes,
        content = content
    )
}
