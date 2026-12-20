package com.aoturbo.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aoturbo.app.core.adb.AdbClient
import com.aoturbo.app.core.thermal.ThermalMonitor
import com.aoturbo.app.data.preferences.UserPreferencesStore
import com.aoturbo.app.data.repository.DexOptRepository
import com.aoturbo.app.di.AppContainer
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.CompileStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    private val prefsStore: UserPreferencesStore,
    private val thermalMonitor: ThermalMonitor
) : ViewModel() {

    private val _ui = MutableStateFlow(
        MainUiState(
            batteryTempC = thermalMonitor.readSnapshot().batteryTempC,
            compileMode = prefsStore.getCompileMode(),
            includeSecondaryDex = prefsStore.getIncludeSecondaryDex(),
            protectSensitiveApps = prefsStore.getProtectSensitiveApps()
        )
    )
    val ui: StateFlow<MainUiState> = _ui.asStateFlow()

    private var compileJob: Job? = null
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    private fun appendLog(msg: String) {
        val entry = "[${timeFmt.format(Date())}] $msg"
        _ui.update { state -> state.copy(logs = (state.logs + entry).takeLast(80)) }
    }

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
            state.copy(
                apps = state.apps.map { it.copy(isFavorite = it.packageName in updated) }
            )
        }
    }

    fun pairDevice(portOrHostPort: String, codeText: String) {
        val (host, port) = parseHostPort(portOrHostPort)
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
                val err = res.exceptionOrNull()?.message ?: "Pairing failed"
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
        viewModelScope.launch {
            _ui.update {
                it.copy(
                    connectionState = ConnectionState.CONNECTING,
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
                        statusBanner = "Couldn't find Wireless debugging automatically. Make sure it's turned ON in Step 1, or tap \"Auto-connect didn't find it?\" below."
                    )
                }
            }
        }
    }

    fun connectManual(portOrHostPort: String) {
        val (host, port) = parseHostPort(portOrHostPort)
        if (port == null || port !in 1..65535) {
            _ui.update { it.copy(statusBanner = "Enter a valid Connect Port (or IP:Port).") }
            return
        }
        viewModelScope.launch {
            val target = "${host ?: (adbClient.getLocalWifiIp() ?: "127.0.0.1")}:$port"
            _ui.update {
                it.copy(
                    connectionState = ConnectionState.CONNECTING,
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
                        statusBanner = "Connected ($addr)! Scanning apps..."
                    )
                }
                scanApps()
            } else {
                val err = res.exceptionOrNull()?.message ?: "Manual connect failed"
                appendLog("Manual connect error: $err")
                _ui.update {
                    it.copy(
                        connectionState = ConnectionState.DISCONNECTED,
                        statusBanner = err
                    )
                }
            }
        }
    }

    fun disconnect() {
        compileJob?.cancel()
        viewModelScope.launch {
            adbClient.disconnectLocal()
            appendLog("Disconnected.")
            _ui.update {
                it.copy(
                    connectionState = ConnectionState.DISCONNECTED,
                    isCompiling = false,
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
        viewModelScope.launch {
            _ui.update {
                it.copy(
                    isScanning = true,
                    batteryTempC = thermalMonitor.readSnapshot().batteryTempC,
                    statusBanner = "Scanning ART compilation state..."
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
                        batteryTempC = thermalMonitor.readSnapshot().batteryTempC,
                        statusBanner = "Ready. $verifyUser uncompiled user app(s) found."
                    )
                }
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

    fun compileSingle(app: AppDexInfo) {
        if (_ui.value.protectSensitiveApps && app.isProtected) {
            appendLog("Blocked: ${app.appName} is shielded (Sensitive App Protection ON).")
            _ui.update { it.copy(statusBanner = "${app.appName} is shielded by Sensitive App Protection.") }
            return
        }
        startBatchCompile(listOf(app))
    }

    fun compileAllUncompiled() {
        val state = _ui.value
        val targets = state.apps.filter {
            it.isUserApp &&
                it.status == CompileStatus.VERIFY &&
                (!state.protectSensitiveApps || !it.isProtected)
        }
        if (targets.isEmpty()) {
            _ui.update { it.copy(statusBanner = "All unprotected user apps are already compiled!") }
            appendLog("0 uncompiled user apps to optimize.")
            return
        }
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
        if (targets.isEmpty()) {
            _ui.update { it.copy(statusBanner = "All starred favorites are already at ${state.compileMode.flag}!") }
            return
        }
        startBatchCompile(targets)
    }

    fun cancelCompilation() {
        compileJob?.cancel()
        appendLog("Compilation cancelled.")
        _ui.update {
            it.copy(
                isCompiling = false,
                compileCurrentApp = "",
                statusBanner = "Compilation cancelled."
            )
        }
    }

    private fun startBatchCompile(targets: List<AppDexInfo>) {
        if (_ui.value.connectionState != ConnectionState.CONNECTED || _ui.value.isCompiling) return

        val mode = _ui.value.compileMode
        val secondaryEnabled = _ui.value.includeSecondaryDex

        compileJob = viewModelScope.launch {
            _ui.update {
                it.copy(
                    isCompiling = true,
                    compileIndex = 0,
                    compileTotal = targets.size,
                    statusBanner = "Compiling ${targets.size} app(s) (${mode.flag})..."
                )
            }
            var okCount = 0
            var failCount = 0

            try {
                for ((idx, app) in targets.withIndex()) {
                    var thermal = thermalMonitor.readSnapshot()
                    while (thermal.isOverheating) {
                        _ui.update {
                            it.copy(
                                batteryTempC = thermal.batteryTempC,
                                statusBanner = "Thermal guard (${thermal.batteryTempC}°C): cooling before ${app.appName}..."
                            )
                        }
                        appendLog("Thermal guard active (${thermal.batteryTempC}°C). Pausing 15s...")
                        delay(15_000L)
                        thermal = thermalMonitor.readSnapshot()
                    }

                    _ui.update {
                        it.copy(
                            compileIndex = idx + 1,
                            compileCurrentApp = app.appName,
                            batteryTempC = thermal.batteryTempC,
                            statusBanner = "Compiling ${idx + 1}/${targets.size}: ${app.appName} (${mode.flag})..."
                        )
                    }
                    appendLog("Compiling ${app.appName} (${app.packageName}) -> ${mode.flag}")

                    val res = repo.compileApp(
                        packageName = app.packageName,
                        mode = mode,
                        includeSecondaryDex = secondaryEnabled
                    )
                    if (res.isSuccess) {
                        val outcome = res.getOrThrow()
                        if (outcome.succeeded) okCount++ else failCount++
                        val sec = String.format(Locale.US, "%.1fs", outcome.durationMs / 1000.0)
                        appendLog("Done: ${app.appName} -> ${outcome.newRawStatus} ($sec)")

                        _ui.update { state ->
                            state.copy(
                                batteryTempC = thermalMonitor.readSnapshot().batteryTempC,
                                apps = state.apps.map { item ->
                                    if (item.packageName == app.packageName) {
                                        item.copy(
                                            status = outcome.newStatus,
                                            rawStatus = outcome.newRawStatus
                                        )
                                    } else {
                                        item
                                    }
                                }
                            )
                        }
                    } else {
                        failCount++
                        appendLog("Failed: ${app.appName} -> ${res.exceptionOrNull()?.message ?: "error"}")
                    }
                }

                _ui.update {
                    it.copy(
                        isCompiling = false,
                        compileCurrentApp = "",
                        batteryTempC = thermalMonitor.readSnapshot().batteryTempC,
                        statusBanner = "Finished! Succeeded: $okCount, Failed: $failCount."
                    )
                }
                appendLog("Batch complete: succeeded=$okCount, failed=$failCount.")
            } catch (_: CancellationException) {
                _ui.update {
                    it.copy(
                        isCompiling = false,
                        compileCurrentApp = "",
                        statusBanner = "Stopped. Completed $okCount/${targets.size}."
                    )
                }
            }
        }
    }

    private fun parseHostPort(input: String): Pair<String?, Int?> {
        val trimmed = input.trim()
        return if (trimmed.contains(":")) {
            val parts = trimmed.split(":", limit = 2)
            parts[0].trim().ifEmpty { null } to parts[1].trim().toIntOrNull()
        } else {
            null to trimmed.toIntOrNull()
        }
    }

    override fun onCleared() {
        compileJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(
                        adbClient = container.adbClient,
                        repo = container.dexOptRepository,
                        prefsStore = container.preferencesStore,
                        thermalMonitor = container.thermalMonitor
                    ) as T
                }
            }
    }
}
