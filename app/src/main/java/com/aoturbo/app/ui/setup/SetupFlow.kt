package com.aoturbo.app.ui.setup

import com.aoturbo.app.domain.setup.DeviceReadiness
import com.aoturbo.app.domain.setup.GuideGoal
import com.aoturbo.app.domain.setup.SwitchState

/** The pages of the first-time setup, and the two pages of a later visit that look the same. */
enum class SetupStep {
    WELCOME,
    PLAN,

    /** Step 1. */
    DEVELOPER_OPTIONS,

    /** Step 2. Without Wi-Fi the page asks for that first. */
    WIRELESS_DEBUGGING,

    /** Step 3, with the code typed into AOTurbo's notification. */
    PAIRING,

    /** Step 3 for people who switched notifications off, or who prefer to type in the app. */
    PAIR_IN_APP,
    CODE_REFUSED,

    /** The phone is paired and AOTurbo connects for the first time. */
    ALL_SET,

    /** The search found nothing, so the person types the port. */
    PORT_BY_HAND,

    /** After Disconnect. */
    DISCONNECTED
}

/** The step before that was just finished, said at the top of the next one. */
enum class SetupNews { DEVELOPER_OPTIONS_ON, WIFI_CONNECTED, WIRELESS_DEBUGGING_ON }

/** What happens next, after a visit to Android's settings or a press on a button. */
sealed interface SetupMove {
    data class GoTo(val step: SetupStep, val news: SetupNews? = null) : SetupMove

    /** Nothing changed in Android's settings. The same page says what may have gone wrong. */
    data object StillOff : SetupMove
    data object Stay : SetupMove
    data object Connect : SetupMove
}

/** Every path through setup. Pure Kotlin, so that each one has a test. */
object SetupFlow {

    fun firstStep(isPaired: Boolean): SetupStep? = if (isPaired) null else SetupStep.WELCOME

    /** "Start step 1" jumps over what this phone already has. */
    fun start(readiness: DeviceReadiness): SetupMove.GoTo = when {
        readiness.wirelessDebugging == SwitchState.ON ->
            SetupMove.GoTo(SetupStep.PAIRING, SetupNews.WIRELESS_DEBUGGING_ON)
        readiness.developerOptions == SwitchState.ON ->
            SetupMove.GoTo(SetupStep.WIRELESS_DEBUGGING, SetupNews.DEVELOPER_OPTIONS_ON)
        else -> SetupMove.GoTo(SetupStep.DEVELOPER_OPTIONS)
    }

    /** "I've already done this", or "Go on anyway". */
    fun skip(step: SetupStep, isPaired: Boolean): SetupMove = when (step) {
        SetupStep.DEVELOPER_OPTIONS -> SetupMove.GoTo(SetupStep.WIRELESS_DEBUGGING)
        SetupStep.WIRELESS_DEBUGGING -> if (isPaired) SetupMove.Connect else SetupMove.GoTo(SetupStep.PAIRING)
        SetupStep.PAIRING -> SetupMove.Connect
        else -> SetupMove.Stay
    }

    /** Null leads to Home, or out of the app when there is no Home yet. */
    fun back(step: SetupStep, isPaired: Boolean): SetupStep? = when (step) {
        SetupStep.WELCOME, SetupStep.DISCONNECTED -> null
        SetupStep.PLAN -> SetupStep.WELCOME
        SetupStep.DEVELOPER_OPTIONS -> if (isPaired) null else SetupStep.PLAN
        SetupStep.WIRELESS_DEBUGGING -> SetupStep.DEVELOPER_OPTIONS
        SetupStep.PAIRING, SetupStep.CODE_REFUSED -> if (isPaired) null else SetupStep.WIRELESS_DEBUGGING
        SetupStep.PAIR_IN_APP, SetupStep.ALL_SET -> SetupStep.PAIRING
        SetupStep.PORT_BY_HAND -> if (isPaired) null else SetupStep.PAIRING
    }

    /** [isPaired] is true for someone who comes back and only has to find the switches again. */
    fun afterVisit(
        goal: GuideGoal,
        isReached: Boolean,
        wasCodeRefused: Boolean,
        isPaired: Boolean
    ): SetupMove = when (goal) {
        GuideGoal.SHOW_DEVELOPER_OPTIONS ->
            if (isReached) SetupMove.GoTo(SetupStep.WIRELESS_DEBUGGING, SetupNews.DEVELOPER_OPTIONS_ON)
            else SetupMove.StillOff
        GuideGoal.TURN_ON_WIRELESS_DEBUGGING -> when {
            !isReached -> SetupMove.StillOff
            isPaired -> SetupMove.Connect
            else -> SetupMove.GoTo(SetupStep.PAIRING, SetupNews.WIRELESS_DEBUGGING_ON)
        }
        GuideGoal.PAIR -> when {
            isReached -> SetupMove.Connect
            wasCodeRefused -> SetupMove.GoTo(SetupStep.CODE_REFUSED)
            else -> SetupMove.Stay
        }
        GuideGoal.TURN_ON_AGAIN -> if (isReached) SetupMove.Connect else SetupMove.Stay
        GuideGoal.TURN_OFF -> SetupMove.Stay
    }
}

/** Checks what the person typed before anything is sent to the phone. */
object PairingInput {
    const val CODE_LENGTH = 6
    const val PORT_LENGTH = 5

    enum class Problem { CODE, PORT }

    fun problemIn(code: String, port: String): Problem? = when {
        code.length != CODE_LENGTH || !code.all(Char::isAsciiDigit) -> Problem.CODE
        else -> problemIn(port)
    }

    fun problemIn(port: String): Problem? {
        val isPort = port.length in 4..PORT_LENGTH && port.all(Char::isAsciiDigit) && port.toInt() in 1_024..65_535
        return if (isPort) null else Problem.PORT
    }
}

private fun Char.isAsciiDigit(): Boolean = this in '0'..'9'
