package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.atlasDataStore: DataStore<Preferences> by preferencesDataStore(name = "atlas_prefs")

data class AtlasSavedSettings(
    val esp32Ip: String = "192.168.43.100",
    val esp32Port: Int = 80,
    val obstacleProtectionEnabled: Boolean = true,
    val obstacleThresholdCm: Int = 25,
    val speedPercent: Int = 75,
    val ttsEnabled: Boolean = false,
)

class AtlasPreferences(private val context: Context) {

    private object Keys {
        val ESP32_IP = stringPreferencesKey("esp32_ip")
        val ESP32_PORT = intPreferencesKey("esp32_port")
        val OBSTACLE_PROTECTION = booleanPreferencesKey("obstacle_protection")
        val OBSTACLE_THRESHOLD_CM = intPreferencesKey("obstacle_threshold_cm")
        val SPEED_PERCENT = intPreferencesKey("speed_percent")
        val TTS_ENABLED = booleanPreferencesKey("tts_enabled")
    }

    val settings: Flow<AtlasSavedSettings> = context.atlasDataStore.data.map { prefs ->
        AtlasSavedSettings(
            esp32Ip = prefs[Keys.ESP32_IP] ?: "192.168.43.100",
            esp32Port = prefs[Keys.ESP32_PORT] ?: 80,
            obstacleProtectionEnabled = prefs[Keys.OBSTACLE_PROTECTION] ?: true,
            obstacleThresholdCm = prefs[Keys.OBSTACLE_THRESHOLD_CM] ?: 25,
            speedPercent = prefs[Keys.SPEED_PERCENT] ?: 75,
            ttsEnabled = prefs[Keys.TTS_ENABLED] ?: false,
        )
    }

    suspend fun saveEndpoint(ip: String, port: Int) {
        context.atlasDataStore.edit { prefs ->
            prefs[Keys.ESP32_IP] = ip.trim()
            prefs[Keys.ESP32_PORT] = port
        }
    }

    suspend fun saveSafety(enabled: Boolean, thresholdCm: Int) {
        context.atlasDataStore.edit { prefs ->
            prefs[Keys.OBSTACLE_PROTECTION] = enabled
            prefs[Keys.OBSTACLE_THRESHOLD_CM] = thresholdCm
        }
    }

    suspend fun saveSpeed(speedPercent: Int) {
        context.atlasDataStore.edit { prefs ->
            prefs[Keys.SPEED_PERCENT] = speedPercent
        }
    }

    suspend fun saveTtsEnabled(enabled: Boolean) {
        context.atlasDataStore.edit { prefs ->
            prefs[Keys.TTS_ENABLED] = enabled
        }
    }
}
