package com.aoturbo.app.di

import android.content.Context
import com.aoturbo.app.core.adb.AdbClient
import com.aoturbo.app.core.adb.LocalAdbManager
import com.aoturbo.app.core.thermal.ThermalMonitor
import com.aoturbo.app.data.preferences.UserPreferencesStore
import com.aoturbo.app.data.repository.DexOptRepository
import com.aoturbo.app.data.repository.MaintenanceRepository
import com.aoturbo.app.data.service.BatchOptimizationCoordinator

/**
 * Lightweight manual dependency container following Android's recommended app architecture.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val adbClient: AdbClient by lazy { LocalAdbManager(appContext) }
    val preferencesStore: UserPreferencesStore by lazy { UserPreferencesStore(appContext) }
    val thermalMonitor: ThermalMonitor by lazy { ThermalMonitor(appContext) }
    val dexOptRepository: DexOptRepository by lazy {
        DexOptRepository(
            context = appContext,
            adbClient = adbClient,
            prefsStore = preferencesStore
        )
    }
    val maintenanceRepository: MaintenanceRepository by lazy {
        MaintenanceRepository(adbClient = adbClient)
    }
    val batchCoordinator: BatchOptimizationCoordinator by lazy {
        BatchOptimizationCoordinator(
            appContext = appContext,
            dexOptRepository = dexOptRepository,
            thermalMonitor = thermalMonitor
        )
    }
}
