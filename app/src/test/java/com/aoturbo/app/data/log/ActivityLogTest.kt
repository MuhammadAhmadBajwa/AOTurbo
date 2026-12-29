package com.aoturbo.app.data.log

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ActivityLogTest {

    @Test
    fun neverKeepsNetworkAddresses() {
        assertEquals("Connected to [address]", ActivityLog.redact("Connected to 192.0.2.15:40411"))
        assertEquals("Connected to [address]", ActivityLog.redact("Connected to 192.0.2.15"))
        assertFalse(ActivityLog.redact("Failed: [2001:db8:0:0:0:0:0:15]:40411").contains("2001"))
    }

    @Test
    fun neverKeepsPairingCodes() {
        assertEquals("Pairing failed for ******", ActivityLog.redact("Pairing failed for 482910"))
    }

    @Test
    fun keepsWhatABugReportNeeds() {
        val lines = listOf(
            "Scan complete: 266 packages, 12 unoptimized",
            "Done: com.example.maps, speed, 7.1 s",
            "Paused at 41.2 C"
        )
        lines.forEach { assertEquals(it, ActivityLog.redact(it)) }
    }

    @Test
    fun dropsTheOldestLinesFirst() {
        var now = 0L
        val log = ActivityLog(clock = { ++now })
        repeat(205) { log.add("line $it") }
        val entries = log.entries.value
        assertEquals(200, entries.size)
        assertEquals("line 5", entries.first().text)
        assertEquals("line 204", entries.last().text)
        assertEquals(205L, entries.last().timeMs)
    }
}
