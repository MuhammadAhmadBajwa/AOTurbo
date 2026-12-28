package com.aoturbo.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {

    private fun contrast(a: Color, b: Color): Float {
        val (light, dark) = listOf(a.luminance() + 0.05f, b.luminance() + 0.05f).sortedDescending()
        return light / dark
    }

    /** WCAG 2.2 AA: 4.5 for text, 3 for marks and edges. A new color has to pass this before it ships. */
    @Test
    fun everyTextIsReadableInLightAndDark() {
        for ((name, c) in listOf("light" to LightAOTurboColors, "dark" to DarkAOTurboColors)) {
            val texts = listOf(
                "ink on sky" to (c.ink to c.sky),
                "ink on ground" to (c.ink to c.ground),
                "ink on card" to (c.ink to c.card),
                "soft ink on sky" to (c.inkSoft to c.sky),
                "soft ink on ground" to (c.inkSoft to c.ground),
                "soft ink on card" to (c.inkSoft to c.card),
                "ink on quiet button" to (c.ink to c.cardStrong),
                "brand button" to (c.onBrand to c.brand),
                "action button" to (c.onAction to c.action),
                "tile" to (c.onTint to c.tint),
                "small action button" to (c.onActionSoft to c.actionSoft),
                "unoptimized in a list" to (c.onActionSoft to c.card),
                "heat on card" to (c.heat to c.card),
                "heat on ground" to (c.heat to c.ground)
            )
            for ((what, pair) in texts) {
                val ratio = contrast(pair.first, pair.second)
                assertTrue("$name, $what: $ratio", ratio >= 4.5f)
            }
            val marks = listOf(
                "control on card" to (c.control to c.card),
                "optimized on card" to (c.optimized to c.card),
                "partial on card" to (c.partial to c.card),
                "focus edge on ground" to (c.actionEdge to c.ground)
            )
            for ((what, pair) in marks) {
                val ratio = contrast(pair.first, pair.second)
                assertTrue("$name, $what: $ratio", ratio >= 3f)
            }
        }
    }

    @Test
    fun theScrimDarkensTheScreen() {
        val light = LightAOTurboColors
        assertTrue(light.scrim.compositeOver(light.ground).luminance() < light.ground.luminance() / 2)
    }

    @Test
    fun largeTextGrowsFullyAndTitlesGrowLess() {
        assertEquals(2f, textScale(16, 2f))
        assertEquals(2f, textScale(14, 2f))
        assertTrue(textScale(30, 2f) < 1.3f)
        // A title may never end up smaller than the text below it.
        for (scale in listOf(0.85f, 1f, 1.3f, 1.5f, 2f)) {
            assertTrue("$scale", 30 * textScale(30, scale) > 16 * textScale(16, scale))
            assertTrue("$scale", 18 * textScale(18, scale) >= 15 * textScale(15, scale))
        }
        assertEquals("smaller text is not changed", 0.85f, textScale(30, 0.85f))
    }

    @Test
    fun theLayoutFollowsTheWindow() {
        val phone = WindowLayout(360.dp, 740.dp)
        assertFalse(phone.hasRail || phone.isWide || phone.isShort)

        val sideways = WindowLayout(780.dp, 360.dp)
        assertTrue(sideways.isShort && sideways.hasRail)
        assertFalse("two columns need height too", sideways.isWide)

        val unfolded = WindowLayout(674.dp, 840.dp)
        assertTrue(unfolded.hasRail)
        assertFalse(unfolded.isWide)

        val tablet = WindowLayout(1_280.dp, 800.dp)
        assertTrue(tablet.hasRail && tablet.isWide)

        val halfScreen = WindowLayout(360.dp, 330.dp)
        assertTrue("split screen", halfScreen.isShort)
    }
}
