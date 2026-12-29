package com.aoturbo.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.aoturbo.app.domain.model.ThemeChoice

private val LocalColors = staticCompositionLocalOf { LightAOTurboColors }
private val LocalTypography = staticCompositionLocalOf { aoturboTypography(Density(1f), isNarrow = false, LayoutDirection.Ltr) }
private val LocalSystemPictureColors = staticCompositionLocalOf { LightSystemPictureColors }

/** The way to colors, text styles and the window shape from any composable. */
object AOTurboTheme {
    val colors: AOTurboColors @Composable @ReadOnlyComposable get() = LocalColors.current
    val type: AOTurboTypography @Composable @ReadOnlyComposable get() = LocalTypography.current
    val window: WindowLayout @Composable @ReadOnlyComposable get() = LocalWindowLayout.current
    val systemPicture: SystemPictureColors @Composable @ReadOnlyComposable get() = LocalSystemPictureColors.current
}

@Composable
fun ThemeChoice.isDark(): Boolean = when (this) {
    ThemeChoice.SAME_AS_PHONE -> isSystemInDarkTheme()
    ThemeChoice.LIGHT -> false
    ThemeChoice.DARK -> true
}

/**
 * AOTurbo's look. The colors are the same on every phone, so wallpaper colors are not used: teal and
 * orange carry a meaning here. Measures its own window, so it also fits split screen and folding phones.
 */
@Composable
fun AOTurboTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkAOTurboColors else LightAOTurboColors
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val window = WindowLayout(maxWidth, maxHeight, LocalDensity.current.fontScale)
        val typography = rememberAOTurboTypography(window.isNarrow)
        CompositionLocalProvider(
            LocalColors provides colors,
            LocalTypography provides typography,
            LocalWindowLayout provides window,
            LocalSystemPictureColors provides if (darkTheme) DarkSystemPictureColors else LightSystemPictureColors,
            LocalMotionEnabled provides rememberMotionEnabled()
        ) {
            MaterialTheme(
                colorScheme = colors.toMaterial(darkTheme),
                typography = typography.toMaterial(),
                content = content
            )
        }
    }
}

/** Gives Material's own parts (switches, sheets, the cursor) the same colors. */
private fun AOTurboColors.toMaterial(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = brand,
        onPrimary = onBrand,
        primaryContainer = tint,
        onPrimaryContainer = onTint,
        secondary = brand,
        onSecondary = onBrand,
        secondaryContainer = tint,
        onSecondaryContainer = onTint,
        tertiary = action,
        onTertiary = onAction,
        tertiaryContainer = actionSoft,
        onTertiaryContainer = onActionSoft,
        background = ground,
        onBackground = ink,
        surface = card,
        onSurface = ink,
        surfaceVariant = cardStrong,
        onSurfaceVariant = inkSoft,
        surfaceTint = card,
        surfaceContainerLowest = card,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = card,
        surfaceContainerHighest = cardStrong,
        inverseSurface = ink,
        inverseOnSurface = ground,
        outline = control,
        outlineVariant = line,
        error = heat,
        onError = ground,
        errorContainer = heatSoft,
        onErrorContainer = heat
    )
}

private fun AOTurboTypography.toMaterial() = Typography(
    displayLarge = display,
    displayMedium = display,
    displaySmall = display,
    headlineLarge = title,
    headlineMedium = title,
    headlineSmall = pageTitle,
    titleLarge = heading,
    titleMedium = rowTitle,
    titleSmall = label,
    bodyLarge = body,
    bodyMedium = body,
    bodySmall = small,
    labelLarge = button,
    labelMedium = label,
    labelSmall = small
)
