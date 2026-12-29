package com.aoturbo.app.di

import android.content.Context
import com.aoturbo.app.core.adb.AdbClient
import com.aoturbo.app.core.adb.LocalAdbManager
import com.aoturbo.app.core.device.DeviceReadinessMonitor
import com.aoturbo.app.core.device.StorageReader
import com.aoturbo.app.core.thermal.ThermalMonitor
import com.aoturbo.app.data.connection.DeviceConnection
import com.aoturbo.app.data.log.ActivityLog
import com.aoturbo.app.data.preferences.UserPreferencesStore
import com.aoturbo.app.data.repository.AppCatalog
import com.aoturbo.app.data.repository.DexOptRepository
import com.aoturbo.app.data.repository.InstalledAppsRepository
import com.aoturbo.app.data.repository.MaintenanceRepository
import com.aoturbo.app.data.service.BatchOptimizationCoordinator
import com.aoturbo.app.data.service.SetupGuideCoordinator
import com.aoturbo.app.ui.UiMessages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Lightweight manual dependency container following Android's recommended app architecture.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    /** Lives as long as the process, for work that must not end with a screen. */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val activityLog: ActivityLog by lazy { ActivityLog() }
    val messages: UiMessages by lazy { UiMessages() }
    val adbClient: AdbClient by lazy { LocalAdbManager(appContext) }
    val preferencesStore: UserPreferencesStore by lazy { UserPreferencesStore(appContext) }
    val thermalMonitor: ThermalMonitor by lazy { ThermalMonitor(appContext) }
    val readinessMonitor: DeviceReadinessMonitor by lazy { DeviceReadinessMonitor(appContext) }
    val storageReader: StorageReader by lazy { StorageReader(appContext) }

    val connection: DeviceConnection by lazy {
        DeviceConnection(adbClient = adbClient, preferences = preferencesStore, log = activityLog)
    }
    val installedApps: InstalledAppsRepository by lazy {
        InstalledAppsRepository(context = appContext, preferences = preferencesStore)
    }
    val maintenanceRepository: MaintenanceRepository by lazy {
        MaintenanceRepository(adbClient = adbClient)
    }
    private val dexOptRepository: DexOptRepository by lazy {
        DexOptRepository(context = appContext, adbClient = adbClient, prefsStore = preferencesStore)
    }
    val catalog: AppCatalog by lazy {
        AppCatalog(
            repository = dexOptRepository,
            connection = connection,
            preferences = preferencesStore,
            log = activityLog,
            scope = applicationScope
        )
    }
    val batchCoordinator: BatchOptimizationCoordinator by lazy {
        BatchOptimizationCoordinator(
            appContext = appContext,
            dexOptRepository = dexOptRepository,
            catalog = catalog,
            connection = connection,
            thermalMonitor = thermalMonitor,
            log = activityLog,
            scope = applicationScope
        )
    }
    val setupGuide: SetupGuideCoordinator by lazy {
        SetupGuideCoordinator(
            appContext = appContext,
            readiness = readinessMonitor,
            connection = connection,
            scope = applicationScope
        )
    }
}
