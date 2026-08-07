package com.mando.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mando.app.data.Colors
import com.mando.app.data.Constants

@Composable
fun ConnectionScreen(
    initialIp: String,
    initialPort: Int,
    initialPin: String,
    connected: Boolean,
    connecting: Boolean,
    lastError: String,
    onClearError: () -> Unit,
    discoveryEnabled: Boolean,
    onToggleDiscovery: (Boolean) -> Unit,
    onConnect: (String, Int, String?) -> Unit,
    onStopDiscovery: () -> Unit,
    onStartDiscovery: (
        onFound: (ip: String, port: Int) -> Unit,
        onError: (String) -> Unit,
        onComplete: () -> Unit,
    ) -> () -> Unit,
) {
    var ip by remember(initialIp) { mutableStateOf(initialIp) }
    var port by remember(initialPort) { mutableStateOf(initialPort.toString()) }
    var pin by remember(initialPin) { mutableStateOf(initialPin) }
    var searching by remember { mutableStateOf(false) }
    var discovered by remember { mutableStateOf("") }
    var discoveryError by remember { mutableStateOf("") }

    var discoveryStop by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(discoveryEnabled) {
        if (!discoveryEnabled) return@LaunchedEffect
        searching = true
        discovered = ""
        discoveryError = ""
        discoveryStop?.invoke()
        discoveryStop = onStartDiscovery(
            { foundIp, foundPort ->
                ip = foundIp
                port = foundPort.toString()
                discovered = "Server found: $foundIp:$foundPort"
                searching = false
            },
            { err ->
                discoveryError = err
                searching = false
            },
            {
                if (discovered.isEmpty()) {
                    searching = false
                    discoveryError = "No server found on this network"
                }
            },
        )
    }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            discoveryStop?.invoke()
            onStopDiscovery()
        }
    }

    val handleConnect = {
        val portNum = port.toIntOrNull()
        if (ip.isNotBlank() && portNum != null && portNum in 1..65535) {
            onClearError()
            onConnect(ip.trim(), portNum, pin.ifEmpty { null })
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(Colors.background))
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp)
                .background(Color(Colors.surface), RoundedCornerShape(16.dp))
                .border(1.dp, Color(Colors.accent), RoundedCornerShape(16.dp))
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Mando", color = Color(Colors.primary), fontSize = 36.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            Text("Virtual Gamepad", color = Color(Colors.textSecondary), fontSize = 14.sp, fontFamily = FontFamily.Monospace)

            Spacer(modifier = Modifier.height(24.dp))

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Box(
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .height(12.dp)
                        .background(
                            if (connected) Color(Colors.success) else Color(Colors.error),
                            CircleShape,
                        )
                )
                Text(
                    text = when {
                        connecting -> "Connecting..."
                        connected -> "Connected"
                        else -> "Disconnected"
                    },
                    color = Color(Colors.text),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (connecting) {
                Text("Attempting to reach server...", color = Color(Colors.textSecondary), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
            if (!connected && !connecting && lastError.isNotEmpty()) {
                Text(lastError, color = Color(Colors.error), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }

            Spacer(modifier = Modifier.height(16.dp))

            InputField("Server IP", ip, "192.168.1.xxx", onChange = { ip = it })
            Spacer(modifier = Modifier.height(16.dp))
            InputField("Port", port, "8080", onChange = { port = it }, maxLen = 5)
            Spacer(modifier = Modifier.height(16.dp))
            InputField("PIN (optional)", pin, "0000", onChange = { pin = it }, maxLen = 6, secure = true)

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Auto-discover", color = Color(Colors.textSecondary), fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                if (searching) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.height(16.dp), color = Color(Colors.primary), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.padding(start = 8.dp))
                        Text("Searching...", color = Color(Colors.textSecondary), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                    }
                } else {
                    Switch(
                        checked = discoveryEnabled,
                        onCheckedChange = onToggleDiscovery,
                    )
                }
            }

            if (discovered.isNotEmpty()) {
                Text(discovered, color = Color(Colors.success), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            }
            if (discoveryError.isNotEmpty()) {
                Text(discoveryError, color = Color(Colors.error), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            }

            Spacer(modifier = Modifier.height(20.dp))

            TextButton(
                onClick = handleConnect,
                enabled = !connecting,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (connected) Color(Colors.accent) else Color(Colors.primary),
                        RoundedCornerShape(8.dp),
                    )
                    .clickable(enabled = !connecting) { handleConnect() },
            ) {
                Text(
                    text = when {
                        connecting -> "Connecting..."
                        connected -> "Reconnect"
                        else -> "Connect"
                    },
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}

@Composable
private fun InputField(
    label: String,
    value: String,
    placeholder: String,
    onChange: (String) -> Unit,
    maxLen: Int = 100,
    secure: Boolean = false,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Color(Colors.textSecondary), fontSize = 13.sp, fontFamily = FontFamily.Monospace)
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = { if (it.length <= maxLen) onChange(it) },
            placeholder = { Text(placeholder, color = Color(Colors.textSecondary)) },
            singleLine = true,
            visualTransformation = if (secure) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = if (label.contains("IP")) androidx.compose.ui.text.input.KeyboardType.Decimal else androidx.compose.ui.text.input.KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(Colors.background), RoundedCornerShape(8.dp)),
            textStyle = androidx.compose.ui.text.TextStyle(color = Color(Colors.text), fontSize = 16.sp, fontFamily = FontFamily.Monospace),
        )
    }
}
