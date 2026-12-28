package com.aoturbo.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aoturbo.app.core.device.DeviceReadinessMonitor
import com.aoturbo.app.core.device.StorageReader
import com.aoturbo.app.core.thermal.ThermalMonitor
import com.aoturbo.app.data.connection.ConnectionState
import com.aoturbo.app.data.connection.DeviceConnection
import com.aoturbo.app.data.log.ActivityLog
import com.aoturbo.app.data.preferences.UserPreferencesStore
import com.aoturbo.app.data.repository.AppCatalog
import com.aoturbo.app.data.repository.InstalledAppsRepository
import com.aoturbo.app.data.service.BatchOptimizationCoordinator
import com.aoturbo.app.di.AppContainer
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.InstalledApp
import com.aoturbo.app.domain.model.StorageSpace
import com.aoturbo.app.domain.model.ThemeChoice
import com.aoturbo.app.ui.apps.AppFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State and actions of Home, Apps and Settings. The lasting state lives in `data`; this class joins it
 * into one [MainUiState] and asks [MainUiState.rules] before it lets anything change an app.
 */
class MainViewModel(
    private val connection: DeviceConnection,
    private val catalog: AppCatalog,
    private val batchCoordinator: BatchOptimizationCoordinator,
    private val preferences: UserPreferencesStore,
    private val installedApps: InstalledAppsRepository,
    private val storageReader: StorageReader,
    private val thermalMonitor: ThermalMonitor,
    private val readinessMonitor: DeviceReadinessMonitor,
    private val activityLog: ActivityLog
) : ViewModel() {

    /** What only the screens care about: the list filter, and values that are read again on every visit. */
    private data class Local(
        val filter: AppFilter = AppFilter.UNOPTIMIZED,
        val searchQuery: String = "",
        val storage: StorageSpace? = null,
        val installedApps: List<InstalledApp> = emptyList(),
        val batteryTempC: Float = 0f
    )

    private val local = MutableStateFlow(
        Local(storage = storageReader.read(), batteryTempC = thermalMonitor.readSnapshot().batteryTempC)
    )

    private val initialState = MainUiState(
        connection = connection.state.value,
        readiness = readinessMonitor.read(),
        catalog = catalog.state.value,
        run = batchCoordinator.run.value,
        settings = preferences.settings.value,
        storage = local.value.storage,
        batteryTempC = local.value.batteryTempC
    )

    val ui: StateFlow<MainUiState> = combine(
        combine(connection.state, readinessMonitor.changes) { state, readiness -> state to readiness },
        combine(catalog.state, batchCoordinator.run) { apps, run -> apps to run },
        preferences.settings,
        local,
        activityLog.entries
    ) { (connectionState, readiness), (apps, run), settings, own, log ->
        MainUiState(
            connection = connectionState,
            readiness = readiness,
            catalog = apps,
            run = run,
            settings = settings,
            storage = own.storage,
            installedApps = own.installedApps,
            batteryTempC = if (run.isRunning) run.batteryTempC else own.batteryTempC,
            filter = own.filter,
            searchQuery = own.searchQuery,
            log = log
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_DELAY_MS), initialState)

    init {
        // Every new connection starts with a check, so the lists never show an old state.
        connection.state
            .distinctUntilChangedBy { it == ConnectionState.CONNECTED }
            .filter { it == ConnectionState.CONNECTED }
            .onEach { if (!catalog.state.value.isLoaded) catalog.check() }
            .launchIn(viewModelScope)

        // Optimizing takes storage, so the number on Home is read again when a run is over.
        batchCoordinator.run
            .map { it.isRunning }
            .distinctUntilChangedBy { it }
            .onEach { refreshPhone() }
            .launchIn(viewModelScope)
    }

    /** Called every time AOTurbo comes to the front. Things may have changed in the meantime. */
    fun onReturned() {
        connection.checkAlive()
        refreshPhone()
        viewModelScope.launch {
            val apps = installedApps.readUserApps()
            local.update { it.copy(installedApps = apps) }
        }
    }

    fun setFilter(filter: AppFilter) = local.update { it.copy(filter = filter) }

    fun setSearchQuery(query: String) = local.update { it.copy(searchQuery = query) }

    fun checkAgain() {
        if (batchCoordinator.run.value.isRunning) return
        batchCoordinator.dismissResult()
        refreshPhone()
        viewModelScope.launch { catalog.check() }
    }

    fun optimizeUnoptimized() = optimize(currentState().unoptimizedApps)

    fun optimizePartial() = optimize(currentState().partialApps)

    fun retryRefused() {
        val refused = batchCoordinator.run.value.failed.map { it.packageName }.toSet()
        optimize(catalog.state.value.apps.filter { it.packageName in refused })
    }

    fun compileSingle(app: AppDexInfo) = optimize(listOf(app))

    /** Every way to optimize ends here. Apps that are protected, or not the person's own, are left out. */
    fun optimize(apps: List<AppDexInfo>) {
        if (!connection.isConnected || catalog.state.value.isChecking) return
        val state = currentState()
        batchCoordinator.startBatch(
            targets = apps.filter(state.rules::mayOptimize),
            mode = state.settings.compileMode,
            includeSecondaryDex = state.settings.includeSecondaryDex
        )
    }

    fun stopRun() = batchCoordinator.cancelBatch()

    fun dismissResult() = batchCoordinator.dismissResult()

    fun setPinned(app: AppDexInfo, pinned: Boolean) {
        preferences.setPinned(app.packageName, pinned)
        catalog.onPinnedChanged(app.packageName, pinned)
    }

    fun setProtected(app: AppDexInfo, isProtected: Boolean) {
        preferences.setProtected(app.packageName, isProtected)
        catalog.onProtectedChanged(app.packageName, isProtected)
    }

    fun setCompileMode(mode: CompileMode) = preferences.setCompileMode(mode)

    fun setIncludeSecondaryDex(enabled: Boolean) = preferences.setIncludeSecondaryDex(enabled)

    fun setProtectSensitiveApps(enabled: Boolean) = preferences.setProtectSensitiveApps(enabled)

    fun setTheme(theme: ThemeChoice) = preferences.setTheme(theme)

    /** The newest facts, also when no screen is collecting [ui]. */
    private fun currentState() = ui.value.copy(
        connection = connection.state.value,
        catalog = catalog.state.value,
        settings = preferences.settings.value
    )

    private fun refreshPhone() {
        viewModelScope.launch {
            val storage = withContext(Dispatchers.IO) { storageReader.read() }
            val temperature = thermalMonitor.readSnapshot().batteryTempC
            local.update { it.copy(storage = storage, batteryTempC = temperature) }
        }
    }

    companion object {
        private const val STOP_DELAY_MS = 5_000L

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MainViewModel(
                    connection = container.connection,
                    catalog = container.catalog,
                    batchCoordinator = container.batchCoordinator,
                    preferences = container.preferencesStore,
                    installedApps = container.installedApps,
                    storageReader = container.storageReader,
                    thermalMonitor = container.thermalMonitor,
                    readinessMonitor = container.readinessMonitor,
                    activityLog = container.activityLog
                )
            }
        }
    }
}
