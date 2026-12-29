package com.aoturbo.app.domain.setup

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneMakerTest {

    @Test
    fun findsTheMakerWhateverTheSpelling() {
        assertEquals(PhoneMaker.SAMSUNG, PhoneMaker.from("samsung", "samsung"))
        assertEquals(PhoneMaker.XIAOMI, PhoneMaker.from("Xiaomi", "POCO"))
        assertEquals(PhoneMaker.OPPO, PhoneMaker.from("OnePlus", "OnePlus"))
        assertEquals(PhoneMaker.OPPO, PhoneMaker.from("realme", "realme"))
        assertEquals(PhoneMaker.VIVO, PhoneMaker.from("vivo", "iQOO"))
        assertEquals(PhoneMaker.TRANSSION, PhoneMaker.from("INFINIX MOBILITY LIMITED", "Infinix"))
        assertEquals(PhoneMaker.TRANSSION, PhoneMaker.from("INFINIX MOBILITY LIMITED", null))
        assertEquals(PhoneMaker.PIXEL, PhoneMaker.from("Google", "google"))
        assertEquals(PhoneMaker.PIXEL, PhoneMaker.from("HMD Global", "Nokia"))
    }

    @Test
    fun theBrandOnTheBoxWinsOverTheFactory() {
        assertEquals(PhoneMaker.XIAOMI, PhoneMaker.from("Example Factory", "Redmi"))
    }

    @Test
    fun anythingElseGetsTheGeneralSteps() {
        assertEquals(PhoneMaker.OTHER, PhoneMaker.from("Acme", "Acme"))
        assertEquals(PhoneMaker.OTHER, PhoneMaker.from(null, null))
        assertEquals(PhoneMaker.OTHER, PhoneMaker.from("", " "))
        assertEquals(PhoneMaker.OTHER, PhoneMaker.from("googleplex", "vivofit"))
    }
}
