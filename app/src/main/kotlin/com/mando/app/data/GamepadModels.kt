package com.mando.app.data

data class GamepadButtons(
    val a: Boolean = false,
    val b: Boolean = false,
    val x: Boolean = false,
    val y: Boolean = false,
    val lb: Boolean = false,
    val rb: Boolean = false,
    val back: Boolean = false,
    val start: Boolean = false,
    val guide: Boolean = false,
    val dpad_up: Boolean = false,
    val dpad_down: Boolean = false,
    val dpad_left: Boolean = false,
    val dpad_right: Boolean = false,
)

data class StickState(val x: Float = 0f, val y: Float = 0f)

data class GamepadState(
    val buttons: GamepadButtons = GamepadButtons(),
    val leftStick: StickState = StickState(),
    val rightStick: StickState = StickState(),
    val lt: Float = 0f,
    val rt: Float = 0f,
)

typealias Packet = GamepadState

data class StickConfig(
    val deadZone: Float = 0.1f,
    val radius: Float = 60f,
    val sensitivity: Float = 1.0f,
    val invertY: Boolean = false,
)

data class AppSettings(
    val serverIp: String = "",
    val serverPort: Int = 8080,
    val stickLeft: StickConfig = StickConfig(),
    val stickRight: StickConfig = StickConfig(),
    val sendRate: Int = 60,
    val useBinary: Boolean = true,
    val enableVibration: Boolean = true,
    val discoveryEnabled: Boolean = true,
    val pinCode: String = "",
)

data class ConnectionInfo(
    val connected: Boolean = false,
    val ping: Int = 0,
    val lastPingTime: Long = 0,
)

val BUTTON_NAMES = listOf(
    "a", "b", "x", "y",
    "lb", "rb",
    "back", "start", "guide",
    "dpad_up", "dpad_down", "dpad_left", "dpad_right",
)
