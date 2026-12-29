package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private fun buildLightColorScheme(palette: AppAccentPalette): ColorScheme = lightColorScheme(
    primary = palette.lightPrimary,
    onPrimary = Color.White,
    primaryContainer = palette.lightContainer,
    onPrimaryContainer = palette.lightOnContainer,
    secondary = TealSecondary,
    onSecondary = Color.White,
    secondaryContainer = TealContainer,
    onSecondaryContainer = OnTealContainer,
    tertiary = AmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = OnCrimsonContainer,
    background = IvoryCanvas,
    onBackground = MidnightInk,
    surface = CrispSurface,
    onSurface = MidnightInk,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = MutedInk,
    surfaceContainerLowest = CrispSurface,
    surfaceContainerLow = Color(0xFFFAF8F4),
    surfaceContainer = SoftSurfaceVariant,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = Color(0xFFDDD6C8),
    outline = HairlineOutline,
    outlineVariant = SubtleOutline
)

private fun buildDarkColorScheme(palette: AppAccentPalette): ColorScheme = darkColorScheme(
    primary = palette.darkPrimary,
    onPrimary = Color(0xFF0A1429),
    primaryContainer = palette.darkContainer,
    onPrimaryContainer = palette.darkOnContainer,
    secondary = DarkTealSecondary,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = DarkTealContainer,
    onSecondaryContainer = DarkOnTealContainer,
    tertiary = DarkAmberTertiary,
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = DarkAmberContainer,
    onTertiaryContainer = DarkOnAmberContainer,
    error = DarkCrimsonError,
    onError = Color(0xFF450A0A),
    errorContainer = DarkCrimsonContainer,
    onErrorContainer = DarkOnCrimsonContainer,
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedInk,
    surfaceContainerLowest = DarkCanvas,
    surfaceContainerLow = Color(0xFF0E1728),
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2D4063),
    outline = DarkOutline,
    outlineVariant = DarkSubtleOutline
)

data class ReminderStageColors(
    val accent3d: Color,
    val container3d: Color,
    val accent2d: Color,
    val container2d: Color,
    val accent1d: Color,
    val container1d: Color,
    val accent1h: Color,
    val container1h: Color
)

private val LightStageColors = ReminderStageColors(
    accent3d = Stage3dAccent,
    container3d = Stage3dSoftLight,
    accent2d = Stage2dAccent,
    container2d = Stage2dSoftLight,
    accent1d = Stage1dAccent,
    container1d = Stage1dSoftLight,
    accent1h = Stage1hAccent,
    container1h = Stage1hSoftLight
)

private val DarkStageColors = ReminderStageColors(
    accent3d = Color(0xFF818CF8),
    container3d = Stage3dSoftDark,
    accent2d = Color(0xFF2DD4BF),
    container2d = Stage2dSoftDark,
    accent1d = Color(0xFFFBBF24),
    container1d = Stage1dSoftDark,
    accent1h = Color(0xFFF87171),
    container1h = Stage1hSoftDark
)

val LocalReminderStageColors = staticCompositionLocalOf { LightStageColors }
val LocalAccentPalette = staticCompositionLocalOf { AppAccentPalette.COBALT }
val LocalIsDarkTheme = staticCompositionLocalOf { false }

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object ExamThemeTokens {
    val stageColors: ReminderStageColors
        @Composable
        @ReadOnlyComposable
        get() = LocalReminderStageColors.current

    val accentPalette: AppAccentPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalAccentPalette.current

    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalIsDarkTheme.current
}

@Composable
fun ExamReminderTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPalette: AppAccentPalette = AppAccentPalette.COBALT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val targetScheme = if (darkTheme) {
        buildDarkColorScheme(accentPalette)
    } else {
        buildLightColorScheme(accentPalette)
    }

    val spec = tween<Color>(durationMillis = 320)
    val animatedScheme = targetScheme.copy(
        primary = animateColorAsState(targetScheme.primary, spec, label = "primary").value,
        onPrimary = animateColorAsState(targetScheme.onPrimary, spec, label = "onPrimary").value,
        primaryContainer = animateColorAsState(targetScheme.primaryContainer, spec, label = "primaryContainer").value,
        onPrimaryContainer = animateColorAsState(targetScheme.onPrimaryContainer, spec, label = "onPrimaryContainer").value,
        background = animateColorAsState(targetScheme.background, spec, label = "background").value,
        onBackground = animateColorAsState(targetScheme.onBackground, spec, label = "onBackground").value,
        surface = animateColorAsState(targetScheme.surface, spec, label = "surface").value,
        onSurface = animateColorAsState(targetScheme.onSurface, spec, label = "onSurface").value,
        surfaceVariant = animateColorAsState(targetScheme.surfaceVariant, spec, label = "surfaceVariant").value,
        onSurfaceVariant = animateColorAsState(targetScheme.onSurfaceVariant, spec, label = "onSurfaceVariant").value,
        outline = animateColorAsState(targetScheme.outline, spec, label = "outline").value,
        outlineVariant = animateColorAsState(targetScheme.outlineVariant, spec, label = "outlineVariant").value
    )

    val stageColors = if (darkTheme) DarkStageColors else LightStageColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalReminderStageColors provides stageColors,
        LocalAccentPalette provides accentPalette,
        LocalIsDarkTheme provides darkTheme
    ) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    ExamReminderTheme(
        themeMode = if (darkTheme) ThemeMode.DARK else ThemeMode.LIGHT,
        content = content
    )
}
