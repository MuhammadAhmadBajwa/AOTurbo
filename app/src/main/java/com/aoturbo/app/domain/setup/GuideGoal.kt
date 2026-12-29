package com.aoturbo.app.domain.setup

/** What the person left AOTurbo for. While they are in Android's settings, AOTurbo waits for this to happen. */
enum class GuideGoal {
    /** Setup step 1: tap the build number until Developer options shows. */
    SHOW_DEVELOPER_OPTIONS,

    /** Setup step 2: switch on Wireless debugging and allow it on this network. */
    TURN_ON_WIRELESS_DEBUGGING,

    /** Setup step 3: get the code from Android and type it into AOTurbo's notification. */
    PAIR,

    /** A paired phone comes back: switch Wireless debugging on again. */
    TURN_ON_AGAIN,

    /** The person is done: switch Wireless debugging off. */
    TURN_OFF;

    /**
     * True when the switches show that this goal is reached.
     * Pairing cannot be read from a switch. It is reported by the pairing itself.
     */
    fun isReached(readiness: DeviceReadiness): Boolean = when (this) {
        SHOW_DEVELOPER_OPTIONS -> readiness.developerOptions == SwitchState.ON
        TURN_ON_WIRELESS_DEBUGGING, TURN_ON_AGAIN -> readiness.wirelessDebugging == SwitchState.ON
        TURN_OFF -> readiness.wirelessDebugging == SwitchState.OFF
        PAIR -> false
    }
}
