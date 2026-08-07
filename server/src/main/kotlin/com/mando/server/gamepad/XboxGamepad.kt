package com.mando.server.gamepad

import kotlin.math.roundToInt
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

class XboxGamepad {
    private val vigem: ViGEmClient
    private val client: com.sun.jna.Pointer
    private val target: com.sun.jna.Pointer
    private val report = ViGEmClient.XUSBReport.ByValue()
    private val lock = ReentrantLock()

    init {
        try {
            vigem = ViGEmClient.load()
        } catch (e: Throwable) {
            throw IllegalStateException(
                "Unable to load ViGEmClient.dll. " +
                    "Ensure the DLL is bundled in resources (see README)."
            )
        }

        client = vigem.vigem_alloc()
        val err = vigem.vigem_connect(client)
        if (err != ViGEmClient.VIGEM_ERROR_NONE) {
            vigem.vigem_free(client)
            throw IllegalStateException(
                "vigem_connect failed (0x%08X). Is the ViGEmBus driver installed?".format(err)
            )
        }

        target = vigem.vigem_target_x360_alloc()
        val addErr = vigem.vigem_target_add(client, target)
        if (addErr != ViGEmClient.VIGEM_ERROR_NONE) {
            vigem.vigem_target_free(target)
            vigem.vigem_disconnect(client)
            vigem.vigem_free(client)
            throw IllegalStateException(
                "vigem_target_add failed (0x%08X). Is the ViGEmBus driver installed?".format(addErr)
            )
        }
    }

    private val buttonMap: Map<String, Int> = mapOf(
        "a" to 0x1000,
        "b" to 0x2000,
        "x" to 0x4000,
        "y" to 0x8000,
        "lb" to 0x0100,
        "rb" to 0x0200,
        "back" to 0x0020,
        "start" to 0x0010,
        "guide" to 0x0400,
        "dpad_up" to 0x0001,
        "dpad_down" to 0x0002,
        "dpad_left" to 0x0004,
        "dpad_right" to 0x0008,
    )

    fun setButton(name: String, pressed: Boolean) {
        val bit = buttonMap[name] ?: return
        lock.withLock {
            var buttons = report.wButtons.toInt() and 0xFFFF
            buttons = if (pressed) buttons or bit else buttons and bit.inv()
            report.wButtons = buttons.toShort()
        }
    }

    fun setLeftStick(x: Float, y: Float) {
        lock.withLock {
            report.sThumbLX = (x.coerceIn(-1f, 1f) * 32767).roundToInt().toShort()
            report.sThumbLY = (y.coerceIn(-1f, 1f) * 32767).roundToInt().toShort()
        }
    }

    fun setRightStick(x: Float, y: Float) {
        lock.withLock {
            report.sThumbRX = (x.coerceIn(-1f, 1f) * 32767).roundToInt().toShort()
            report.sThumbRY = (y.coerceIn(-1f, 1f) * 32767).roundToInt().toShort()
        }
    }

    fun setTrigger(trigger: String, value: Float) {
        lock.withLock {
            val byte = (value.coerceIn(0f, 1f) * 255).roundToInt().toByte()
            if (trigger == "lt") report.bLeftTrigger = byte
            else if (trigger == "rt") report.bRightTrigger = byte
        }
    }

    fun apply() {
        lock.withLock {
            vigem.vigem_target_x360_update(client, target, report)
        }
    }

    fun reset() {
        lock.withLock {
            report.wButtons = 0
            report.bLeftTrigger = 0
            report.bRightTrigger = 0
            report.sThumbLX = 0
            report.sThumbLY = 0
            report.sThumbRX = 0
            report.sThumbRY = 0
            vigem.vigem_target_x360_update(client, target, report)
        }
    }

    fun destroy() {
        try { vigem.vigem_target_remove(client, target) } catch (_: Exception) {}
        try { vigem.vigem_target_free(target) } catch (_: Exception) {}
        try { vigem.vigem_disconnect(client) } catch (_: Exception) {}
        try { vigem.vigem_free(client) } catch (_: Exception) {}
    }
}
