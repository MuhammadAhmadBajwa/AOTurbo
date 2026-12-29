package com.aoturbo.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The shape of the window, which can be a part of the screen or an unfolded phone. */
@Immutable
data class WindowLayout(val width: Dp, val height: Dp, val fontScale: Float = 1f) {
    /** Small phones, 350 wide or less. */
    val isNarrow: Boolean get() = width <= 350.dp

    /** A phone held sideways: the picture goes left, words and buttons go right. */
    val isShort: Boolean get() = height < 480.dp

    /** Too low for a picture that only repeats the words below it. */
    val isLow: Boolean get() = !hasRail && height <= 680.dp

    /** The main navigation stands at the side instead of at the bottom. */
    val hasRail: Boolean get() = width >= 600.dp || isShort

    /** Tablets and unfolded phones show two columns. */
    val isWide: Boolean get() = width >= 840.dp && !isShort

    val hasLargeText: Boolean get() = fontScale >= 1.3f
    val hasHugeText: Boolean get() = fontScale >= 1.7f

    /** How large the apps around the logo are drawn, so that the main button stays on screen. */
    val orbitScale: Float
        get() = when {
            isShort -> 0.76f
            isWide -> 1.25f
            height <= 680.dp && hasHugeText -> 0.62f
            height <= 680.dp && hasLargeText -> 0.78f
            isNarrow -> 0.88f
            else -> 1f
        }

    val gutter: Dp get() = if (hasRail) 28.dp else 20.dp
    val cardGutter: Dp get() = if (hasRail) 20.dp else 12.dp
}

val LocalWindowLayout = staticCompositionLocalOf { WindowLayout(width = 390.dp, height = 844.dp) }
