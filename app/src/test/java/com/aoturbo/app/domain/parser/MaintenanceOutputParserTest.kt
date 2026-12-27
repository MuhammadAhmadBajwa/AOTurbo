package com.aoturbo.app.domain.parser

import com.aoturbo.app.domain.model.StandbyBucket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MaintenanceOutputParserTest {

    @Test
    fun buildStorageHealthInfo_parsesDfDiskstatsAndPsi() {
        val df = """
            Filesystem      1K-blocks     Used Available Use% Mounted on
            /dev/block/dm-5 112580592 67548355  45032237  60% /data
        """.trimIndent()
        val diskstats = """
            Latency: 1ms [512B Data Write]
            Recent Disk Write Speed (kB/s) = 24576
            Data-Free: 45032237K / 112580592K total = 40% free
        """.trimIndent()
        val psiIo = """
            some avg10=1.10 avg60=2.45 avg300=3.10 total=123456
            full avg10=0.40 avg60=0.95 avg300=1.20 total=45678
        """.trimIndent()

        val info = MaintenanceOutputParser.buildStorageHealthInfo(df, diskstats, psiIo)
        assertNotNull(info)
        info!!
        assertEquals(112580592L, info.totalKb)
        assertEquals(67548355L, info.usedKb)
        assertEquals(45032237L, info.availableKb)
        assertEquals(60, info.usedPercent)
        assertEquals(24576, info.writeSpeedKbPerSec)
        assertEquals(24.0f, info.writeSpeedMbPerSec!!, 0.01f)
        assertEquals(2.45f, info.ioPressureSomeAvg60!!, 0.01f)
        assertEquals(0.95f, info.ioPressureFullAvg60!!, 0.01f)
        assertFalse(info.isIoBusy)
        assertFalse(info.isStorageLow)
    }

    @Test
    fun parseAllStandbyBuckets_parsesNumericAndColonFormats() {
        val raw = """
            com.example.alpha: 10
            com.example.beta 40
            com.example.gamma: 45
            com.example.delta 20
        """.trimIndent()

        val buckets = MaintenanceOutputParser.parseAllStandbyBuckets(raw)
        assertEquals(StandbyBucket.ACTIVE, buckets["com.example.alpha"])
        assertEquals(StandbyBucket.RARE, buckets["com.example.beta"])
        assertEquals(StandbyBucket.RESTRICTED, buckets["com.example.gamma"])
        assertEquals(StandbyBucket.WORKING_SET, buckets["com.example.delta"])
    }

    @Test
    fun isBackgroundRestricted_detectsIgnoreAndAllow() {
        assertTrue(MaintenanceOutputParser.isBackgroundRestricted("Uid mode: RUN_ANY_IN_BACKGROUND: ignore"))
        assertTrue(MaintenanceOutputParser.isBackgroundRestricted("RUN_IN_BACKGROUND: deny"))
        assertFalse(MaintenanceOutputParser.isBackgroundRestricted("No operations. Default mode: allow"))
    }

    @Test
    fun parseBlockedBackgroundUids_extractsAllValidUids() {
        val raw = "Restrict background blacklisted UIDs: 10290 10315 10402"
        val uids = MaintenanceOutputParser.parseBlockedBackgroundUids(raw)
        assertEquals(setOf(10290, 10315, 10402), uids)
    }
}
