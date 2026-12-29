package com.aoturbo.app.ui

import com.aoturbo.app.data.connection.ConnectionState
import com.aoturbo.app.data.log.LogEntry
import com.aoturbo.app.data.repository.CatalogState
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.AppSettings
import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.InstalledApp
import com.aoturbo.app.domain.model.OptimizationRun
import com.aoturbo.app.domain.model.StorageSpace
import com.aoturbo.app.domain.rules.AppRules
import com.aoturbo.app.domain.setup.DeviceReadiness
import com.aoturbo.app.ui.apps.AppFilter
import com.aoturbo.app.ui.apps.shownFor

/** Everything the main screens show. Facts only: each screen turns them into words itself. */
data class MainUiState(
    val connection: ConnectionState = ConnectionState.DISCONNECTED,
    val readiness: DeviceReadiness = DeviceReadiness(),
    val catalog: CatalogState = CatalogState(),
    val run: OptimizationRun = OptimizationRun(),
    val settings: AppSettings = AppSettings(),
    val storage: StorageSpace? = null,
    val installedApps: List<InstalledApp> = emptyList(),
    val batteryTempC: Float = 0f,
    val filter: AppFilter = AppFilter.UNOPTIMIZED,
    val searchQuery: String = "",
    val log: List<LogEntry> = emptyList()
) {
    val rules = AppRules(shieldOn = settings.protectSensitiveApps, mode = settings.compileMode)

    val isConnected: Boolean get() = connection == ConnectionState.CONNECTED

    val userApps: List<AppDexInfo> by lazy(LazyThreadSafetyMode.NONE) { catalog.apps.filter { it.isUserApp } }

    private val countByStatus: Map<AppStatus, Int> by lazy(LazyThreadSafetyMode.NONE) {
        catalog.apps.groupingBy(rules::statusOf).eachCount()
    }

    fun count(status: AppStatus): Int = countByStatus[status] ?: 0

    fun count(filter: AppFilter): Int = catalog.apps.count { filter.matches(it, rules) }

    val shownApps: List<AppDexInfo> by lazy(LazyThreadSafetyMode.NONE) {
        catalog.apps.shownFor(filter, searchQuery, rules)
    }

    /** What the button on Home optimizes: the unoptimized apps. */
    val unoptimizedApps: List<AppDexInfo> by lazy(LazyThreadSafetyMode.NONE) {
        catalog.apps.filter { rules.statusOf(it) == AppStatus.UNOPTIMIZED && rules.mayOptimize(it) }
    }

    /** What it optimizes when no app is unoptimized. Empty when partial optimization is the setting. */
    val partialApps: List<AppDexInfo> by lazy(LazyThreadSafetyMode.NONE) {
        if (settings.compileMode != CompileMode.SPEED) emptyList()
        else catalog.apps.filter { rules.statusOf(it) == AppStatus.PARTIALLY_OPTIMIZED && rules.mayOptimize(it) }
    }

    val awakeApps: List<AppDexInfo> by lazy(LazyThreadSafetyMode.NONE) { catalog.apps.filter(rules::maySleep) }

    val protectedCount: Int by lazy(LazyThreadSafetyMode.NONE) { userApps.count { it.isProtected } }
}
