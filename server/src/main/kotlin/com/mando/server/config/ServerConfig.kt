package com.mando.server.config

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class ServerConfig(
    val host: String = "0.0.0.0",
    val port: Int = 8080,
    val discoveryPort: Int = 45678,
    val discoveryEnabled: Boolean = true,
    val pingInterval: Double = 2.0,
    val authEnabled: Boolean = false,
    val pinCode: String = "",
    val maxClients: Int = 1,
) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun load(path: String? = null): ServerConfig {
            var config = ServerConfig()

            System.getenv("MANDO_HOST")?.let { config = config.copy(host = it) }
            System.getenv("MANDO_PORT")?.let { config = config.copy(port = it.toInt()) }
            System.getenv("MANDO_DISCOVERY")?.let {
                config = config.copy(discoveryEnabled = it == "1")
            }
            System.getenv("MANDO_PIN")?.let {
                config = config.copy(pinCode = it)
                config = config.copy(authEnabled = it.isNotEmpty())
            }

            if (path != null) {
                val file = File(path)
                if (file.exists()) {
                    val loaded = json.decodeFromString<ServerConfig>(file.readText())
                    config = config.copy(
                        host = loaded.host,
                        port = loaded.port,
                        discoveryPort = loaded.discoveryPort,
                        discoveryEnabled = loaded.discoveryEnabled,
                        pingInterval = loaded.pingInterval,
                        authEnabled = loaded.authEnabled,
                        pinCode = loaded.pinCode,
                        maxClients = loaded.maxClients,
                    )
                }
            }

            validate(config)
            return config
        }

        private fun validate(config: ServerConfig) {
            val errors = mutableListOf<String>()
            if (config.port !in 1..65535) errors += "port must be in range 1-65535 (got ${config.port})"
            if (config.discoveryPort !in 1..65535) errors += "discovery_port must be in range 1-65535 (got ${config.discoveryPort})"
            if (config.pingInterval <= 0) errors += "ping_interval must be > 0 (got ${config.pingInterval})"
            if (config.maxClients < 1) errors += "max_clients must be >= 1 (got ${config.maxClients})"
            if (errors.isNotEmpty()) {
                throw IllegalArgumentException("Invalid config:\n  - " + errors.joinToString("\n  - "))
            }
        }
    }
}
