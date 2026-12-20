package com.aoturbo.app.core.adb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PairingInputParserTest {

    @Test
    fun parsesCodeOnlyWhenMdnsPortDiscovered() {
        val parsed = PairingReplyReceiver.parsePairingInput(
            raw = "482910",
            autoHost = "192.168.1.10",
            autoPort = 37123
        )
        assertEquals(Triple("192.168.1.10", 37123, "482910"), parsed)
    }

    @Test
    fun parsesPortAndCodePair() {
        val parsed = PairingReplyReceiver.parsePairingInput(
            raw = "37123 482910",
            autoHost = null,
            autoPort = null
        )
        assertEquals(Triple(null, 37123, "482910"), parsed)
    }

    @Test
    fun parsesHostPortAndCode() {
        val parsed = PairingReplyReceiver.parsePairingInput(
            raw = "192.168.1.5:37123 482910",
            autoHost = null,
            autoPort = null
        )
        assertEquals(Triple("192.168.1.5", 37123, "482910"), parsed)
    }

    @Test
    fun rejectsInvalidCodes() {
        assertNull(PairingReplyReceiver.parsePairingInput("12345", null, 37123))
        assertNull(PairingReplyReceiver.parsePairingInput("482910", null, null))
        assertNull(PairingReplyReceiver.parsePairingInput("99999 482910", null, null))
    }
}
