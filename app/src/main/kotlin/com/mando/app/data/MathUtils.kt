package com.mando.app.data

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sqrt

object MathUtils {
    fun clamp(value: Float, min: Float, max: Float): Float =
        value.coerceIn(min, max)

    fun applyDeadZone(value: Float, deadZone: Float): Float {
        val magnitude = abs(value)
        if (magnitude < deadZone) return 0f
        return (magnitude - deadZone) / (1 - deadZone) * sign(value)
    }

    fun applySensitivity(value: Float, sensitivity: Float): Float =
        sign(value) * abs(value).pow(1f / sensitivity)

    fun processStickValue(
        rawX: Float,
        rawY: Float,
        deadZone: Float,
        sensitivity: Float,
        invertY: Boolean,
    ): StickState {
        var x = clamp(rawX, -1f, 1f)
        var y = clamp(rawY, -1f, 1f)

        val magnitude = sqrt(x * x + y * y)
        if (magnitude > 1f) {
            x /= magnitude
            y /= magnitude
        }

        x = applyDeadZone(x, deadZone)
        y = applyDeadZone(y, deadZone)

        x = applySensitivity(x, sensitivity)
        y = applySensitivity(y, sensitivity)

        if (invertY) y = -y

        return StickState(x, y)
    }

    fun radiansToDegrees(radians: Float): Float = radians * (180f / Math.PI.toFloat())

    fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float =
        sqrt((x2 - x1).pow(2) + (y2 - y1).pow(2))

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
