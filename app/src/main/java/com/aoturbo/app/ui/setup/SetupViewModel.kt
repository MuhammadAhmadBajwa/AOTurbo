package com.aoturbo.app.ui.setup

import android.os.Build
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aoturbo.app.core.device.DeviceReadinessMonitor
import com.aoturbo.app.data.connection.ConnectionResult
import com.aoturbo.app.data.connection.ConnectionState
import com.aoturbo.app.data.connection.DeviceConnection
import com.aoturbo.app.data.preferences.UserPreferencesStore
import com.aoturbo.app.data.service.BatchOptimizationCoordinator
import com.aoturbo.app.data.service.SetupGuideCoordinator
import com.aoturbo.app.di.AppContainer
import com.aoturbo.app.domain.setup.GuideGoal
import com.aoturbo.app.domain.setup.PhoneMaker
import com.aoturbo.app.domain.setup.SwitchState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SetupUiState(
    /** Null means that setup is not open and Home shows. */
    val step: SetupStep? = null,
    val maker: PhoneMaker = PhoneMaker.OTHER,
    val wifi: SwitchState = SwitchState.UNKNOWN,
    val wirelessDebugging: SwitchState = SwitchState.UNKNOWN,
    val news: SetupNews? = null,
    /** The person came back from Android's settings, and the switch is still off. */
    val isStillOff: Boolean = false,
    val areNotificationsOn: Boolean = true,
    val isBusy: Boolean = false,
    val problem: PairingInput.Problem? = null
)

/**
 * The first-time setup, connecting and disconnecting. It decides which page shows. Opening Android's
 * settings is up to the activity, which then tells this class when the person comes back.
 */
