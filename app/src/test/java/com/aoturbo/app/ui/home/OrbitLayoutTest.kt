package com.aoturbo.app.ui.home

import androidx.compose.ui.unit.dp
import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.domain.model.CompileStatus
import com.aoturbo.app.domain.model.OptimizationRun
import com.aoturbo.app.domain.model.OptimizationRun.Phase
import com.aoturbo.app.domain.model.RunApp
import com.aoturbo.app.testApp
import com.aoturbo.app.testApps
import com.aoturbo.app.ui.connectedState
import com.aoturbo.app.ui.theme.WindowLayout
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrbitLayoutTest {

    @Test
    fun iconsNeverTouch() {
        for (count in 1..OrbitLayout.MAX_SEATS) {
            val seats = OrbitLayout.seats(OrbitLayout.seatedCount(count))
            for (a in seats.indices) for (b in a + 1 until seats.size) {
                val distance = hypot(seats[a].x() - seats[b].x(), seats[a].y() - seats[b].y())
                val touching = (seats[a].iconSize + seats[b].iconSize) / 2
                assertTrue("$count apps: ${distance - touching} dp between $a and $b", distance - touching >= 12f)
            }
        }
    }

    @Test
    fun iconsStayInsideTheScreenOfEveryPhone() {
        val seats = OrbitLayout.seats(OrbitLayout.MAX_SEATS)
        for (width in listOf(320, 350, 351, 360, 411)) {
            val scale = WindowLayout(width.dp, 740.dp).orbitScale
            val farthest = seats.maxOf { abs(it.x()) + it.iconSize / 2 } * scale
            assertTrue("$width wide: $farthest", farthest <= width / 2 - 10)
        }
        assertTrue(seats.all { abs(it.y()) + it.iconSize / 2 <= OrbitLayout.HEIGHT / 2 })
    }

    @Test
    fun aGapIsNeverLeftOnTheOuterCircle() {
        assertEquals(listOf(0, 1, 5, 6, 6, 8, 8, 10, 10), listOf(0, 1, 5, 6, 7, 8, 9, 10, 400).map(OrbitLayout::seatedCount))
    }

    @Test
    fun duringARunEveryWaitingAppKeepsItsSeat() {
        val targets = List(9) { RunApp("com.example.app$it", "App $it") }
        val run = OptimizationRun(phase = Phase.RUNNING, targets = targets)
        val before = connectedState(emptyList()).copy(run = run.copy(position = 2)).orbitApps()
        val after = connectedState(emptyList()).copy(run = run.copy(position = 3)).orbitApps()
        val changed = before.indices.filter { before[it] != after[it] }
        assertEquals("only the seat of the app whose turn it is", 1, changed.size)
        assertEquals("com.example.app3", before[changed.single()]?.packageName)
        assertNull(after[changed.single()])
    }

    @Test
    fun marksShowOnlyWhenTheyTellAppsApart() {
        assertTrue(connectedState(testApps(6, CompileStatus.SPEED)).orbitApps().all { it?.mark == null })
        val mixed = connectedState(testApps(2) + testApps(6, CompileStatus.SPEED, "done")).orbitApps()
        assertEquals(listOf(AppStatus.UNOPTIMIZED, AppStatus.UNOPTIMIZED), mixed.mapNotNull { it?.mark })
        assertEquals("com.example.app0", mixed.first()?.packageName)
    }

    @Test
    fun protectedAppsAndTheAppItselfAreNotInThePicture() {
        val apps = listOf(
            testApp(packageName = "com.example.bank", isProtected = true),
            testApp(packageName = "com.aoturbo.app"),
            testApp(packageName = "com.example.notes")
        )
        assertEquals(listOf("com.example.notes"), connectedState(apps).orbitApps().map { it?.packageName })
    }
}
