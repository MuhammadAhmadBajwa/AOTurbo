package com.aoturbo.app.data.repository

import com.aoturbo.app.data.connection.ConnectionState
import com.aoturbo.app.data.connection.DeviceConnection
import com.aoturbo.app.data.log.ActivityLog
import com.aoturbo.app.data.preferences.UserPreferencesStore
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.domain.model.CompileOutcome
import com.aoturbo.app.domain.model.LastCheck
import com.aoturbo.app.domain.model.StandbyBucket
import com.aoturbo.app.domain.rules.AppRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex

data class CatalogState(
    val apps: List<AppDexInfo> = emptyList(),
    val isChecking: Boolean = false,
    val hasFailed: Boolean = false,
    /** True once a check finished since the last connection. */
    val isLoaded: Boolean = false
)

/** The checked apps, shared by Home, Apps and Clean up, so that a change in one shows in all of them. */
class AppCatalog(
    private val repository: DexOptRepository,
    private val connection: DeviceConnection,
    private val preferences: UserPreferencesStore,
    private val log: ActivityLog,
    scope: CoroutineScope
) {
    private val checking = Mutex()
    private val _state = MutableStateFlow(CatalogState())
    val state: StateFlow<CatalogState> = _state.asStateFlow()

    init {
        // Without a connection the list is out of date, and nothing out of date may be acted on.
        connection.state
            .filter { it != ConnectionState.CONNECTED }
            .onEach { _state.value = CatalogState() }
            .launchIn(scope)
    }

    /** Asks Android which apps are optimized. Reads only. A second call while one runs does nothing. */
    suspend fun check() {
        if (!connection.isConnected || !checking.tryLock()) return
        try {
            _state.update { it.copy(isChecking = true, hasFailed = false) }
            val result = repository.scanApps()
            result.onSuccess { apps ->
                _state.value = CatalogState(apps = apps, isLoaded = true)
                rememberCheck(apps)
            }.onFailure { error ->
                log.add("Check failed: ${error.message ?: "no answer"}")
                _state.update { it.copy(isChecking = false, hasFailed = true) }
                connection.checkAlive()
            }
        } finally {
            _state.update { it.copy(isChecking = false) }
            checking.unlock()
        }
    }

    fun onCompiled(outcome: CompileOutcome) = change(outcome.packageName) {
        it.copy(status = outcome.newStatus, rawStatus = outcome.newRawStatus)
    }

    fun onStandbyBucketChanged(packageName: String, bucket: StandbyBucket) = change(packageName) {
        it.copy(standbyBucket = bucket)
    }

    fun onPinnedChanged(packageName: String, pinned: Boolean) = change(packageName) {
        it.copy(isFavorite = pinned)
    }

    fun onProtectedChanged(packageName: String, isProtected: Boolean) = change(packageName) {
        it.copy(isUserProtected = isProtected)
    }

    private fun change(packageName: String, transform: (AppDexInfo) -> AppDexInfo) {
        _state.update { state ->
            state.copy(apps = state.apps.map { if (it.packageName == packageName) transform(it) else it })
        }
    }

    private fun rememberCheck(apps: List<AppDexInfo>) {
        val settings = preferences.settings.value
        val rules = AppRules(settings.protectSensitiveApps, settings.compileMode)
        val byStatus = apps.groupingBy(rules::statusOf).eachCount()
        val optimized = byStatus[AppStatus.OPTIMIZED] ?: 0
        val unoptimized = byStatus[AppStatus.UNOPTIMIZED] ?: 0
        preferences.setLastCheck(LastCheck(timeMs = System.currentTimeMillis(), optimizedCount = optimized))
        log.add("Check complete: ${apps.size} packages, $unoptimized unoptimized")
    }
}
