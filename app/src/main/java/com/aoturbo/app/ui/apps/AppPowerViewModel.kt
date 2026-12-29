package com.aoturbo.app.ui.apps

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
import com.aoturbo.app.di.AppContainer
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.AppPowerInfo
import com.aoturbo.app.domain.model.StandbyBucket
import com.aoturbo.app.domain.rules.AppRules
import com.aoturbo.app.ui.UiMessage
import com.aoturbo.app.ui.UiMessages
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the app that is open may do in the background, and the switches that change it. */
class AppPowerViewModel(
    private val repository: MaintenanceRepository,
    private val catalog: AppCatalog,
    private val connection: DeviceConnection,
    private val preferences: UserPreferencesStore,
    private val messages: UiMessages,
    private val log: ActivityLog
) : ViewModel() {
    private var loading: Job? = null
    private val _power = MutableStateFlow(AppPowerState())
    val power: StateFlow<AppPowerState> = _power.asStateFlow()

    init {
        // What was read over one connection says nothing about the next one.
        connection.state
            .filter { it != ConnectionState.CONNECTED }
            .onEach { clear() }
            .launchIn(viewModelScope)
    }

    fun load(app: AppDexInfo) {
        clear()
        if (!canModifyAppPower(app)) return
        _power.value = AppPowerState(isLoading = true)
        loading = viewModelScope.launch {
            val info = repository.readAppPowerInfo(app.packageName, app.uid).getOrNull()
            _power.value = AppPowerState(info = info)
        }
    }

    fun clear() {
        loading?.cancel()
        _power.value = AppPowerState()
    }

    fun setAppStandbyBucket(app: AppDexInfo, bucket: StandbyBucket) = change(
        app,
        what = "Background level of ${app.packageName}: ${bucket.cliName}",
        command = { repository.setStandbyBucket(app.packageName, app.uid, bucket) },
        onDone = {
            catalog.onStandbyBucketChanged(app.packageName, bucket)
            update(app, isChosenHere = true) { it.copy(standbyBucket = bucket) }
        }
    )

    fun setAppBackgroundRestricted(app: AppDexInfo, restricted: Boolean) = change(
        app,
        what = "Background work of ${app.packageName}: ${if (restricted) "stopped" else "allowed"}",
        command = { repository.setBackgroundExecutionRestricted(app.packageName, app.uid, restricted) },
        onDone = { update(app) { it.copy(backgroundRunRestricted = restricted) } }
    )

    fun setAppBackgroundDataBlocked(app: AppDexInfo, blocked: Boolean) = change(
        app,
        what = "Background data of ${app.packageName}: ${if (blocked) "blocked" else "allowed"}",
        command = { repository.setBackgroundDataBlocked(app.uid, blocked) },
        onDone = { update(app) { it.copy(backgroundDataBlocked = blocked) } }
    )

    fun resetAppPower(app: AppDexInfo) = change(
        app,
        what = "Background settings of ${app.packageName}: reset",
        command = { repository.resetAppPowerToDefault(app.packageName, app.uid) },
        onDone = {
            catalog.onStandbyBucketChanged(app.packageName, StandbyBucket.WORKING_SET)
            update(app, isChosenHere = false) {
                it.copy(
                    standbyBucket = StandbyBucket.WORKING_SET,
                    backgroundRunRestricted = false,
                    backgroundDataBlocked = false
                )
            }
            messages.show(UiMessage.POWER_RESET)
        }
    )

    /** Asked before every change, so that an old screen can't change an app that was protected since. */
    private fun canModifyAppPower(app: AppDexInfo): Boolean {
        val settings = preferences.settings.value
        val current = catalog.state.value.apps.firstOrNull { it.packageName == app.packageName } ?: return false
        return connection.isConnected &&
            AppRules(settings.protectSensitiveApps, settings.compileMode).mayChangePower(current)
    }

    private fun change(app: AppDexInfo, what: String, command: suspend () -> Result<Unit>, onDone: () -> Unit) {
        if (!canModifyAppPower(app)) return
        viewModelScope.launch {
            command().onSuccess {
                log.add(what)
                onDone()
            }.onFailure { error ->
                log.add("Refused. $what")
                if (error is ChangeRefusedException) messages.showRefusal() else connection.checkAlive()
            }
        }
    }

    private fun update(app: AppDexInfo, isChosenHere: Boolean? = null, transform: (AppPowerInfo) -> AppPowerInfo) {
        _power.update { state ->
            val info = state.info?.takeIf { it.packageName == app.packageName } ?: return@update state
            state.copy(info = transform(info), isChosenHere = isChosenHere ?: state.isChosenHere)
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AppPowerViewModel(
                    repository = container.maintenanceRepository,
                    catalog = container.catalog,
                    connection = container.connection,
                    preferences = container.preferencesStore,
                    messages = container.messages,
                    log = container.activityLog
                )
            }
        }
    }
}
