package com.aoturbo.app.ui.cleanup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aoturbo.app.data.connection.ConnectionState
import com.aoturbo.app.data.connection.DeviceConnection
import com.aoturbo.app.data.log.ActivityLog
import com.aoturbo.app.data.preferences.UserPreferencesStore
import com.aoturbo.app.data.repository.AppCatalog
import com.aoturbo.app.data.repository.ChangeRefusedException
import com.aoturbo.app.data.repository.MaintenanceRepository
import com.aoturbo.app.data.service.BatchOptimizationCoordinator
import com.aoturbo.app.di.AppContainer
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.StandbyBucket
import com.aoturbo.app.domain.rules.AppRules
import com.aoturbo.app.ui.UiMessages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Clears temporary files, trims the storage and puts apps to sleep, one thing at a time. */
class CleanUpViewModel(
    private val repository: MaintenanceRepository,
    private val catalog: AppCatalog,
    private val connection: DeviceConnection,
    private val batchCoordinator: BatchOptimizationCoordinator,
    private val preferences: UserPreferencesStore,
    private val messages: UiMessages,
    private val log: ActivityLog
) : ViewModel() {
    private val _ui = MutableStateFlow(CleanUpUiState())
    val ui: StateFlow<CleanUpUiState> = _ui.asStateFlow()

    init {
        connection.state
            .filter { it != ConnectionState.CONNECTED }
            .onEach { _ui.value = CleanUpUiState() }
            .launchIn(viewModelScope)
    }

    /** Called when the tab opens. The numbers under "Technical details" are only read then. */
    fun refresh() {
        if (!connection.isConnected) return
        viewModelScope.launch {
            val health = repository.readStorageHealth().getOrNull()
            if (connection.isConnected) _ui.update { it.copy(health = health) }
        }
    }

    fun clearTemporaryFiles() = runTask(CleanUpTask.CLEAR_FILES, "Clearing temporary files") {
        repository.trimAppCaches().map { CleanUpResult.FilesCleared(it.reclaimedKb * BYTES_PER_KB) }
    }

    fun trimStorage() = runTask(CleanUpTask.TRIM_STORAGE, "Trimming the storage") {
        repository.runFsTrim().map { CleanUpResult.StorageTrimmed }
    }

    /** Puts the ticked apps to sleep. The rules are asked again for each, because the list may be old. */
    fun putToSleep(apps: List<AppDexInfo>) {
        if (!isFree()) return
        val rules = currentRules()
        val current = catalog.state.value.apps.associateBy { it.packageName }
        val targets = apps.mapNotNull { current[it.packageName] }.filter(rules::maySleep)
        if (targets.isEmpty()) return

        _ui.update { it.copy(isChangingSleep = true) }
        viewModelScope.launch {
            val slept = targets.filter { changeBucket(it.packageName, it.uid, StandbyBucket.RARE) }
            log.add("Put ${slept.size} of ${targets.size} apps to sleep")
            _ui.update { state ->
                val now = slept.map { SleptApp(it.packageName, it.uid, before = it.standbyBucket) }
                state.copy(isChangingSleep = false, sleptApps = state.sleptApps + now)
            }
        }
    }

    /** Gives every app that was put to sleep here the level back that it had before. */
    fun wakeAgain() {
        if (!isFree()) return
        _ui.update { it.copy(isChangingSleep = true) }
        viewModelScope.launch {
            // An app that was protected in the meantime is left alone. It wakes up when it is opened.
            val rules = currentRules()
            val allowed = catalog.state.value.apps.filter(rules::mayChangePower).map { it.packageName }.toSet()
            val stillAsleep = _ui.value.sleptApps
                .filter { it.packageName in allowed }
                .filterNot { changeBucket(it.packageName, it.uid, it.before) }
            log.add("Woke the apps again")
            _ui.update { it.copy(isChangingSleep = false, sleptApps = stillAsleep) }
        }
    }

    private suspend fun changeBucket(packageName: String, uid: Int, bucket: StandbyBucket): Boolean {
        val result = repository.setStandbyBucket(packageName, uid, bucket)
        if (result.exceptionOrNull() is ChangeRefusedException) messages.showRefusal()
        if (result.isSuccess) catalog.onStandbyBucketChanged(packageName, bucket)
        return result.isSuccess
    }

    private fun runTask(task: CleanUpTask, description: String, action: suspend () -> Result<CleanUpResult>) {
        if (!isFree()) return
        _ui.update { it.copy(running = task, result = null) }
        viewModelScope.launch {
            log.add(description)
            val result = action().getOrElse { error ->
                log.add("Failed: ${error.message ?: "no answer"}")
                connection.checkAlive()
                CleanUpResult.Failed
            }
            if (!connection.isConnected) return@launch
            _ui.update { it.copy(running = null, result = result) }
            refresh()
        }
    }

    private fun currentRules(): AppRules =
        preferences.settings.value.let { AppRules(it.protectSensitiveApps, it.compileMode) }

    private fun isFree(): Boolean = connection.isConnected &&
        !batchCoordinator.run.value.isRunning &&
        _ui.value.running == null &&
        !_ui.value.isChangingSleep

    companion object {
        private const val BYTES_PER_KB = 1_024L

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CleanUpViewModel(
                    repository = container.maintenanceRepository,
                    catalog = container.catalog,
                    connection = container.connection,
                    batchCoordinator = container.batchCoordinator,
                    preferences = container.preferencesStore,
                    messages = container.messages,
                    log = container.activityLog
                )
            }
        }
    }
}
