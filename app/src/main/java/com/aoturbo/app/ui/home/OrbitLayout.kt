package com.aoturbo.app.ui.home

import com.aoturbo.app.core.security.isSelfPackage
import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.domain.model.OptimizationRun
import com.aoturbo.app.ui.MainUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A place around the logo. Distances are in dp at scale 1, the angle in degrees clockwise from the top. */
data class Seat(val radius: Float, val angle: Float, val iconSize: Float) {
    fun x(turn: Float = 0f): Float = radius * sin((angle + turn) * RADIANS)
    fun y(turn: Float = 0f): Float = -radius * cos((angle + turn) * RADIANS)

    private companion object {
        const val RADIANS = (PI / 180).toFloat()
    }
}

/**
 * Where the apps sit around the logo: up to six on an inner circle and up to four on an outer one.
 * The two circles are chosen so that neighbors are always the same distance apart.
 */
object OrbitLayout {
    const val INNER_RADIUS = 88f
    const val OUTER_RADIUS = 152f
    const val INNER_ICON = 48f
    const val OUTER_ICON = 40f
    const val INNER_SEATS = 6
    const val MAX_SEATS = 10

    const val HEIGHT = 236f
    const val DISC = 102f
    const val LOGO = 66f

    /** Turned a little, or it would look like a grid. */
    private const val TURN = -8f

    // Filled in this order, so that a circle with a free seat still looks balanced.
    private val innerOrder = listOf(0, 3, 1, 4, 2, 5)
    private val outerAngles = listOf(60f, 240f, 120f, 300f)

    /** How many of [count] apps are shown. Seven and nine would leave a gap, so they show one less. */
    fun seatedCount(count: Int): Int = when {
        count >= MAX_SEATS -> MAX_SEATS
        count >= 8 -> 8
        else -> count.coerceIn(0, INNER_SEATS)
    }

    fun seats(count: Int): List<Seat> {
        if (count < INNER_SEATS) {
            val start = when (count) {
                1 -> 48f
                2 -> 62f
                4 -> 45f
                else -> 0f
            }
            return List(count) { Seat(INNER_RADIUS, start + 360f / count * it, INNER_ICON) }
        }
        val inner = innerOrder.map { Seat(INNER_RADIUS, TURN + 30f + 60f * it, INNER_ICON) }
        val outer = outerAngles.take(count - INNER_SEATS).map { Seat(OUTER_RADIUS, TURN + it, OUTER_ICON) }
        return inner + outer
    }
}

/** An app around the logo. It carries a mark only when the marks tell the apps apart. */
data class OrbitApp(val packageName: String, val appName: String, val mark: AppStatus? = null)

/** The apps around the logo, unoptimized ones first. A null is a seat whose app was the last in the queue. */
fun MainUiState.orbitApps(): List<OrbitApp?> = when {
    run.isRunning -> seatsDuring(run)
    catalog.apps.isEmpty() -> installedApps
        .filterNot { it.isProtected || isSelfPackage(it.packageName) }
        .let { apps -> apps.take(OrbitLayout.seatedCount(apps.size)) }
        .map { OrbitApp(it.packageName, it.appName) }
    else -> checkedApps()
}

/** During a run an app keeps its seat until its turn comes. Then the next one in the queue takes it. */
private fun seatsDuring(run: OptimizationRun): List<OrbitApp?> {
    val seats = OrbitLayout.seatedCount(run.total - 1)
    if (seats == 0) return emptyList()
    val taken = arrayOfNulls<OrbitApp>(seats)
    for (index in run.position + 1..minOf(run.position + seats, run.total - 1)) {
        val app = run.targets[index]
        taken[index % seats] = OrbitApp(app.packageName, app.appName)
    }
    return taken.toList()
}

private fun MainUiState.checkedApps(): List<OrbitApp> {
    val justDone = if (run.isOver) run.finished.map { it.app.packageName }.toSet() else emptySet()
    val ranked = userApps
        .filter { !isSelfPackage(it.packageName) && !rules.isLocked(it) }
        .map { app ->
            val status = rules.statusOf(app)
            val rank = when {
                app.packageName in justDone -> 0
                status == AppStatus.UNOPTIMIZED -> 1
                status == AppStatus.PARTIALLY_OPTIMIZED -> 2
                else -> 3
            }
            Triple(app, status, rank)
        }
        .sortedBy { it.third }
    val shown = ranked.take(OrbitLayout.seatedCount(ranked.size))
    val tellsApart = justDone.isNotEmpty() || shown.distinctBy { it.third }.size > 1
    return shown.map { (app, status, rank) ->
        val mark = when {
            !tellsApart -> null
            rank == 0 -> AppStatus.OPTIMIZED.takeIf { status == AppStatus.OPTIMIZED } ?: AppStatus.PARTIALLY_OPTIMIZED
            status == AppStatus.UNOPTIMIZED -> status
            status == AppStatus.PARTIALLY_OPTIMIZED && partialApps.isNotEmpty() && unoptimizedApps.isEmpty() -> status
            else -> null
        }
        OrbitApp(app.packageName, app.appName, mark)
    }
}
