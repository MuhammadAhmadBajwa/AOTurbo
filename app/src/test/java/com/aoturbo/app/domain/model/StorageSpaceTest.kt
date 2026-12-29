package com.aoturbo.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageSpaceTest {

    @Test
    fun countsTheUsedPart() {
        assertEquals(75, StorageSpace(freeBytes = 32_000_000_000, totalBytes = 128_000_000_000).usedPercent)
    }

    @Test
    fun warnsOnlyWhenNearlyFull() {
        assertFalse(StorageSpace(freeBytes = 16, totalBytes = 100).isNearlyFull)
        assertTrue(StorageSpace(freeBytes = 15, totalBytes = 100).isNearlyFull)
    }

    @Test
    fun survivesNumbersThatMakeNoSense() {
        assertEquals(0, StorageSpace(freeBytes = 10, totalBytes = 0).usedPercent)
        assertEquals(0, StorageSpace(freeBytes = 200, totalBytes = 100).usedPercent)
    }
}
