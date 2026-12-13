package com.tutouch.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tutouch.app.bluetooth.BondedHost
import com.tutouch.app.hid.HostProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tuTouchDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tutouch_settings",
)

data class UserSettings(
    val lastHostAddress: String? = null,
    val lastHostName: String? = null,
    val defaultProfile: HostProfile = HostProfile.UNIVERSAL,
    val hostProfiles: Map<String, HostProfile> = emptyMap(),
    val touchpadSensitivity: Float = 1.6f,
    val scrollSensitivity: Float = 1.0f,
    val gyroSensitivity: Float = 1.5f,
    val autoReconnect: Boolean = true,
    val hapticFeedback: Boolean = true,
) {
    fun resolveProfile(host: BondedHost?): HostProfile {
        if (host == null) return defaultProfile
        val normalizedMac = host.address.uppercase()
        hostProfiles[normalizedMac]?.let { return it }

        val detected = HostProfile.detectFromDeviceName(host.name)
        return if (detected != HostProfile.UNIVERSAL) detected else defaultProfile
    }
}

class SettingsRepository(
    context: Context,
) {
    private val dataStore = context.applicationContext.tuTouchDataStore

    val settingsFlow: Flow<UserSettings> = dataStore.data.map { prefs ->
        val perHostProfiles = buildMap {
            prefs.asMap().forEach { (key, value) ->
                if (key.name.startsWith(HOST_PROFILE_PREFIX) && value is String) {
                    val mac = key.name.removePrefix(HOST_PROFILE_PREFIX)
                    HostProfile.fromId(value)?.let { profile ->
                        put(mac, profile)
                    }
                }
            }
        }

        UserSettings(
            lastHostAddress = prefs[KEY_LAST_HOST_ADDRESS],
            lastHostName = prefs[KEY_LAST_HOST_NAME],
            defaultProfile = HostProfile.fromId(prefs[KEY_DEFAULT_PROFILE]) ?: HostProfile.UNIVERSAL,
            hostProfiles = perHostProfiles,
            touchpadSensitivity = (prefs[KEY_TOUCHPAD_SENSITIVITY] ?: 1.6f).coerceIn(0.5f, 4.0f),
            scrollSensitivity = (prefs[KEY_SCROLL_SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 3.0f),
            gyroSensitivity = (prefs[KEY_GYRO_SENSITIVITY] ?: 1.5f).coerceIn(0.5f, 4.0f),
            autoReconnect = prefs[KEY_AUTO_RECONNECT] ?: true,
            hapticFeedback = prefs[KEY_HAPTIC_FEEDBACK] ?: true,
        )
    }

    suspend fun setLastHost(host: BondedHost) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_HOST_ADDRESS] = host.address.uppercase()
            prefs[KEY_LAST_HOST_NAME] = host.name
        }
    }

    suspend fun setHostProfile(address: String, profile: HostProfile) {
        val key = stringPreferencesKey(HOST_PROFILE_PREFIX + address.uppercase())
        dataStore.edit { prefs ->
            prefs[key] = profile.id
        }
    }

    suspend fun setDefaultProfile(profile: HostProfile) {
        dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_PROFILE] = profile.id
        }
    }

    suspend fun setTouchpadSensitivity(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_TOUCHPAD_SENSITIVITY] = value.coerceIn(0.5f, 4.0f)
        }
    }

    suspend fun setScrollSensitivity(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_SCROLL_SENSITIVITY] = value.coerceIn(0.5f, 3.0f)
        }
    }

    suspend fun setGyroSensitivity(value: Float) {
        dataStore.edit { prefs ->
            prefs[KEY_GYRO_SENSITIVITY] = value.coerceIn(0.5f, 4.0f)
        }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AUTO_RECONNECT] = enabled
        }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_HAPTIC_FEEDBACK] = enabled
        }
    }

    companion object {
        private const val HOST_PROFILE_PREFIX = "host_profile_"
        private val KEY_LAST_HOST_ADDRESS = stringPreferencesKey("last_host_address")
        private val KEY_LAST_HOST_NAME = stringPreferencesKey("last_host_name")
        private val KEY_DEFAULT_PROFILE = stringPreferencesKey("default_profile")
        private val KEY_TOUCHPAD_SENSITIVITY = floatPreferencesKey("touchpad_sensitivity")
        private val KEY_SCROLL_SENSITIVITY = floatPreferencesKey("scroll_sensitivity")
        private val KEY_GYRO_SENSITIVITY = floatPreferencesKey("gyro_sensitivity")
        private val KEY_AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        private val KEY_HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
    }
}
