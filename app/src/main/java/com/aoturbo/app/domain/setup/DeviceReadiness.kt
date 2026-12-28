package com.aoturbo.app.domain.setup

/** A switch in Android's settings. Newer Android versions can hide a value, so "unknown" is a real answer. */
enum class SwitchState { ON, OFF, UNKNOWN }

/** The three things that must be on before AOTurbo can connect to the phone it runs on. */
data class DeviceReadiness(
    val wifi: SwitchState = SwitchState.UNKNOWN,
    val developerOptions: SwitchState = SwitchState.UNKNOWN,
    val wirelessDebugging: SwitchState = SwitchState.UNKNOWN
)

/** What the person has to do next before AOTurbo can connect. */
enum class MissingPiece { WIFI, DEVELOPER_OPTIONS, WIRELESS_DEBUGGING, NOTHING, CANNOT_TELL }

/** The first switch that is off, in the order in which Android needs them. */
fun DeviceReadiness.missingPiece(): MissingPiece = when {
    wifi == SwitchState.OFF -> MissingPiece.WIFI
    wirelessDebugging == SwitchState.ON -> MissingPiece.NOTHING
    developerOptions == SwitchState.OFF -> MissingPiece.DEVELOPER_OPTIONS
    wirelessDebugging == SwitchState.OFF -> MissingPiece.WIRELESS_DEBUGGING
    else -> MissingPiece.CANNOT_TELL
}
