package com.aoturbo.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.aoturbo.app.R

/** The weights that AOTurbo uses. The font is variable, so they sit between the usual steps. */
object AOTurboWeights {
    val Body = FontWeight(430)
    val Small = FontWeight(450)
    val Medium = FontWeight(500)
    val Label = FontWeight(600)
    val Strong = FontWeight(640)
    val Display = FontWeight(680)
    val Heavy = FontWeight(720)

    internal val all = listOf(Body, Small, Medium, Label, Strong, Display, Heavy)
}

/** Google Sans Flex with Latin letters. Android fills in Arabic, Urdu and every other script by itself. */
@OptIn(ExperimentalTextApi::class)
val GoogleSansFlex = FontFamily(
    AOTurboWeights.all.map { weight ->
        Font(
            resId = R.font.google_sans_flex,
            weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
        )
    }
)

/** Text styles by their job. See docs/DESIGN_GUIDELINES.md, "Type". */
@Immutable
data class AOTurboTypography(
    /** The one line under the picture on Home, and setup titles. */
    val display: TextStyle,
    /** The title of a tab. */
    val title: TextStyle,
    /** The title of a page or a sheet. */
    val pageTitle: TextStyle,
    /** A large number on a card. */
    val number: TextStyle,
    val heading: TextStyle,
    /** The name of an app in a list. */
    val rowTitle: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val button: TextStyle,
    val buttonLarge: TextStyle,
    val label: TextStyle,
    /** The smallest text in the app. Nothing goes below 14. */
    val small: TextStyle
)

/**
 * How much a text grows when the person sets larger text in Android. Reading text follows the setting in
 * full. Titles grow less, because they are large already and would push the main button off the screen.
 * Android 14 and later do the same for all apps. This brings it to Android 11.
 */
internal fun textScale(sizeSp: Int, fontScale: Float): Float {
    val largest = when {
        sizeSp <= 16 -> 2.0f
        sizeSp <= 20 -> 1.68f
        sizeSp < 30 -> 1.41f
        else -> 1.22f
    }
    return fontScale.coerceAtMost(largest)
}

private fun Density.scaled(sizeSp: Int): TextUnit = (sizeSp * textScale(sizeSp, fontScale)).dp.toSp()

private fun Density.textStyle(sizeSp: Int, weight: FontWeight, line: Float, spacing: Float, breaks: LineBreak) =
    TextStyle(
        // Each text runs in its own direction, so an English name stays readable on a phone in Urdu.
        textDirection = TextDirection.Content,
        fontFamily = GoogleSansFlex,
        fontWeight = weight,
        fontSize = scaled(sizeSp),
        lineHeight = line.em,
        letterSpacing = spacing.em,
        lineBreak = breaks,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
    )

internal fun aoturboTypography(density: Density, isNarrow: Boolean, layoutDirection: LayoutDirection): AOTurboTypography = with(density) {
    // All texts start at the same side as the layout does, whatever direction they run in.
    val align = if (layoutDirection == LayoutDirection.Rtl) TextAlign.Right else TextAlign.Left
    fun style(sizeSp: Int, weight: FontWeight, line: Float, spacing: Float = 0f, breaks: LineBreak = LineBreak.Simple) =
        textStyle(sizeSp, weight, line, spacing, breaks).copy(textAlign = align)

    AOTurboTypography(
        display = style(if (isNarrow) 27 else 30, AOTurboWeights.Display, 1.14f, -0.025f, LineBreak.Heading),
        title = style(30, AOTurboWeights.Heavy, 1.14f, -0.015f, LineBreak.Heading),
        pageTitle = style(24, AOTurboWeights.Heavy, 1.17f, -0.01f, LineBreak.Heading),
        number = style(29, AOTurboWeights.Display, 1.12f, -0.03f),
        heading = style(18, AOTurboWeights.Strong, 1.3f, -0.008f, LineBreak.Heading),
        rowTitle = style(17, AOTurboWeights.Strong, 1.25f),
        body = style(16, AOTurboWeights.Body, 1.42f, breaks = LineBreak.Paragraph),
        bodyStrong = style(16, AOTurboWeights.Strong, 1.35f),
        button = style(16, AOTurboWeights.Strong, 1.25f),
        buttonLarge = style(18, AOTurboWeights.Heavy, 1.25f),
        label = style(15, AOTurboWeights.Label, 1.3f),
        small = style(14, AOTurboWeights.Small, 1.36f)
    )
}

@Composable
internal fun rememberAOTurboTypography(isNarrow: Boolean): AOTurboTypography {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    return remember(density, isNarrow, layoutDirection) { aoturboTypography(density, isNarrow, layoutDirection) }
}
