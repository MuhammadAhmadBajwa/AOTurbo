package com.aoturbo.app.data.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.aoturbo.app.core.adb.PairingNotificationHelper
import com.aoturbo.app.core.adb.PairingOutcome
import com.aoturbo.app.core.device.DeviceReadinessMonitor
import com.aoturbo.app.data.connection.DeviceConnection
import com.aoturbo.app.domain.setup.GuideGoal
import com.aoturbo.app.domain.setup.PhoneMaker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** A visit to Android's settings that AOTurbo sent the person on. */
data class SetupGuide(
    val goal: GuideGoal,
    val maker: PhoneMaker,
    val isReached: Boolean = false
)

/**
 * Follows the person while they are in Android's settings. It watches the switch that the step is about,
 * tells the open activity to come back when it changed, and keeps a notification with the next step on
 * top of the settings page ([SetupGuideService]).
 *
 * It only reads settings. It never changes one, and it stops by itself after [TIME_LIMIT_MS].
 */
class SetupGuideCoordinator(
    private val appContext: Context,
    private val readiness: DeviceReadinessMonitor,
    private val connection: DeviceConnection,
    private val scope: CoroutineScope
) {
    private var watching: Job? = null

    private val _guide = MutableStateFlow<SetupGuide?>(null)
    val guide: StateFlow<SetupGuide?> = _guide.asStateFlow()

    private val _reached = MutableSharedFlow<GuideGoal>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    /** Sent once when a goal is reached. The activity answers by coming back to the front. */
    val reached: SharedFlow<GuideGoal> = _reached.asSharedFlow()

    fun start(goal: GuideGoal, maker: PhoneMaker) {
        stop()
        _guide.value = SetupGuide(goal, maker)
        if (goal == GuideGoal.PAIR) PairingNotificationHelper.startPairingHelper(appContext)
        startServiceSafely()

        watching = scope.launch {
            val isReached = withTimeoutOrNull(TIME_LIMIT_MS) {
                if (goal == GuideGoal.PAIR) waitForPairing() else waitForSwitch(goal)
            } ?: false
            if (!isReached) {
                stop()
                return@launch
            }
            if (goal == GuideGoal.PAIR) connection.onPaired()
            _guide.update { it?.copy(isReached = true) }
            _reached.emit(goal)
        }
    }

    /** Ends the visit and takes its notifications away. Called when the person is back in AOTurbo. */
    fun stop() {
        watching?.cancel()
        watching = null
        val ended = _guide.value ?: return
        _guide.value = null
        if (ended.goal == GuideGoal.PAIR) {
            PairingNotificationHelper.stopPairingHelper(appContext)
        }
        // The service ends itself when it sees that the guide is gone.
        SetupGuideService.dismissNotification(appContext)
    }

    /** True when the last code that was typed into the notification was not accepted. */
    val wasCodeRefused: Boolean get() = PairingNotificationHelper.outcome.value == PairingOutcome.REFUSED

    private suspend fun waitForPairing(): Boolean = PairingNotificationHelper.outcome
        .first { it == PairingOutcome.PAIRED || it == PairingOutcome.ENDED } == PairingOutcome.PAIRED

    /**
     * On a new network Android switches Wireless debugging on, off again, asks "Allow on this network?"
     * and then switches it on for good. Coming back at the first change would hide that question, so the
     * switch has to stay as it is for a moment.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun waitForSwitch(goal: GuideGoal): Boolean = readiness.changes
        .map(goal::isReached)
        .mapLatest { isReached ->
            if (isReached) delay(SETTLE_MS)
            isReached
        }
        .first { it }

    private fun startServiceSafely() {
        val intent = Intent(appContext, SetupGuideService::class.java)
        // The step also works without the service. Then the person comes back by hand.
        runCatching { ContextCompat.startForegroundService(appContext, intent) }
    }

    private companion object {
        const val SETTLE_MS = 1_000L
        const val TIME_LIMIT_MS = 10 * 60 * 1_000L
    }
}
