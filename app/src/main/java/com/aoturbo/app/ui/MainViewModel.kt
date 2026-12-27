package com.aoturbo.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aoturbo.app.core.adb.AdbClient
import com.aoturbo.app.core.security.LocalNetworkGuard
import com.aoturbo.app.core.security.PackageNameValidator
import com.aoturbo.app.core.thermal.ThermalMonitor
import com.aoturbo.app.data.preferences.UserPreferencesStore
import com.aoturbo.app.data.repository.DexOptRepository
import com.aoturbo.app.data.repository.MaintenanceRepository
import com.aoturbo.app.data.service.BatchOptimizationCoordinator
import com.aoturbo.app.di.AppContainer
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.CompileStatus
import com.aoturbo.app.domain.model.StandbyBucket
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainViewModel(
    private val adbClient: AdbClient,
    private val repo: DexOptRepository,
    private val maintenanceRepo: MaintenanceRepository,
    private val batchCoordinator: BatchOptimizationCoordinator,
    private val prefsStore: UserPreferencesStore,
    private val thermalMonitor: ThermalMonitor
) : ViewModel() {

    private val _ui = MutableStateFlow(
        MainUiState(
            connectionState = if (adbClient.isAdbConnected) ConnectionState.CONNECTED else ConnectionState.DISCONNECTED,
            batteryTempC = thermalMonitor.readSnapshot().batteryTempC,
            compileMode = prefsStore.getCompileMode(),
            includeSecondaryDex = prefsStore.getIncludeSecondaryDex(),
            protectSensitiveApps = prefsStore.getProtectSensitiveApps()
        )
    )
    val ui: StateFlow<MainUiState> = _ui.asStateFlow()

    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    init {
        viewModelScope.launch {
            batchCoordinator.progress.collect { p ->
                _ui.update { state ->
                    state.copy(
                        isCompiling = p.isRunning,
                        isThermalPaused = p.isThermalPaused,
                        compileCurrentApp = p.currentAppName,
                        compileIndex = p.currentIndex,
                        compileTotal = p.totalCount,
                        batteryTempC = if (p.batteryTempC > 0f) p.batteryTempC else state.batteryTempC,
                        statusBanner = if (p.statusText.isNotBlank()) p.statusText else state.statusBanner
                    )
                }
            }
        }

        viewModelScope.launch {
            batchCoordinator.outcomes.collect { outcome ->
                _ui.update { state ->
                    state.copy(
                        apps = state.apps.map { item ->
                            if (item.packageName == outcome.packageName) {
                                item.copy(status = outcome.newStatus, rawStatus = outcome.newRawStatus)
                            } else {
                                item
                            }
                        }
                    )
                }
            }
        }

        viewModelScope.launch {
            batchCoordinator.logEvents.collect { msg -> appendLog(msg) }
        }
    }

    private fun appendLog(msg: String) {
        val entry = "[${timeFmt.format(Date())}] $msg"
        _ui.update { state -> state.copy(logs = (state.logs + entry).takeLast(100)) }
    }

    fun setSection(section: HomeSection) = _ui.update { it.copy(selectedSection = section) }
    fun setTab(tab: FilterTab) = _ui.update { it.copy(selectedTab = tab) }
    fun setSearchQuery(query: String) = _ui.update { it.copy(searchQuery = query) }

    fun setCompileMode(mode: CompileMode) {
        prefsStore.setCompileMode(mode)
        _ui.update { it.copy(compileMode = mode) }
    }

    fun setIncludeSecondaryDex(enabled: Boolean) {
        prefsStore.setIncludeSecondaryDex(enabled)
        _ui.update { it.copy(includeSecondaryDex = enabled) }
    }

    fun setProtectSensitiveApps(enabled: Boolean) {
        prefsStore.setProtectSensitiveApps(enabled)
        _ui.update { it.copy(protectSensitiveApps = enabled) }
    }

    fun toggleFavorite(packageName: String) {
        val updated = prefsStore.toggleFavorite(packageName)
        _ui.update { state ->
            state.copy(apps = state.apps.map { it.copy(isFavorite = it.packageName in updated) })
        }
    }

    fun pairDevice(portOrHostPort: String, codeText: String) {
        if (_ui.value.connectionState == ConnectionState.PAIRING ||
            _ui.value.connectionState == ConnectionState.CONNECTING
        ) return
        val (host, port) = LocalNetworkGuard.parseHostAndPort(portOrHostPort)
        if (port == null || port !in 1..65535) {
            appendLog("Invalid pairing port: $portOrHostPort")
            _ui.update { it.copy(statusBanner = "Enter a valid pairing port (e.g. 37123).") }
            return
        }
        viewModelScope.launch {
            val target = "${host ?: (adbClient.getLocalWifiIp() ?: "127.0.0.1")}:$port"
            _ui.update {
                it.copy(
                    connectionState = ConnectionState.PAIRING,
                    statusBanner = "Pairing with $target..."
                )
            }
            appendLog("Pairing with $target...")
            val res = adbClient.pairLocal(port, codeText, host)
            if (res.isSuccess) {
                appendLog("Pairing succeeded! Auto-connecting...")
                _ui.update {
                    it.copy(
                        connectionState = ConnectionState.DISCONNECTED,
                        statusBanner = "Paired! Connecting..."
                    )
                }
                autoConnect()
            } else {
                val rawErr = res.exceptionOrNull()?.message ?: "Pairing failed"
                val cleanCode = codeText.trim()
                val err = if (cleanCode.isNotEmpty()) rawErr.replace(cleanCode, "******") else rawErr
                appendLog("Pairing error: $err")
                _ui.update {
                    it.copy(
                        connectionState = ConnectionState.DISCONNECTED,
                        statusBanner = "Pairing failed: $err"
                    )
                }
            }
        }
    }

    fun autoConnect() {
        if (_ui.value.connectionState == ConnectionState.PAIRING ||
            _ui.value.connectionState == ConnectionState.CONNECTING
        ) return
        viewModelScope.launch {
            _ui.update {
                it.copy(
                    connectionState = ConnectionState.CONNECTING,
                    apps = emptyList(),
                    selectedAppPower = null,
                    storageHealth = null,
                    statusBanner = "Looking for Wireless debugging on this phone…"
                )
            }
            appendLog("Attempting local Wireless Debugging auto-connect...")
            val res = adbClient.autoConnectLocal(timeoutMs = 8000L)
            if (res.isSuccess) {
                appendLog("Connected via Wireless Debugging!")
                _ui.update {
                    it.copy(
                        connectionState = ConnectionState.CONNECTED,
                        statusBanner = ""
                    )
                }
                scanApps()
            } else {
                val err = res.exceptionOrNull()?.message ?: "Could not connect automatically."
                appendLog("Auto-connect error: $err")
                _ui.update {
                    it.copy(
                        connectionState = ConnectionState.DISCONNECTED,
                        apps = emptyList(),
                        selectedAppPower = null,
                        storageHealth = null,
                        statusBanner = "Couldn't find Wireless debugging automatically. Make sure it's turned ON in Step 1, or tap \"Auto-connect didn't find it?\" below."
                    )
                }
            }
        }
    }

    fun connectManual(portOrHostPort: String) {
        if (_ui.value.connectionState == ConnectionState.PAIRING ||
            _ui.value.connectionState == ConnectionState.CONNECTING
        ) return
        val (host, port) = LocalNetworkGuard.parseHostAndPort(portOrHostPort)
        if (port == null || port !in 1..65535) {
            _ui.update { it.copy(statusBanner = "Enter a valid Connect Port (or IP:Port).") }
            return
        }
        viewModelScope.launch {
            val target = "${host ?: (adbClient.getLocalWifiIp() ?: "127.0.0.1")}:$port"
            _ui.update {
                it.copy(
                    connectionState = ConnectionState.CONNECTING,
                    apps = emptyList(),
                    selectedAppPower = null,
                    storageHealth = null,
                    statusBanner = "Connecting to $target..."
                )
            }
            appendLog("Connecting to $target...")
            val res = adbClient.connectManual(port, host)
            if (res.isSuccess) {
                val addr = res.getOrThrow()
                appendLog("Connected to $addr!")
                _ui.update {
                    it.copy(
                        connectionState = ConnectionState.CONNECTED,
                        statusBanner = ""
                    )
                }
                scanApps()
            } else {
                val err = res.exceptionOrNull()?.message ?: "Manual connect failed"
                appendLog("Manual connect error: $err")
                _ui.update {
                    it.copy(
                        connectionState = ConnectionState.DISCONNECTED,
                        apps = emptyList(),
                        selectedAppPower = null,
                        storageHealth = null,
                        statusBanner = err
                    )
                }
            }
        }
    }

    fun disconnect() {
        batchCoordinator.cancelBatch()
        viewModelScope.launch {
            adbClient.disconnectLocal()
            appendLog("Disconnected.")
            _ui.update {
                it.copy(
                    connectionState = ConnectionState.DISCONNECTED,
                    selectedSection = HomeSection.APPS,
                    isCompiling = false,
                    apps = emptyList(),
                    selectedAppPower = null,
                    storageHealth = null,
                    statusBanner = "Disconnected safely. Remember to turn Wireless debugging OFF in Settings."
                )
            }
        }
    }

    fun scanApps() {
        if (_ui.value.connectionState != ConnectionState.CONNECTED) {
            _ui.update { it.copy(statusBanner = "Connect to Wireless Debugging first.") }
            return
        }
        if (_ui.value.isScanning) return
        viewModelScope.launch {
            _ui.update {
                it.copy(
                    isScanning = true,
                    batteryTempC = thermalMonitor.readSnapshot().batteryTempC
                )
            }
            val res = repo.scanApps()
            if (res.isSuccess) {
                val list = res.getOrThrow()
                val verifyUser = list.count {
                    it.isUserApp && it.status == CompileStatus.VERIFY &&
                        (!_ui.value.protectSensitiveApps || !it.isProtected)
                }
                appendLog("Scan complete: ${list.size} packages ($verifyUser uncompiled user apps).")
                _ui.update {
                    it.copy(
                        isScanning = false,
                        apps = list,
                        batteryTempC = thermalMonitor.readSnapshot().batteryTempC
                    )
                }
                refreshStorageHealth()
            } else {
                val err = res.exceptionOrNull()?.message ?: "Scan failed"
                appendLog("Scan error: $err")
                _ui.update {
                    it.copy(
                        isScanning = false,
                        statusBanner = "Scan failed: $err"
                    )
                }
            }
        }
    }

    fun refreshStorageHealth() {
        if (_ui.value.connectionState != ConnectionState.CONNECTED) return
        viewModelScope.launch {
            val res = maintenanceRepo.readStorageHealth()
            if (res.isSuccess) {
                _ui.update { it.copy(storageHealth = res.getOrThrow()) }
            }
        }
    }

    fun trimAppCaches() {
        if (_ui.value.connectionState != ConnectionState.CONNECTED || _ui.value.isMaintenanceBusy) return
        viewModelScope.launch {
            _ui.update { it.copy(isMaintenanceBusy = true, maintenanceMessage = "Trimming temporary app caches…") }
            appendLog("Running pm trim-caches (temporary caches only)...")
            val res = maintenanceRepo.trimAppCaches()
            if (res.isSuccess) {
                val out = res.getOrThrow()
                val msg = if (out.reclaimedMb >= 1024f) {
                    String.format(Locale.US, "Freed %.2f GB of temporary cache (%.1f GB free).", out.reclaimedMb / 1024f, out.availableAfterGb)
                } else {
                    String.format(Locale.US, "Freed %.0f MB of temporary cache (%.1f GB free).", out.reclaimedMb, out.availableAfterGb)
                }
                appendLog(msg)
                _ui.update { it.copy(isMaintenanceBusy = false, maintenanceMessage = msg) }
                refreshStorageHealth()
            } else {
                val err = res.exceptionOrNull()?.message ?: "Cache trim failed"
                appendLog("Cache trim error: $err")
                _ui.update { it.copy(isMaintenanceBusy = false, maintenanceMessage = "Cache trim failed: $err") }
            }
        }
    }

    fun runFsTrim() {
        if (_ui.value.connectionState != ConnectionState.CONNECTED || _ui.value.isMaintenanceBusy) return
        viewModelScope.launch {
            _ui.update { it.copy(isMaintenanceBusy = true, maintenanceMessage = "Running flash storage FSTRIM…") }
            appendLog("Running sm fstrim...")
            val res = maintenanceRepo.runFsTrim()
            if (res.isSuccess) {
                appendLog("FSTRIM completed.")
                _ui.update { it.copy(isMaintenanceBusy = false, maintenanceMessage = "Flash storage trim (FSTRIM) completed.") }
                refreshStorageHealth()
            } else {
                val err = res.exceptionOrNull()?.message ?: "FSTRIM failed"
                appendLog("FSTRIM error: $err")
                _ui.update { it.copy(isMaintenanceBusy = false, maintenanceMessage = "FSTRIM skipped: $err") }
            }
        }
    }

    fun putUnusedAppsToSleep() {
        val state = _ui.value
        if (state.connectionState != ConnectionState.CONNECTED ||
            state.isMaintenanceBusy ||
            state.isScanning ||
            state.isCompiling
        ) return
        val targets = state.awakeSleepCandidates
        if (targets.isEmpty()) {
            _ui.update { it.copy(maintenanceMessage = "No non-pinned awake apps need sleeping.") }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(isMaintenanceBusy = true, maintenanceMessage = "Putting ${targets.size} app(s) into Sleeping mode…") }
            appendLog("Moving ${targets.size} non-core user apps to RARE standby bucket...")
            var moved = 0
            val movedPkgs = HashSet<String>()
            for (app in targets) {
                if (maintenanceRepo.setStandbyBucket(app.packageName, app.uid, StandbyBucket.RARE).isSuccess) {
                    moved++
                    movedPkgs.add(app.packageName)
                }
            }
            appendLog("Moved $moved/${targets.size} apps to Sleeping (RARE).")
            _ui.update { cur ->
                cur.copy(
                    isMaintenanceBusy = false,
                    maintenanceMessage = "Put $moved app(s) into Sleeping mode. Pinned and protected apps were untouched.",
                    apps = cur.apps.map { item ->
                        if (item.packageName in movedPkgs) item.copy(standbyBucket = StandbyBucket.RARE) else item
                    }
                )
            }
        }
    }

    private fun canModifyAppPower(app: AppDexInfo): Boolean =
        app.isUserApp &&
            PackageNameValidator.isUserApplicationUid(app.uid) &&
            !isSelfPackage(app.packageName) &&
            !(_ui.value.protectSensitiveApps && app.isProtected)

    fun loadAppPowerInfo(app: AppDexInfo) {
        if (_ui.value.connectionState != ConnectionState.CONNECTED ||
            !app.isUserApp ||
            !PackageNameValidator.isUserApplicationUid(app.uid) ||
            isSelfPackage(app.packageName)
        ) return
        _ui.update { it.copy(selectedAppPower = null, isPowerLoading = true) }
        viewModelScope.launch {
            val res = maintenanceRepo.readAppPowerInfo(app.packageName, app.uid)
            _ui.update { state ->
                state.copy(
                    isPowerLoading = false,
                    selectedAppPower = res.getOrNull()
                )
            }
        }
    }

    fun clearSelectedAppPower() = _ui.update { it.copy(selectedAppPower = null, isPowerLoading = false) }

    fun setAppStandbyBucket(app: AppDexInfo, bucket: StandbyBucket) {
        if (!canModifyAppPower(app)) return
        viewModelScope.launch {
            val res = maintenanceRepo.setStandbyBucket(app.packageName, app.uid, bucket)
            if (res.isSuccess) {
                appendLog("Standby bucket: ${app.appName} -> ${bucket.friendlyLabel} (${bucket.cliName})")
                _ui.update { state ->
                    state.copy(
                        selectedAppPower = state.selectedAppPower?.copy(standbyBucket = bucket),
                        apps = state.apps.map {
                            if (it.packageName == app.packageName) it.copy(standbyBucket = bucket) else it
                        }
                    )
                }
            } else {
                handlePowerActionFailure("Standby bucket update failed", res.exceptionOrNull())
            }
        }
    }

    fun setAppBackgroundRestricted(app: AppDexInfo, restricted: Boolean) {
        if (!canModifyAppPower(app)) return
        viewModelScope.launch {
            val res = maintenanceRepo.setBackgroundExecutionRestricted(app.packageName, app.uid, restricted)
            if (res.isSuccess) {
                appendLog("Background execution: ${app.appName} -> ${if (restricted) "restricted" else "allowed"}")
                _ui.update { state ->
                    state.copy(selectedAppPower = state.selectedAppPower?.copy(backgroundRunRestricted = restricted))
                }
            } else {
                handlePowerActionFailure("Background execution update failed", res.exceptionOrNull())
            }
        }
    }

    fun setAppBackgroundDataBlocked(app: AppDexInfo, blocked: Boolean) {
        if (!canModifyAppPower(app)) return
        viewModelScope.launch {
            val res = maintenanceRepo.setBackgroundDataBlocked(app.uid, blocked)
            if (res.isSuccess) {
                appendLog("Background mobile data: ${app.appName} -> ${if (blocked) "blocked" else "allowed"}")
                _ui.update { state ->
                    state.copy(selectedAppPower = state.selectedAppPower?.copy(backgroundDataBlocked = blocked))
                }
            } else {
                handlePowerActionFailure("Background data update failed", res.exceptionOrNull())
            }
        }
    }

    fun resetAppPower(app: AppDexInfo) {
        if (!canModifyAppPower(app)) return
        viewModelScope.launch {
            val res = maintenanceRepo.resetAppPowerToDefault(app.packageName, app.uid)
            if (res.isSuccess) {
                appendLog("Reset background power to Android defaults: ${app.appName}")
                _ui.update { state ->
                    state.copy(
                        selectedAppPower = state.selectedAppPower?.copy(
                            standbyBucket = StandbyBucket.WORKING_SET,
                            backgroundRunRestricted = false,
                            backgroundDataBlocked = false
                        ),
                        apps = state.apps.map {
                            if (it.packageName == app.packageName) it.copy(standbyBucket = StandbyBucket.WORKING_SET) else it
                        }
                    )
                }
            } else {
                handlePowerActionFailure("Power reset failed", res.exceptionOrNull())
            }
        }
    }

    private fun handlePowerActionFailure(prefix: String, error: Throwable?) {
        val err = error?.message ?: "unknown error"
        appendLog("$prefix: $err")
        if (!adbClient.isAdbConnected) {
            _ui.update {
                it.copy(
                    connectionState = ConnectionState.DISCONNECTED,
                    apps = emptyList(),
                    selectedAppPower = null,
                    storageHealth = null,
                    statusBanner = "Wireless debugging disconnected. Reconnect to continue."
                )
            }
        } else {
            _ui.update { it.copy(statusBanner = "$prefix: $err") }
        }
    }

    fun compileSingle(app: AppDexInfo) {
        if (_ui.value.protectSensitiveApps && app.isProtected) {
            appendLog("Blocked: ${app.appName} is shielded (Sensitive App Protection ON).")
            return
        }
        startBatchCompile(listOf(app))
    }

    fun compileAllUncompiled() {
        val state = _ui.value
        val targets = state.apps.filter {
            it.isUserApp &&
                PackageNameValidator.isUserApplicationUid(it.uid) &&
                it.status == CompileStatus.VERIFY &&
                (!state.protectSensitiveApps || !it.isProtected)
        }
        if (targets.isEmpty()) return
        startBatchCompile(targets)
    }

    fun compileFavorites() {
        val state = _ui.value
        val desired = if (state.compileMode == CompileMode.SPEED) {
            CompileStatus.SPEED
        } else {
            CompileStatus.SPEED_PROFILE
        }
        val targets = state.apps.filter {
            it.isFavorite &&
                it.status != desired &&
                (!state.protectSensitiveApps || !it.isProtected)
        }
        if (targets.isEmpty()) return
        startBatchCompile(targets)
    }

    fun cancelCompilation() {
        batchCoordinator.cancelBatch()
    }

    private fun startBatchCompile(targets: List<AppDexInfo>) {
        if (_ui.value.connectionState != ConnectionState.CONNECTED || _ui.value.isCompiling) return
        batchCoordinator.startBatch(
            targets = targets,
            mode = _ui.value.compileMode,
            includeSecondaryDex = _ui.value.includeSecondaryDex
        )
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(
                        adbClient = container.adbClient,
                        repo = container.dexOptRepository,
                        maintenanceRepo = container.maintenanceRepository,
                        batchCoordinator = container.batchCoordinator,
                        prefsStore = container.preferencesStore,
                        thermalMonitor = container.thermalMonitor
                    ) as T
                }
            }
    }
}
