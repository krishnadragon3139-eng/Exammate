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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ExamMateLightColorScheme = lightColorScheme(
    primary = IndigoAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = ElectricCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF083344),
    tertiary = SoftViolet,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF3E8FF),
    onTertiaryContainer = Color(0xFF3B0764),
    background = LightBgTop,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurfaceGlass,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = RoseError,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
)

private val ExamMateDarkColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF06212C),
    primaryContainer = Color(0xFF0D3A4D),
    onPrimaryContainer = Color(0xFFB3F3FD),
    secondary = Color(0xFFA78BFA),
    onSecondary = Color(0xFF210E4B),
    secondaryContainer = Color(0xFF311D68),
    onSecondaryContainer = Color(0xFFE6DCFF),
    tertiary = AuroraBlue,
    onTertiary = Color(0xFF061E46),
    tertiaryContainer = Color(0xFF163566),
    onTertiaryContainer = Color(0xFFD6E4FF),
    background = MidnightBg,
    onBackground = TextPrimaryDark,
    surface = NavySurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = NavySurfaceContainer,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = MidnightBg,
    surfaceContainerLow = NavySurfaceLow,
    surfaceContainer = NavySurfaceContainer,
    surfaceContainerHigh = NavySurfaceHigh,
    surfaceContainerHighest = NavySurfaceHighest,
    outline = NavyOutline,
    outlineVariant = NavyOutlineVariant,
    error = Color(0xFFFB7185),
    onError = Color(0xFF3B0615),
    errorContainer = Color(0xFF5A1125),
    onErrorContainer = Color(0xFFFFD9E2),
)

val ExamMateShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

fun examMateBackgroundBrush(isDark: Boolean): Brush =
    if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFF080E1A), Color(0xFF0F172A), Color(0xFF111C38)))
    } else {
        Brush.linearGradient(listOf(LightBgTop, LightBgMid, LightBgBottom))
    }

val ExamMateBrandGradient: Brush =
    Brush.horizontalGradient(listOf(ElectricCyan, IndigoAccent, ElectricViolet))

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
