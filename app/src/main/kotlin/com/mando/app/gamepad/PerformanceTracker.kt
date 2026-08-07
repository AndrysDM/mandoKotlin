package com.mando.app.gamepad

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PerformanceTracker {
    private val bufferSize = 512
    private val times = FloatArray(bufferSize)
    private var head = 0
    private var used = 0

    var packetsPerSecond by mutableStateOf(0)
        private set

    private var job: Job? = null

    fun start(scope: CoroutineScope) {
        job = scope.launch {
            while (isActive) {
                val now = System.currentTimeMillis().toFloat()
                var count = 0
                for (i in 0 until used) {
                    if (now - times[i] <= 1000) count++
                }
                packetsPerSecond = count
                delay(500)
            }
        }
    }

    fun recordPacket() {
        times[head] = System.currentTimeMillis().toFloat()
        head = (head + 1) % bufferSize
        if (used < bufferSize) used++
    }

    fun stop() {
        job?.cancel()
        job = null
    }
}
