package com.aoturbo.app.ui.home

import com.aoturbo.app.data.connection.ConnectionState
import com.aoturbo.app.data.repository.CatalogState
import com.aoturbo.app.domain.model.AppSettings
import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.CompileStatus
import com.aoturbo.app.domain.model.FinishedApp
import com.aoturbo.app.domain.model.InstalledApp
import com.aoturbo.app.domain.model.LastCheck
import com.aoturbo.app.domain.model.OptimizationRun
import com.aoturbo.app.domain.model.OptimizationRun.Phase
import com.aoturbo.app.domain.model.RunApp
import com.aoturbo.app.domain.setup.DeviceReadiness
import com.aoturbo.app.domain.setup.MissingPiece
import com.aoturbo.app.domain.setup.SwitchState
import com.aoturbo.app.testApp
import com.aoturbo.app.testApps
import com.aoturbo.app.ui.MainUiState
import com.aoturbo.app.ui.connectedState
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeHeroTest {

    private val notes = RunApp("com.example.notes", "Notes")
    private val maps = RunApp("com.example.maps", "Maps")

    private fun installed(name: String, updatedAt: Long, isProtected: Boolean = false) =
        InstalledApp("com.example.$name", name, updatedAt, isProtected)

    @Test
    fun unoptimizedAppsComeBeforePartialOnes() {
        val state = connectedState(testApps(2) + testApps(3, CompileStatus.SPEED_PROFILE, "part"))
        assertEquals(HomeHero.Unoptimized(2), state.homeHero())
    }

    @Test
    fun partialAppsAreOfferedWhenNothingElseIsLeft() {
        val state = connectedState(testApps(3, CompileStatus.SPEED_PROFILE) + testApps(1, CompileStatus.SPEED, "done"))
        assertEquals(HomeHero.Partial(3), state.homeHero())
    }

    @Test
    fun partialAppsCountAsDoneWhenPartialIsTheSetting() {
        val state = connectedState(testApps(3, CompileStatus.SPEED_PROFILE) + testApps(1, CompileStatus.SPEED, "done"))
            .copy(settings = AppSettings(compileMode = CompileMode.SPEED_PROFILE))
        assertEquals(HomeHero.AllDone(4), state.homeHero())
    }

    @Test
    fun protectedAppsAreNeverSomethingToDo() {
        val state = connectedState(listOf(testApp(packageName = "com.example.bank", isProtected = true)))
        assertEquals(HomeHero.AllDone(0), state.homeHero())
    }

    @Test
    fun aRunShowsTheAppThatIsOptimizedNow() {
        val run = OptimizationRun(phase = Phase.RUNNING, targets = listOf(notes, maps), position = 1)
            .withFinished(notes, 900L)
        val state = connectedState(testApps(1)).copy(run = run)
        assertEquals(HomeHero.Running(maps, done = 1, total = 2, mode = CompileMode.SPEED), state.homeHero())
        assertEquals(
            HomeHero.CoolingDown(41.5f, done = 1, total = 2),
            state.copy(run = run.copy(isCoolingDown = true, batteryTempC = 41.5f)).homeHero()
        )
    }

    @Test
    fun aFinishedRunSaysHowManyWereRefused() {
        val run = OptimizationRun(
            phase = Phase.FINISHED,
            targets = listOf(notes, maps),
            finished = listOf(FinishedApp(notes, 900L)),
            failed = listOf(maps)
        )
        assertEquals(
            HomeHero.Finished(done = 1, refused = 1, mode = CompileMode.SPEED),
            connectedState(testApps(1)).copy(run = run).homeHero()
        )
    }

    @Test
    fun aRunWithoutAnySuccessIsNotCalledFinished() {
        val run = OptimizationRun(phase = Phase.FINISHED, targets = listOf(notes), failed = listOf(notes))
        assertEquals(HomeHero.Refused(listOf(notes)), connectedState(testApps(1)).copy(run = run).homeHero())
    }

    @Test
    fun stoppingEarlySaysWhatIsLeft() {
        val run = OptimizationRun(phase = Phase.STOPPED, targets = listOf(notes, maps), finished = listOf(FinishedApp(notes, 1L)))
        assertEquals(
            HomeHero.Stopped(done = 1, total = 2, waiting = 1, mode = CompileMode.SPEED),
            connectedState(testApps(1)).copy(run = run).homeHero()
        )
    }

    @Test
    fun aCheckThatIsRunningOrFailedHidesOldCounts() {
        val connected = MainUiState(connection = ConnectionState.CONNECTED)
        assertEquals(HomeHero.Checking, connected.homeHero())
        assertEquals(HomeHero.CheckFailed, connected.copy(catalog = CatalogState(hasFailed = true)).homeHero())
    }

    @Test
    fun withoutAConnectionHomeCountsUpdatesSinceTheLastCheck() {
        val state = MainUiState(
            settings = AppSettings(lastCheck = LastCheck(timeMs = 1_000L, optimizedCount = 40)),
            installedApps = listOf(installed("notes", 2_000L), installed("maps", 500L), installed("bank", 3_000L, isProtected = true)),
            readiness = DeviceReadiness(SwitchState.ON, SwitchState.ON, SwitchState.OFF)
        )
        assertEquals(
            HomeHero.NotConnected(OfflineHeadline.UpdatedSinceLastTime(1), MissingPiece.WIRELESS_DEBUGGING),
            state.homeHero()
        )
    }

    @Test
    fun withoutUpdatesHomeSaysWhatWasDoneLastTime() {
        val state = MainUiState(
            connection = ConnectionState.LOST,
            settings = AppSettings(lastCheck = LastCheck(timeMs = 1_000L, optimizedCount = 40))
        )
        assertEquals(HomeHero.ConnectionLost(OfflineHeadline.OptimizedLastTime(40)), state.homeHero())
        assertEquals(
            HomeHero.ConnectionLost(OfflineHeadline.Unknown),
            MainUiState(connection = ConnectionState.LOST).homeHero()
        )
    }

    @Test
    fun theCardsLeaveOutTheNumberInTheHeadline() {
        val apps = testApps(2) + testApps(5, CompileStatus.SPEED, "done") + testApps(1, CompileStatus.SPEED_PROFILE, "part") +
            testApp(packageName = "com.example.bank", isProtected = true)
        val state = connectedState(apps)
        assertEquals(
            listOf(
                CountCard(5, AppStatus.OPTIMIZED),
                CountCard(1, AppStatus.PARTIALLY_OPTIMIZED),
                CountCard(1, AppStatus.PROTECTED)
            ),
            state.countCards(state.homeHero())
        )
    }

    @Test
    fun anEmptyCardIsReplacedByAllApps() {
        val state = connectedState(testApps(2) + testApps(5, CompileStatus.SPEED, "done"))
        assertEquals(
            listOf(CountCard(5, AppStatus.OPTIMIZED), CountCard(7, status = null)),
            state.countCards(state.homeHero())
        )
    }

    @Test
    fun recentAppsOnlyCarryAStatusThatIsKnown() {
        val offline = MainUiState(
            settings = AppSettings(lastCheck = LastCheck(timeMs = 1_000L, optimizedCount = 4)),
            installedApps = listOf(installed("notes", 2_000L), installed("maps", 500L), installed("bank", 3_000L, isProtected = true))
        )
        assertEquals(
            listOf(AppStatus.UNOPTIMIZED, null, AppStatus.PROTECTED),
            offline.recentApps().map { it.status }
        )
        assertEquals(listOf(null, null, AppStatus.PROTECTED), offline.copy(settings = AppSettings()).recentApps().map { it.status })
    }
}
