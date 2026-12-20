package com.aoturbo.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class AOTurboColors(
    val border: Color,
    val surfaceSubtle: Color,
    val optimized: Color,
    val partial: Color,
    val needsBoost: Color,
    val shield: Color,
    val danger: Color
)

val LocalAOTurboColors = staticCompositionLocalOf {
    AOTurboColors(
        border = LightBorder,
        surfaceSubtle = LightSurfaceSubtle,
        optimized = SemanticOptimizedLight,
        partial = SemanticPartialLight,
        needsBoost = SemanticNeedsBoostLight,
        shield = SemanticShieldLight,
        danger = SemanticDangerLight
    )
}

private val LightColorScheme = lightColorScheme(
    primary = LightAccent,
    onPrimary = LightOnAccent,
    primaryContainer = LightAccentSoft,
    onPrimaryContainer = LightAccent,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceSubtle,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = SemanticDangerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccent,
    onPrimary = DarkOnAccent,
    primaryContainer = DarkAccentSoft,
    onPrimaryContainer = DarkAccent,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceSubtle,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = SemanticDangerDark
)

@Composable
fun AOTurboTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) {
        AOTurboColors(
            border = DarkBorder,
            surfaceSubtle = DarkSurfaceSubtle,
            optimized = SemanticOptimizedDark,
            partial = SemanticPartialDark,
            needsBoost = SemanticNeedsBoostDark,
            shield = SemanticShieldDark,
            danger = SemanticDangerDark
        )
    } else {
        AOTurboColors(
            border = LightBorder,
            surfaceSubtle = LightSurfaceSubtle,
            optimized = SemanticOptimizedLight,
            partial = SemanticPartialLight,
            needsBoost = SemanticNeedsBoostLight,
            shield = SemanticShieldLight,
            danger = SemanticDangerLight
        )
    }

    CompositionLocalProvider(LocalAOTurboColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AOTurboTypography,
            content = content
        )
    }
}
