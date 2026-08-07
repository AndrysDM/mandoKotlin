package com.mando.app.gamepad

import com.mando.app.data.GamepadButtons
import com.mando.app.data.GamepadState
import com.mando.app.data.MathUtils
import com.mando.app.data.Packet
import com.mando.app.data.StickConfig
import com.mando.app.data.StickState

class GamepadController {
    private var state = GamepadState()
    var leftStickConfig = StickConfig()
    var rightStickConfig = StickConfig()

    fun getPacket(): Packet = state

    fun setButton(name: String, pressed: Boolean) {
        val buttons = state.buttons
        state = state.copy(buttons = when (name) {
            "a" -> buttons.copy(a = pressed)
            "b" -> buttons.copy(b = pressed)
            "x" -> buttons.copy(x = pressed)
            "y" -> buttons.copy(y = pressed)
            "lb" -> buttons.copy(lb = pressed)
            "rb" -> buttons.copy(rb = pressed)
            "back" -> buttons.copy(back = pressed)
            "start" -> buttons.copy(start = pressed)
            "guide" -> buttons.copy(guide = pressed)
            "dpad_up" -> buttons.copy(dpad_up = pressed)
            "dpad_down" -> buttons.copy(dpad_down = pressed)
            "dpad_left" -> buttons.copy(dpad_left = pressed)
            "dpad_right" -> buttons.copy(dpad_right = pressed)
            else -> buttons
        })
    }

    fun setLeftStick(rawX: Float, rawY: Float) {
        val cfg = leftStickConfig
        state = state.copy(
            leftStick = MathUtils.processStickValue(rawX, rawY, cfg.deadZone, cfg.sensitivity, cfg.invertY)
        )
    }

    fun setRightStick(rawX: Float, rawY: Float) {
        val cfg = rightStickConfig
        state = state.copy(
            rightStick = MathUtils.processStickValue(rawX, rawY, cfg.deadZone, cfg.sensitivity, cfg.invertY)
        )
    }

    fun setLT(value: Float) {
        state = state.copy(lt = value.coerceIn(0f, 1f))
    }

    fun setRT(value: Float) {
        state = state.copy(rt = value.coerceIn(0f, 1f))
    }

    fun resetState() {
        state = GamepadState()
    }
}
