package com.mando.server.websocket

import com.mando.server.auth.AuthManager
import com.mando.server.gamepad.XboxGamepad
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.routing.routing
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readBytes
import io.ktor.websocket.readText
import io.ktor.websocket.send
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap

class GamepadWebSocketServer(
    private val host: String,
    private val port: Int,
    private val auth: AuthManager,
    private val maxClients: Int,
    private val pingInterval: Long,
) {
    private val gamepad = XboxGamepad()
    private val clients = ConcurrentHashMap.newKeySet<String>()
    private val clientCounter = java.util.concurrent.atomic.AtomicLong(0)
    private var server: EmbeddedServer<*, *>? = null

    private fun Application.module() {
        install(WebSockets) {
            pingPeriodMillis = pingInterval
            timeoutMillis = (pingInterval * 3).toLong().coerceAtLeast(10000)
        }
        routing {
            webSocket("/gamepad") {
                handleClient()
            }
        }
    }

    private suspend fun DefaultWebSocketServerSession.handleClient() {
        val clientId = "client-${clientCounter.incrementAndGet()}"

        if (clients.size >= maxClients) {
            close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Server full"))
            return
        }

        if (auth.isEnabled) {
            val challenge = auth.createChallenge(clientId)
            val authMsg = buildJsonObject {
                put("type", "auth_challenge")
                put("challenge", challenge)
            }.toString()
            send(Frame.Text(authMsg))

            try {
                val response = incoming.receive() as? Frame.Text
                    ?: run {
                        close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Invalid auth response"))
                        return
                    }
                val data = Json.parseToJsonElement(response.readText()).jsonObject
                if (data["type"]?.jsonPrimitive?.content != "auth_response") {
                    close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Invalid auth response"))
                    return
                }
                val hash = data["hash"]?.jsonPrimitive?.content ?: ""
                if (!auth.verify(clientId, hash)) {
                    close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Authentication failed"))
                    return
                }
            } catch (e: Exception) {
                close(CloseReason(CloseReason.Codes.VIOLATED_POLICY, "Authentication timeout"))
                return
            }
        }

        clients.add(clientId)
        println("[+] Client connected: $clientId")
        println("    Active clients: ${clients.size}")

        try {
            println("[$clientId] Entering receive loop")
            for (frame in incoming) {
                when (frame) {
                    is Frame.Binary -> {
                        val bytes = frame.readBytes()
                        if (bytes.size == 1 && bytes[0] == 0x01.toByte()) {
                            send(Frame.Binary(true, ByteBuffer.wrap(byteArrayOf(0x02))))
                        } else {
                            processBinary(bytes)
                        }
                    }
                    is Frame.Text -> {
                        try {
                            val json = Json.parseToJsonElement(frame.readText()).jsonObject
                            processJson(json)
                        } catch (e: Exception) {
                            println("[$clientId] JSON parse error: ${e.message}")
                        }
                    }
                    is Frame.Close -> {
                        println("[$clientId] Received close frame")
                    }
                    else -> {
                        println("[$clientId] Received other frame type: ${frame::class.simpleName}")
                    }
                }
            }
            println("[$clientId] Receive loop ended normally (incoming channel closed)")
        } catch (e: Exception) {
            println("[$clientId] Exception in receive loop: ${e::class.simpleName}: ${e.message}")
        } finally {
            clients.remove(clientId)
            auth.cleanup(clientId)
            println("[-] Client disconnected: $clientId")
            println("    Active clients: ${clients.size}")
            if (clients.isEmpty()) {
                gamepad.reset()
            }
        }
    }

    private fun processJson(data: JsonObject) {
        val buttons = data["buttons"]?.jsonObject
        if (buttons != null) {
            for ((name, pressed) in buttons) {
                val value = pressed.jsonPrimitive.booleanOrNull
                if (value != null) {
                    gamepad.setButton(name, value)
                }
            }
        }

        val leftStick = data["leftStick"]?.jsonObject
        if (leftStick != null) {
            val x = leftStick["x"]?.jsonPrimitive?.floatOrNull ?: 0f
            val y = leftStick["y"]?.jsonPrimitive?.floatOrNull ?: 0f
            gamepad.setLeftStick(x, y)
        }

        val rightStick = data["rightStick"]?.jsonObject
        if (rightStick != null) {
            val x = rightStick["x"]?.jsonPrimitive?.floatOrNull ?: 0f
            val y = rightStick["y"]?.jsonPrimitive?.floatOrNull ?: 0f
            gamepad.setRightStick(x, y)
        }

        data["lt"]?.jsonPrimitive?.floatOrNull?.let { gamepad.setTrigger("lt", it) }
        data["rt"]?.jsonPrimitive?.floatOrNull?.let { gamepad.setTrigger("rt", it) }

        gamepad.apply()
    }

    private fun processBinary(data: ByteArray) {
        if (data.size < 12) return

        val buttons = intArrayOf(data[0].toInt() and 0xFF, data[1].toInt() and 0xFF)
        val names = arrayOf(
            "a", "b", "x", "y", "lb", "rb", "back", "start",
            "guide", "dpad_up", "dpad_down", "dpad_left", "dpad_right",
        )
        for (i in names.indices) {
            gamepad.setButton(names[i], (buttons[i / 8] and (1 shl (i % 8))) != 0)
        }

        val lx = int16(data, 2) / 32767f
        val ly = int16(data, 4) / 32767f
        val rx = int16(data, 6) / 32767f
        val ry = int16(data, 8) / 32767f
        gamepad.setLeftStick(lx, ly)
        gamepad.setRightStick(rx, ry)

        val lt = (data[10].toInt() and 0xFF) / 255f
        val rt = (data[11].toInt() and 0xFF) / 255f
        gamepad.setTrigger("lt", lt)
        gamepad.setTrigger("rt", rt)

        gamepad.apply()
    }

    private fun int16(data: ByteArray, offset: Int): Short {
        return ByteBuffer.wrap(data, offset, 2).order(ByteOrder.LITTLE_ENDIAN).short
    }

    suspend fun start() {
        server = embeddedServer(Netty, port = port, host = host) { module() }
        println("[*] WebSocket server listening on $host:$port")
        server?.start(wait = true)
    }

    suspend fun stop() {
        server?.stop(gracePeriodMillis = 500, timeoutMillis = 1000)
        gamepad.reset()
        gamepad.destroy()
    }
}
