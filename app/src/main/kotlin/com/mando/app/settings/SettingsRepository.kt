package com.mando.app.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mando.app.data.AppSettings
import com.mando.app.data.StickConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "mando_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val serverIp = stringPreferencesKey("serverIp")
        val serverPort = intPreferencesKey("serverPort")
        val sendRate = intPreferencesKey("sendRate")
        val useBinary = booleanPreferencesKey("useBinary")
        val enableVibration = booleanPreferencesKey("enableVibration")
        val discoveryEnabled = booleanPreferencesKey("discoveryEnabled")
        val pinCode = stringPreferencesKey("pinCode")

        val leftDeadZone = floatPreferencesKey("stickLeft.deadZone")
        val leftRadius = floatPreferencesKey("stickLeft.radius")
        val leftSensitivity = floatPreferencesKey("stickLeft.sensitivity")
        val leftInvertY = booleanPreferencesKey("stickLeft.invertY")

        val rightDeadZone = floatPreferencesKey("stickRight.deadZone")
        val rightRadius = floatPreferencesKey("stickRight.radius")
        val rightSensitivity = floatPreferencesKey("stickRight.sensitivity")
        val rightInvertY = booleanPreferencesKey("stickRight.invertY")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            serverIp = prefs[Keys.serverIp] ?: "",
            serverPort = prefs[Keys.serverPort] ?: 8080,
            sendRate = prefs[Keys.sendRate] ?: 60,
            useBinary = prefs[Keys.useBinary] ?: true,
            enableVibration = prefs[Keys.enableVibration] ?: true,
            discoveryEnabled = prefs[Keys.discoveryEnabled] ?: true,
            pinCode = prefs[Keys.pinCode] ?: "",
            stickLeft = StickConfig(
                deadZone = prefs[Keys.leftDeadZone] ?: 0.1f,
                radius = prefs[Keys.leftRadius] ?: 60f,
                sensitivity = prefs[Keys.leftSensitivity] ?: 1f,
                invertY = prefs[Keys.leftInvertY] ?: false,
            ),
            stickRight = StickConfig(
                deadZone = prefs[Keys.rightDeadZone] ?: 0.1f,
                radius = prefs[Keys.rightRadius] ?: 60f,
                sensitivity = prefs[Keys.rightSensitivity] ?: 1f,
                invertY = prefs[Keys.rightInvertY] ?: false,
            ),
        )
    }

    suspend fun updateSettings(partial: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.serverIp] = partial.serverIp
            prefs[Keys.serverPort] = partial.serverPort
            prefs[Keys.sendRate] = partial.sendRate
            prefs[Keys.useBinary] = partial.useBinary
            prefs[Keys.enableVibration] = partial.enableVibration
            prefs[Keys.discoveryEnabled] = partial.discoveryEnabled
            prefs[Keys.pinCode] = partial.pinCode
        }
    }

    suspend fun updateStickConfig(stick: StickConfig, isLeft: Boolean) {
        context.dataStore.edit { prefs ->
            if (isLeft) {
                prefs[Keys.leftDeadZone] = stick.deadZone
                prefs[Keys.leftRadius] = stick.radius
                prefs[Keys.leftSensitivity] = stick.sensitivity
                prefs[Keys.leftInvertY] = stick.invertY
            } else {
                prefs[Keys.rightDeadZone] = stick.deadZone
                prefs[Keys.rightRadius] = stick.radius
                prefs[Keys.rightSensitivity] = stick.sensitivity
                prefs[Keys.rightInvertY] = stick.invertY
            }
        }
    }

    suspend fun resetSettings() {
        context.dataStore.edit { it.clear() }
    }
}
