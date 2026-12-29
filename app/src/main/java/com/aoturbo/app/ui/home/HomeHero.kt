package com.aoturbo.app.ui.home

import com.aoturbo.app.data.connection.ConnectionState
import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.OptimizationRun
import com.aoturbo.app.domain.model.RunApp
import com.aoturbo.app.domain.setup.MissingPiece
import com.aoturbo.app.domain.setup.missingPiece
import com.aoturbo.app.ui.MainUiState

/** The one thing that matters now. Home shows exactly one of these: a picture, a line and a button. */
sealed interface HomeHero {
    data object Checking : HomeHero
    data object CheckFailed : HomeHero

    data class Running(val app: RunApp, val done: Int, val total: Int, val mode: CompileMode) : HomeHero
    data class CoolingDown(val tempC: Float, val done: Int, val total: Int) : HomeHero

    /** At least one app was optimized. [refused] counts the ones that Android did not accept. */
    data class Finished(val done: Int, val refused: Int, val mode: CompileMode) : HomeHero
    data class Refused(val apps: List<RunApp>) : HomeHero
    data class Stopped(val done: Int, val total: Int, val waiting: Int, val mode: CompileMode) : HomeHero

    data class Unoptimized(val count: Int) : HomeHero
    data class Partial(val count: Int) : HomeHero
    data class AllDone(val count: Int) : HomeHero

    data object Connecting : HomeHero
    data class NotConnected(val headline: OfflineHeadline, val missing: MissingPiece) : HomeHero
    data class ConnectionLost(val headline: OfflineHeadline) : HomeHero

    /** True while the app is working. The apps then circle the logo. */
    val isWorking: Boolean get() = this is Checking || this is Running || this is Connecting
}

/** What Home can say about the apps before Android has been asked. */
sealed interface OfflineHeadline {
    data class UpdatedSinceLastTime(val count: Int) : OfflineHeadline
    data class OptimizedLastTime(val count: Int) : OfflineHeadline
    data object Unknown : OfflineHeadline
}

fun MainUiState.homeHero(): HomeHero = when (connection) {
    ConnectionState.CONNECTING, ConnectionState.PAIRING -> HomeHero.Connecting
    ConnectionState.LOST -> HomeHero.ConnectionLost(offlineHeadline())
    ConnectionState.DISCONNECTED -> HomeHero.NotConnected(offlineHeadline(), readiness.missingPiece())
    ConnectionState.CONNECTED -> connectedHero()
}

private fun MainUiState.connectedHero(): HomeHero {
    val app = run.current
    return when {
        app != null && run.isCoolingDown -> HomeHero.CoolingDown(run.batteryTempC, run.doneCount, run.total)
        app != null -> HomeHero.Running(app, run.doneCount, run.total, run.mode)
        catalog.isChecking || (!catalog.isLoaded && !catalog.hasFailed) -> HomeHero.Checking
        catalog.hasFailed -> HomeHero.CheckFailed
        run.phase == OptimizationRun.Phase.STOPPED ->
            HomeHero.Stopped(run.doneCount, run.total, waiting = unoptimizedApps.size, mode = run.mode)
        run.isOver && run.doneCount == 0 && run.failed.isNotEmpty() -> HomeHero.Refused(run.failed)
        run.isOver && run.doneCount > 0 -> HomeHero.Finished(run.doneCount, run.failed.size, run.mode)
        unoptimizedApps.isNotEmpty() -> HomeHero.Unoptimized(unoptimizedApps.size)
        partialApps.isNotEmpty() -> HomeHero.Partial(partialApps.size)
        else -> HomeHero.AllDone(
            count(AppStatus.OPTIMIZED) +
                if (settings.compileMode == CompileMode.SPEED_PROFILE) count(AppStatus.PARTIALLY_OPTIMIZED) else 0
        )
    }
}

private fun MainUiState.offlineHeadline(): OfflineHeadline {
    val lastCheck = settings.lastCheck ?: return OfflineHeadline.Unknown
    val updated = installedApps.count { it.lastUpdateTimeMs > lastCheck.timeMs && !isLeftAlone(it.packageName, it.isProtected) }
    return when {
        updated > 0 -> OfflineHeadline.UpdatedSinceLastTime(updated)
        lastCheck.optimizedCount > 0 -> OfflineHeadline.OptimizedLastTime(lastCheck.optimizedCount)
        else -> OfflineHeadline.Unknown
    }
}

/** Protected apps are never optimized, so Home doesn't count their updates as something to do. */
private fun MainUiState.isLeftAlone(packageName: String, isProtected: Boolean): Boolean =
    packageName in settings.protectedApps || (settings.protectSensitiveApps && isProtected)
