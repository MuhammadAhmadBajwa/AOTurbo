package com.aoturbo.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OptimizationRunTest {

    private val apps = listOf("alpha", "beta", "gamma").map { RunApp("com.example.$it", it) }

    @Test
    fun knowsTheCurrentAppAndWhatComesNext() {
        val run = OptimizationRun(phase = OptimizationRun.Phase.RUNNING, targets = apps, position = 1)
        assertEquals(apps[1], run.current)
        assertEquals(listOf(apps[2]), run.upNext)
        assertEquals(3, run.total)
        assertTrue(run.isRunning)
        assertFalse(run.isOver)
    }

    @Test
    fun keepsTheNamesOfFinishedAndFailedApps() {
        val run = OptimizationRun(phase = OptimizationRun.Phase.RUNNING, targets = apps)
            .withFinished(apps[0], durationMs = 1_200L)
            .withFailed(apps[1])
        assertEquals(1, run.doneCount)
        assertEquals(listOf(apps[1]), run.failed)
        assertEquals(1_200L, run.finished.single().durationMs)
    }

    @Test
    fun hasNoCurrentAppOnceItIsOver() {
        for (phase in listOf(
            OptimizationRun.Phase.FINISHED,
            OptimizationRun.Phase.STOPPED,
            OptimizationRun.Phase.INTERRUPTED
        )) {
            val run = OptimizationRun(phase = phase, targets = apps, position = 1)
            assertTrue(run.isOver)
            assertNull(run.current)
            assertTrue(run.upNext.isEmpty())
        }
    }
}
