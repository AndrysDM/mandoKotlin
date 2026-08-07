package com.mando.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.mando.app.data.AppSettings
import com.mando.app.data.Colors
import com.mando.app.data.StickConfig
import com.mando.app.gamepad.GamepadController
import com.mando.app.gamepad.PerformanceTracker
import com.mando.app.net.Discovery
import com.mando.app.net.WebSocketClient
import com.mando.app.settings.SettingsRepository
import com.mando.app.ui.components.GamepadCallbacks
import com.mando.app.ui.components.GamepadLayout
import com.mando.app.ui.screens.ConnectionScreen
import com.mando.app.ui.screens.SettingsScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            androidx.compose.material3.MaterialTheme {
                MandoApp()
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun MandoApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    val settingsRepo = remember { SettingsRepository(context.applicationContext) }
    val gamepad = remember { GamepadController() }
    val perf = remember { PerformanceTracker() }
    val discovery = remember { Discovery(scope) }

    var settings by remember { mutableStateOf(AppSettings()) }
    var settingsLoaded by remember { mutableStateOf(false) }

    val ws = remember {
        WebSocketClient(scope, object : com.mando.app.net.WebSocketEvents {})
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        settingsRepo.settings.collectLatest {
            settings = it
            settingsLoaded = true
            gamepad.leftStickConfig = it.stickLeft
            gamepad.rightStickConfig = it.stickRight
            perf.start(scope)
        }
    }

    var showConnection by remember { mutableStateOf(true) }
    var showSettings by remember { mutableStateOf(false) }

    // Send loop while connected: start on connect, cancel automatically on disconnect
    androidx.compose.runtime.LaunchedEffect(ws.connected) {
        if (ws.connected) {
            val stop = ws.startSendLoop(
                {
                    perf.recordPacket()
                    gamepad.getPacket()
                },
                { settings.useBinary },
                { settings.sendRate },
            )
            val pingJob = launch {
                while (true) {
                    ws.sendPing()
                    delay(2000)
                }
            }
            try {
                delay(Long.MAX_VALUE)
            } finally {
                stop()
                pingJob.cancel()
            }
        } else {
            gamepad.resetState()
        }
    }

    androidx.compose.runtime.LaunchedEffect(settingsLoaded) {
        if (settingsLoaded && settings.serverIp.isNotEmpty() && !showConnection) {
            ws.connect(settings.serverIp, settings.serverPort, settings.pinCode)
        }
    }

    androidx.compose.runtime.LaunchedEffect(ws.connected, showConnection) {
        if (ws.connected && showConnection) {
            showConnection = false
        }
    }

    if (!settingsLoaded) {
        androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize().background(Color(Colors.background)))
        return
    }

    val callbacks = object : GamepadCallbacks {
        override fun onLeftStick(x: Float, y: Float) = gamepad.setLeftStick(x, y)
        override fun onRightStick(x: Float, y: Float) = gamepad.setRightStick(x, y)
        override fun onButton(name: String, pressed: Boolean) = gamepad.setButton(name, pressed)
        override fun onDPad(up: Boolean, down: Boolean, left: Boolean, right: Boolean) {
            gamepad.setButton("dpad_up", up)
            gamepad.setButton("dpad_down", down)
            gamepad.setButton("dpad_left", left)
            gamepad.setButton("dpad_right", right)
        }
        override fun onLT(value: Float) = gamepad.setLT(value)
        override fun onRT(value: Float) = gamepad.setRT(value)
    }

    if (showConnection) {
        ConnectionScreen(
            initialIp = settings.serverIp,
            initialPort = settings.serverPort,
            initialPin = settings.pinCode,
            connected = ws.connected,
            connecting = ws.connecting,
            lastError = ws.lastError,
            onClearError = { ws.clearError() },
            discoveryEnabled = settings.discoveryEnabled,
            onToggleDiscovery = { on ->
                settings = settings.copy(discoveryEnabled = on)
                scope.launch { settingsRepo.updateSettings(settings) }
            },
            onConnect = { ip, port, pin ->
                settings = settings.copy(serverIp = ip, serverPort = port, pinCode = pin ?: settings.pinCode)
                scope.launch { settingsRepo.updateSettings(settings) }
                ws.connect(ip, port, pin ?: settings.pinCode)
            },
            onStopDiscovery = { },
            onStartDiscovery = { onFound, onError, onComplete ->
                discovery.startDiscovery(onFound, onError, onComplete)
            },
        )
    } else if (showSettings) {
        SettingsScreen(
            settings = settings,
            onUpdateSettings = { next ->
                settings = next
                scope.launch { settingsRepo.updateSettings(next) }
                gamepad.leftStickConfig = next.stickLeft
                gamepad.rightStickConfig = next.stickRight
            },
            onUpdateStickConfig = { stick, isLeft ->
                val next = if (isLeft) settings.copy(stickLeft = stick) else settings.copy(stickRight = stick)
                settings = next
                scope.launch {
                    settingsRepo.updateSettings(next)
                    settingsRepo.updateStickConfig(stick, isLeft)
                }
                if (isLeft) gamepad.leftStickConfig = stick else gamepad.rightStickConfig = stick
            },
            onReset = {
                val def = AppSettings()
                settings = def
                scope.launch { settingsRepo.resetSettings() }
                gamepad.leftStickConfig = StickConfig()
                gamepad.rightStickConfig = StickConfig()
            },
            onClose = { showSettings = false },
        )
    } else {
        GamepadLayout(
            connected = ws.connected,
            ping = ws.ping,
            packetsPerSecond = perf.packetsPerSecond,
            onOpenSettings = { showSettings = true },
            onShowConnection = {
                ws.disconnect()
                showConnection = true
            },
            callbacks = callbacks,
        )
    }
}
