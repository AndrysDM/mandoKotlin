package com.mando.server

import com.mando.server.auth.AuthManager
import com.mando.server.config.ServerConfig
import com.mando.server.discovery.DiscoveryServer
import com.mando.server.websocket.GamepadWebSocketServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File

fun defaultConfigPath(): String =
    File(System.getProperty("user.dir"), "config.json").absolutePath

fun main(args: Array<String>) {
    val configPath = args.getOrNull(0) ?: defaultConfigPath()
    val config = ServerConfig.load(configPath)

    val pinCode = when {
        config.authEnabled && config.pinCode.isEmpty() -> {
            println("[!] Auth enabled in config but PIN is empty — auth disabled")
            ""
        }
        config.authEnabled -> config.pinCode
        else -> ""
    }

    val auth = AuthManager(pinCode)

    val wsServer = GamepadWebSocketServer(
        host = config.host,
        port = config.port,
        auth = auth,
        maxClients = config.maxClients,
        pingInterval = (config.pingInterval * 1000).toLong().coerceAtLeast(1000),
    )

    val discovery = if (config.discoveryEnabled) {
        DiscoveryServer(port = config.port, discoveryPort = config.discoveryPort)
    } else {
        null
    }

    println("=".repeat(50))
    println("  Mando Server v1.0")
    println("  Virtual Xbox 360 Gamepad Receiver")
    println("=".repeat(50))
    println("  WebSocket: ws://${config.host}:${config.port}/gamepad")
    println("  Max clients: ${config.maxClients}")
    if (auth.isEnabled) println("  Auth: PIN enabled") else println("  Auth: disabled")
    if (discovery != null) println("  Discovery: UDP ${config.discoveryPort}")
    println("=".repeat(50))
    println("  Press Ctrl+C to stop")
    println("=".repeat(50))

    runBlocking {
        try {
            if (discovery != null) {
                coroutineScope {
                    launch(Dispatchers.IO) { wsServer.start() }
                    launch { discovery.start() }
                }
            } else {
                wsServer.start()
            }
        } catch (e: CancellationException) {
        } finally {
            wsServer.stop()
            discovery?.stop()
            println("[*] Server stopped")
        }
    }
}
