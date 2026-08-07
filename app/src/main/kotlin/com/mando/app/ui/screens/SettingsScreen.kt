package com.mando.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mando.app.data.AppSettings
import com.mando.app.data.Colors
import com.mando.app.data.StickConfig
import com.mando.app.ui.components.SliderControl

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onUpdateStickConfig: (StickConfig, isLeft: Boolean) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
) {
    var localRate by remember(settings.sendRate) { mutableStateOf(settings.sendRate.toString()) }

    Column(modifier = Modifier.fillMaxSize().background(Color(Colors.background))) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(Colors.surface))
                .border(1.dp, Color(Colors.accent))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Settings", color = Color(Colors.text), fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
            TextButton(onClick = onClose) {
                Text("✕", color = Color(Colors.text), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            SectionTitle("Connection")
            Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Send Rate (Hz)", color = Color(Colors.text), fontSize = 14.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = localRate,
                        onValueChange = { t ->
                            localRate = t
                            val n = t.toIntOrNull()
                            if (n != null && n in 30..500) {
                                onUpdateSettings(settings.copy(sendRate = n))
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(100.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color(Colors.text), fontSize = 14.sp, fontFamily = FontFamily.Monospace),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Binary Protocol", color = Color(Colors.text), fontSize = 14.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                    Switch(checked = settings.useBinary, onCheckedChange = { onUpdateSettings(settings.copy(useBinary = it)) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Enable Vibration", color = Color(Colors.text), fontSize = 14.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                    Switch(checked = settings.enableVibration, onCheckedChange = { onUpdateSettings(settings.copy(enableVibration = it)) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("PIN Code", color = Color(Colors.text), fontSize = 14.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = settings.pinCode,
                        onValueChange = { t ->
                            onUpdateSettings(settings.copy(pinCode = t.filter { it.isDigit() }.take(6)))
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(100.dp),
                        textStyle = androidx.compose.ui.text.TextStyle(color = Color(Colors.text), fontSize = 14.sp, fontFamily = FontFamily.Monospace),
                    )
                }
            }

            SectionTitle("Left Stick")
            Card {
                SliderControl("Dead Zone", settings.stickLeft.deadZone, 0f, 0.5f, 0.01f) {
                    onUpdateStickConfig(settings.stickLeft.copy(deadZone = it), true)
                }
                Spacer(modifier = Modifier.height(8.dp))
                SliderControl("Sensitivity", settings.stickLeft.sensitivity, 0.2f, 3f, 0.1f) {
                    onUpdateStickConfig(settings.stickLeft.copy(sensitivity = it), true)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Invert Y", color = Color(Colors.text), fontSize = 14.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                    Switch(checked = settings.stickLeft.invertY, onCheckedChange = { onUpdateStickConfig(settings.stickLeft.copy(invertY = it), true) })
                }
            }

            SectionTitle("Right Stick")
            Card {
                SliderControl("Dead Zone", settings.stickRight.deadZone, 0f, 0.5f, 0.01f) {
                    onUpdateStickConfig(settings.stickRight.copy(deadZone = it), false)
                }
                Spacer(modifier = Modifier.height(8.dp))
                SliderControl("Sensitivity", settings.stickRight.sensitivity, 0.2f, 3f, 0.1f) {
                    onUpdateStickConfig(settings.stickRight.copy(sensitivity = it), false)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Invert Y", color = Color(Colors.text), fontSize = 14.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                    Switch(checked = settings.stickRight.invertY, onCheckedChange = { onUpdateStickConfig(settings.stickRight.copy(invertY = it), false) })
                }
            }

            TextButton(
                onClick = onReset,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp)
                    .background(Color(Colors.error), RoundedCornerShape(8.dp)),
            ) {
                Text("Reset to Defaults", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        color = Color(Colors.primary),
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Monospace,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
    )
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(Colors.surface), RoundedCornerShape(12.dp))
            .border(1.dp, Color(Colors.accent), RoundedCornerShape(12.dp))
            .padding(16.dp),
    ) {
        content()
    }
}
