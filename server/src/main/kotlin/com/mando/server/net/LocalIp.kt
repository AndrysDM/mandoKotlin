package com.mando.server.net

import java.net.DatagramSocket
import java.net.InetAddress
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.SocketException

object LocalIp {
    fun isPrivate(ip: String): Boolean {
        val parts = ip.split(".")
        if (parts.size != 4) return false
        val a = parts[0].toIntOrNull() ?: return false
        val b = parts[1].toIntOrNull() ?: return false
        return a == 10 || (a == 172 && b in 16..31) || a == 192
    }

    fun getLocalIp(): String {
        val candidates = mutableListOf<String>()

        try {
            for (iface in NetworkInterface.getNetworkInterfaces()) {
                for (addr in iface.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        candidates.add(addr.hostAddress)
                    }
                }
            }
        } catch (e: SocketException) {
        }

        if (candidates.isEmpty()) {
            try {
                DatagramSocket().use { s ->
                    s.connect(InetAddress.getByName("8.8.8.8"), 80)
                    candidates.add(s.localAddress.hostAddress)
                }
            } catch (e: Exception) {
            }
        }

        val private = candidates.filter { isPrivate(it) }
        if (private.isNotEmpty()) return private[0]
        if (candidates.isNotEmpty()) return candidates[0]
        return "127.0.0.1"
    }
}
