package com.mando.app.net

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.NetworkInterface

class Discovery(
    private val scope: CoroutineScope,
    private val port: Int = 8080,
) {
    private val discoveryPort = 45678
    private var job: Job? = null
    private var socket: DatagramSocket? = null

    fun getDeviceIp(): String? {
        return try {
            for (iface in NetworkInterface.getNetworkInterfaces()) {
                for (addr in iface.inetAddresses) {
                    if (addr is java.net.Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress
                        if (ip != "0.0.0.0") return ip
                    }
                }
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    fun startDiscovery(
        onServerFound: (ip: String, port: Int) -> Unit,
        onError: (String) -> Unit,
        onComplete: () -> Unit,
    ): () -> Unit {
        job = scope.launch(Dispatchers.IO) {
            try {
                val deviceIp = getDeviceIp()
                val prefix = if (deviceIp != null) {
                    deviceIp.split(".").subList(0, 3).joinToString(".")
                } else null

                val broadcastAddr = InetAddress.getByName("255.255.255.255")
                val targets = mutableListOf(broadcastAddr)
                if (prefix != null) {
                    targets.add(InetAddress.getByName("$prefix.255"))
                }

                val msg = JSONObject().apply {
                    put("type", "MANDO_DISCOVER")
                }.toString().toByteArray(Charsets.UTF_8)

                var found = false
                val s = DatagramSocket()
                s.broadcast = true
                s.soTimeout = 2000
                socket = s

                val attempts = 3
                for (attempt in 1..attempts) {
                    if (found || !isActive) break

                    for (target in targets) {
                        if (found || !isActive) break
                        try {
                            s.send(DatagramPacket(msg, msg.size, target, discoveryPort))
                        } catch (_: Exception) {}
                    }

                    val buf = ByteArray(1024)
                    val deadline = System.currentTimeMillis() + 2000
                    while (isActive && !found && System.currentTimeMillis() < deadline) {
                        try {
                            val recv = DatagramPacket(buf, buf.size)
                            s.receive(recv)
                            val text = String(recv.data, recv.offset, recv.length, Charsets.UTF_8)
                            val json = JSONObject(text)
                            if (json.optString("type") == "MANDO_SERVER") {
                                val ip = json.optString("ip")
                                val srvPort = json.optInt("port", 8080)
                                if (ip.isNotEmpty()) {
                                    found = true
                                    onServerFound(ip, srvPort)
                                }
                            }
                        } catch (_: java.net.SocketTimeoutException) {
                        } catch (_: Exception) {}
                    }

                    if (!found && attempt < attempts) {
                        delay(500)
                    }
                }

                s.close()
                socket = null

                if (!found && isActive) {
                    onComplete()
                }
            } catch (e: Exception) {
                if (isActive) {
                    onError(e.message ?: "Discovery failed")
                }
            }
        }

        return {
            job?.cancel()
            try { socket?.close() } catch (_: Exception) {}
            socket = null
        }
    }

    fun stop() {
        job?.cancel()
        try { socket?.close() } catch (_: Exception) {}
        socket = null
    }
}
