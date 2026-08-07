package com.mando.app.net

import com.mando.app.data.BinaryProtocol
import com.mando.app.data.Packet
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

interface WebSocketEvents {
    fun onConnected() {}
    fun onDisconnected() {}
    fun onPing(ms: Int) {}
    fun onError(error: String) {}
}

class WebSocketClient(
    private val scope: CoroutineScope,
    private val events: WebSocketEvents = object : WebSocketEvents {},
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .build()

    var connected by mutableStateOf(false)
        private set
    var connecting by mutableStateOf(false)
        private set
    var ping by mutableStateOf(0)
        private set
    var lastError by mutableStateOf("")
        private set

    private var ws: WebSocket? = null
    private var shouldReconnect = false
    private var pinCode = ""
    private var ip = ""
    private var port = 0
    private var reconnectJob: Job? = null
    private var sendLoopJob: Job? = null
    private var lastPingSent = 0L
    private val stateLock = Any()

    fun connect(ip: String, port: Int, pinCode: String?) {
        synchronized(stateLock) {
            reconnectJob?.cancel()
            ws?.close(1000, null)
            ws = null
            this.ip = ip
            this.port = port
            this.pinCode = pinCode ?: ""
            shouldReconnect = true
            connected = false
            connecting = true
            lastError = ""
        }
        openSocket()
    }

    private fun openSocket() {
        val url = "ws://$ip:$port/gamepad"
        val request = Request.Builder().url(url).build()
        try {
            ws = client.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    synchronized(stateLock) {
                        connecting = false
                        connected = true
                        lastError = ""
                    }
                    events.onConnected()
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    try {
                        val json = org.json.JSONObject(text)
                        if (json.optString("type") == "auth_challenge" && pinCode.isNotEmpty()) {
                            val hash = sha256Hex(json.optString("challenge") + pinCode).take(16)
                            webSocket.send(
                                "{\"type\":\"auth_response\",\"hash\":\"$hash\"}"
                            )
                        }
                    } catch (_: Exception) {
                    }
                }

                override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                    val data = bytes.toByteArray()
                    if (data.size == 1 && data[0] == 0x02.toByte()) {
                        val now = System.currentTimeMillis()
                        val ms = (now - lastPingSent).toInt()
                        ping = ms
                        events.onPing(ms)
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    android.util.Log.e("MandoWS", "onFailure: ${t.message}", t)
                    synchronized(stateLock) {
                        connecting = false
                        connected = false
                        lastError = "Cannot reach $ip:$port — check connection"
                    }
                    events.onError(lastError)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    android.util.Log.w("MandoWS", "onClosed code=$code reason=$reason")
                    handleClose(code, reason)
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    android.util.Log.w("MandoWS", "onClosing code=$code reason=$reason")
                    handleClose(code, reason)
                }
            })
        } catch (e: Exception) {
            synchronized(stateLock) {
                connecting = false
                connected = false
                lastError = "Failed to create WebSocket"
            }
            events.onError(lastError)
        }
    }

    private fun handleClose(code: Int, reason: String) {
        synchronized(stateLock) {
            connecting = false
            connected = false
            when (code) {
                4001 -> {
                    lastError = "Auth failed: ${reason.ifEmpty { "wrong PIN" }}"
                    shouldReconnect = false
                }
                4002, 1008 -> {
                    lastError = "Server full: ${reason.ifEmpty { "another client is connected" }}"
                    shouldReconnect = false
                }
                1006 -> lastError = "Server unreachable ($ip:$port) — check IP or start server"
                in 1001..1011 -> {
                    lastError = "Connection error (code $code): ${reason.ifEmpty { "unknown" }}"
                    shouldReconnect = false
                }
                else -> lastError = "Connection lost — server may be offline"
            }
        }
        events.onDisconnected()

        if (shouldReconnect) {
            val targetIp = ip
            val targetPort = port
            val targetPin = pinCode
            reconnectJob = scope.launch {
                delay(1000)
                if (isActive && shouldReconnect) {
                    connect(targetIp, targetPort, targetPin)
                }
            }
        }
    }

    fun disconnect() {
        synchronized(stateLock) {
            shouldReconnect = false
            reconnectJob?.cancel()
            ws?.close(1000, null)
            ws = null
            connected = false
            connecting = false
        }
    }

    fun clearError() {
        synchronized(stateLock) {
            lastError = ""
        }
    }

    fun sendPing() {
        val w = ws
        if (w == null || !connected) return
        lastPingSent = System.currentTimeMillis()
        try {
            w.send(byteArrayOf(0x01).toByteString())
        } catch (_: Exception) {
        }
    }

    fun sendPacket(packet: Packet, useBinary: Boolean) {
        val w = ws
        if (w == null || !connected) return
        try {
            if (useBinary) {
                w.send(BinaryProtocol.serializePacket(packet).toByteString())
            } else {
                w.send(serializeJson(packet))
            }
        } catch (_: Exception) {
        }
    }

    fun startSendLoop(
        getPacket: () -> Packet,
        useBinary: () -> Boolean,
        rate: () -> Int,
    ): () -> Unit {
        sendLoopJob?.cancel()
        sendLoopJob = scope.launch {
            val intervalMs = (1000 / rate().coerceAtLeast(1)).coerceAtLeast(10).toLong()
            while (isActive) {
                sendPacket(getPacket(), useBinary())
                delay(intervalMs)
            }
        }
        return { sendLoopJob?.cancel() }
    }

    private fun serializeJson(packet: Packet): String {
        val b = StringBuilder()
        b.append("{\"buttons\":{")
        val buttonNames = listOf(
            "a", "b", "x", "y", "lb", "rb", "back", "start", "guide",
            "dpad_up", "dpad_down", "dpad_left", "dpad_right",
        )
        val names = buttonNames
        val values = listOf(
            packet.buttons.a, packet.buttons.b, packet.buttons.x, packet.buttons.y,
            packet.buttons.lb, packet.buttons.rb, packet.buttons.back, packet.buttons.start,
            packet.buttons.guide, packet.buttons.dpad_up, packet.buttons.dpad_down,
            packet.buttons.dpad_left, packet.buttons.dpad_right,
        )
        for (i in names.indices) {
            if (i > 0) b.append(",")
            b.append("\"${names[i]}\":").append(values[i])
        }
        b.append("},\"leftStick\":{\"x\":").append(packet.leftStick.x)
            .append(",\"y\":").append(packet.leftStick.y).append("},")
            .append("\"rightStick\":{\"x\":").append(packet.rightStick.x)
            .append(",\"y\":").append(packet.rightStick.y).append("},")
            .append("\"lt\":").append(packet.lt)
            .append(",\"rt\":").append(packet.rt)
            .append("}")
        return b.toString()
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