class SetupViewModel(
    private val connection: DeviceConnection,
    private val guide: SetupGuideCoordinator,
    private val readinessMonitor: DeviceReadinessMonitor,
    private val preferences: UserPreferencesStore,
    private val batchCoordinator: BatchOptimizationCoordinator,
    private val saved: SavedStateHandle
) : ViewModel() {
    private var attempt: Job? = null
    private var isInFront = false
    private var wirelessLastSeen = SwitchState.UNKNOWN
    private val isPaired: Boolean get() = preferences.settings.value.isPaired

    private val _ui = MutableStateFlow(
        SetupUiState(
            step = savedStep() ?: SetupFlow.firstStep(isPaired),
            maker = preferences.settings.value.phoneMaker ?: PhoneMaker.from(Build.MANUFACTURER, Build.BRAND)
        )
    )
    val ui: StateFlow<SetupUiState> = _ui.asStateFlow()

    init {
        readinessMonitor.changes
            .onEach { now ->
                _ui.update { state ->
                    val wifiCameBack = state.step == SetupStep.WIRELESS_DEBUGGING &&
                        state.wifi == SwitchState.OFF && now.wifi == SwitchState.ON
                    state.copy(
                        wifi = now.wifi,
                        wirelessDebugging = now.wirelessDebugging,
                        news = if (wifiCameBack) SetupNews.WIFI_CONNECTED else state.news
                    )
                }
                noticeWirelessDebugging(now.wirelessDebugging)
            }
            .launchIn(viewModelScope)

        // However the connection came about, setup is over once it stands.
        connection.state
            .filter { it == ConnectionState.CONNECTED }
            .onEach { show(null) }
            .launchIn(viewModelScope)

        connectOnStart()
    }

    /** With Wireless debugging on, a paired phone connects by itself. Without a pairing this just fails quietly. */
    private fun connectOnStart() {
        val isOn = readinessMonitor.read().wirelessDebugging == SwitchState.ON
        if (!isOn || connection.isConnected || pendingGoal != null) return
        attempt = viewModelScope.launch { connection.connect(quietly = !isPaired) }
    }

    /**
     * Someone who switches Wireless debugging on from the quick settings panel, or in the settings on
     * their own, doesn't have to press Connect as well. Only on Home, and only while AOTurbo is in front.
     */
    private fun noticeWirelessDebugging(now: SwitchState) {
        if (!isInFront) return
        val wentOn = wirelessLastSeen == SwitchState.OFF && now == SwitchState.ON
        wirelessLastSeen = now
        if (!wentOn || !isPaired || _ui.value.step != null || pendingGoal != null || connection.isConnected) return
        stopAttempt()
        attempt = viewModelScope.launch {
            // On a new network Android switches it off again and asks first.
            delay(SETTLE_MS)
            if (readinessMonitor.read().wirelessDebugging == SwitchState.ON) connection.connect()
        }
    }

    // Pages

    fun open(step: SetupStep) = show(step)

    fun start() {
        val next = SetupFlow.start(readinessMonitor.read())
        show(next.step, next.news)
    }

    fun skip() {
        val step = _ui.value.step ?: return
        follow(SetupFlow.skip(step, isPaired))
    }

    /** Returns false when there is no page to go back to, so that Android closes the app. */
    fun back(): Boolean {
        val step = _ui.value.step ?: return false
        stopAttempt()
        val previous = SetupFlow.back(step, isPaired)
        if (previous == null && step == SetupStep.WELCOME) return false
        show(previous)
        return true
    }

    fun choosePhoneMaker(maker: PhoneMaker) {
        preferences.setPhoneMaker(maker)
        _ui.update { it.copy(maker = maker) }
    }

    // Visits to Android's settings

    /** Call this right before the settings page opens. */
    fun onLeaveFor(goal: GuideGoal) {
        stopAttempt()
        pendingGoal = goal
        guide.start(goal, _ui.value.maker)
    }

    /** Called every time AOTurbo comes to the front, whether by itself, by the notification or by hand. */
    fun onReturned(areNotificationsOn: Boolean) {
        isInFront = true
        _ui.update { it.copy(areNotificationsOn = areNotificationsOn) }
        noticeWirelessDebugging(readinessMonitor.read().wirelessDebugging)
        val goal = pendingGoal ?: return
        pendingGoal = null
        val isReached = guide.guide.value?.isReached == true || goal.isReached(readinessMonitor.read())
        val wasCodeRefused = guide.wasCodeRefused
        guide.stop()

        follow(SetupFlow.afterVisit(goal, isReached, wasCodeRefused, isPaired))
    }

    fun onLeft() {
        isInFront = false
    }

    private fun follow(move: SetupMove) = when (move) {
        is SetupMove.GoTo -> show(move.step, move.news)
        SetupMove.StillOff -> _ui.update { it.copy(isStillOff = true, news = null) }
        SetupMove.Stay -> Unit
        SetupMove.Connect -> connect()
    }

    // Connecting

    /** Looks for Wireless debugging on this phone. During setup the last page says "You're all set". */
    fun connect() = tryTo(connectingStep = SetupStep.ALL_SET.takeIf { isInFirstSetup() }) { connection.connect() }

    fun cancelConnect() {
        stopAttempt()
        if (_ui.value.step == SetupStep.ALL_SET) show(SetupStep.PAIRING)
    }

    fun connectByPort(port: String) {
        if (hasProblem(PairingInput.problemIn(port))) return
        tryTo(connectingStep = null) { connection.connectByPort(port) }
    }

    fun pairInApp(code: String, port: String) {
        if (hasProblem(PairingInput.problemIn(code, port))) return
        tryTo(connectingStep = null) { connection.pair(port, code) }
    }

    /** Ends the connection first and then leads to the switch, because only the person can turn that off. */
    fun disconnect() {
        stopAttempt()
        batchCoordinator.cancelBatch()
        viewModelScope.launch { connection.disconnect() }
        show(SetupStep.DISCONNECTED)
    }

    fun closeDisconnected() = show(null)

    /** One attempt at a time. A result other than "connected" leads to the page that helps with it. */
    private fun tryTo(connectingStep: SetupStep?, action: suspend () -> ConnectionResult) {
        stopAttempt()
        val stepBefore = _ui.value.step
        if (connectingStep != null) show(connectingStep)
        _ui.update { it.copy(isBusy = true, problem = null) }
        attempt = viewModelScope.launch {
            val result = action()
            _ui.update { it.copy(isBusy = false) }
            when (result) {
                ConnectionResult.CONNECTED -> show(null)
                ConnectionResult.NOT_FOUND -> show(SetupStep.PORT_BY_HAND)
                ConnectionResult.CODE_REFUSED -> show(SetupStep.CODE_REFUSED)
                ConnectionResult.PORT_INVALID -> {
                    show(stepBefore)
                    _ui.update { it.copy(problem = PairingInput.Problem.PORT) }
                }
            }
        }
    }

    private fun stopAttempt() {
        attempt?.cancel()
        attempt = null
        _ui.update { it.copy(isBusy = false) }
    }

    private fun hasProblem(problem: PairingInput.Problem?): Boolean {
        _ui.update { it.copy(problem = problem) }
        return problem != null
    }

    private fun isInFirstSetup(): Boolean = _ui.value.step != null && _ui.value.step != SetupStep.PORT_BY_HAND &&
        _ui.value.step != SetupStep.DISCONNECTED

    private fun show(step: SetupStep?, news: SetupNews? = null) {
        saved[KEY_STEP] = step?.name
        _ui.update { it.copy(step = step, news = news, isStillOff = false, problem = null) }
    }

    // Kept across the death of the process, which small phones may stop while the settings are open.

    private fun savedStep(): SetupStep? =
        saved.get<String>(KEY_STEP)?.let { name -> SetupStep.entries.firstOrNull { it.name == name } }

    private var pendingGoal: GuideGoal?
        get() = saved.get<String>(KEY_GOAL)?.let { name -> GuideGoal.entries.firstOrNull { it.name == name } }
        set(value) {
            saved[KEY_GOAL] = value?.name
        }

    companion object {
        private const val SETTLE_MS = 1_000L
        private const val KEY_STEP = "setup_step"
        private const val KEY_GOAL = "setup_goal"

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SetupViewModel(
                    connection = container.connection,
                    guide = container.setupGuide,
                    readinessMonitor = container.readinessMonitor,
                    preferences = container.preferencesStore,
                    batchCoordinator = container.batchCoordinator,
                    saved = createSavedStateHandle()
                )
            }
        }
    }
}
