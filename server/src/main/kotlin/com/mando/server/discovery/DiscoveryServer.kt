package com.mando.server.discovery

import com.mando.server.net.LocalIp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.charset.StandardCharsets

class DiscoveryServer(private val port: Int, private val discoveryPort: Int) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var running = false
    private var socket: DatagramSocket? = null

    fun start() {
        running = true
        scope.launch {
            try {
                val s = DatagramSocket(discoveryPort, InetAddress.getByName("0.0.0.0"))
                s.reuseAddress = true
                socket = s
                println("[*] Discovery: UDP $discoveryPort")
                val buffer = ByteArray(2048)
                while (running && isActive) {
                    try {
                        val packet = DatagramPacket(buffer, buffer.size)
                        s.receive(packet)
                        handle(packet, s)
                    } catch (e: Exception) {
                        if (!running) break
                    }
                }
            } catch (e: Exception) {
                if (running) {
                    println("[!] Discovery server error: ${e.message}")
                }
            }
        }
    }

    private fun handle(packet: DatagramPacket, socket: DatagramSocket) {
        try {
            val data = String(packet.data, packet.offset, packet.length, StandardCharsets.UTF_8)
            val msg = Json.parseToJsonElement(data).jsonObject
            if (msg["type"]?.toString() == "\"MANDO_DISCOVER\"") {
                val response: JsonObject = buildJsonObject {
                    put("type", "MANDO_SERVER")
                    put("ip", LocalIp.getLocalIp())
                    put("port", port)
                }
                val bytes = response.toString().toByteArray(StandardCharsets.UTF_8)
                socket.send(DatagramPacket(bytes, bytes.size, packet.address, packet.port))
            }
        } catch (e: Exception) {
        }
    }

    fun stop() {
        running = false
        socket?.close()
        socket = null
        scope.cancel()
    }
}
