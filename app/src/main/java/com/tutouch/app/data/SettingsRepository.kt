package com.tutouch.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tutouch.app.bluetooth.BondedHost
import com.tutouch.app.hid.HostProfile
import com.tutouch.app.hid.QuickShortcut
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tuTouchDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tutouch_settings",
)

enum class ControllerMode(
    val id: String,
    val label: String,
) {
    DPAD(id = "dpad", label = "D-Pad"),
    TRACKPAD(id = "trackpad", label = "Touchpad"),
    PRESENTER(id = "presenter", label = "Slides");

    companion object {
        fun fromId(id: String?): ControllerMode? = entries.firstOrNull { it.id == id }
    }
}

enum class AppThemeMode(
    val id: String,
    val label: String,
) {
    DARK(id = "dark", label = "Dark"),
    LIGHT(id = "light", label = "White");

    companion object {
        fun fromId(id: String?): AppThemeMode = entries.firstOrNull { it.id == id } ?: DARK
    }
}

enum class KeyboardEntryMode(
    val id: String,
    val label: String,
) {
    LIVE(id = "live", label = "Live"),
    BATCH(id = "batch", label = "Batch"),
    NUMPAD(id = "numpad", label = "Numpad");

    companion object {
        fun fromId(id: String?): KeyboardEntryMode = entries.firstOrNull { it.id == id } ?: LIVE
    }
}

enum class VibrationStrength(
    val id: String,
    val label: String,
    val durationMs: Long,
    val amplitude: Int,
) {
    OFF(id = "off", label = "Off", durationMs = 0L, amplitude = 0),
    LIGHT(id = "light", label = "Light", durationMs = 28L, amplitude = 145),
    MEDIUM(id = "medium", label = "Medium", durationMs = 50L, amplitude = 215),
    STRONG(id = "strong", label = "Strong", durationMs = 85L, amplitude = 255);

    val isEnabled: Boolean
        get() = this != OFF

    companion object {
        fun fromId(id: String?): VibrationStrength? = entries.firstOrNull { it.id == id }

        fun resolve(storedId: String?, legacyHapticFeedback: Boolean?): VibrationStrength {
            fromId(storedId)?.let { return it }
            return if (legacyHapticFeedback == false) OFF else LIGHT
        }
    }
}

data class UserSettings(
    val lastHostAddress: String? = null,
    val lastHostName: String? = null,
    val defaultProfile: HostProfile = HostProfile.UNIVERSAL,
    val hostProfiles: Map<String, HostProfile> = emptyMap(),
    val hostModes: Map<String, ControllerMode> = emptyMap(),
    val hostNicknames: Map<String, String> = emptyMap(),
    val touchpadSensitivity: Float = 1.6f,
    val scrollSensitivity: Float = 1.0f,
    val gyroSensitivity: Float = 1.5f,
    val autoReconnect: Boolean = true,
    val vibrationStrength: VibrationStrength = VibrationStrength.LIGHT,
    val buttonClickSound: Boolean = false,
    val hardwareVolumeKeys: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val reverseScroll: Boolean = false,
    val horizontalScroll: Boolean = true,
    val pointerAcceleration: Boolean = true,
    val notificationMediaControls: Boolean = true,
    val showPresenterMode: Boolean = false,
    val autoOpenSoftKeyboard: Boolean = false,
    val lastKeyboardMode: KeyboardEntryMode = KeyboardEntryMode.LIVE,
    val quickShortcuts: List<QuickShortcut> = QuickShortcut.DEFAULT_SLOTS,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val autoCheckUpdates: Boolean = true,
    val lastUpdateCheckEpochMs: Long = 0L,
    val skippedUpdateTag: String? = null,
) {
    val hapticFeedback: Boolean
        get() = vibrationStrength.isEnabled

    fun resolveDisplayName(host: BondedHost): String =
        hostNicknames[host.address.uppercase()]?.takeIf { it.isNotBlank() } ?: host.name

    fun resolveDisplayName(address: String?, fallbackName: String?): String? {
        if (!address.isNullOrBlank()) {
            hostNicknames[address.uppercase()]?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return fallbackName
    }

    fun resolveLastHostDisplayName(): String? =
        resolveDisplayName(lastHostAddress, lastHostName)

    fun resolveProfile(host: BondedHost?): HostProfile {
        if (host == null) return defaultProfile
        val normalizedMac = host.address.uppercase()
        hostProfiles[normalizedMac]?.let { return it }

        val detected = HostProfile.detectFromDeviceName(host.name)
        return if (detected != HostProfile.UNIVERSAL) detected else defaultProfile
    }

    fun resolvePreferredMode(
        host: BondedHost?,
        profile: HostProfile = resolveProfile(host),
    ): ControllerMode {
        if (host != null) {
            val normalizedMac = host.address.uppercase()
            hostModes[normalizedMac]?.let { return it }
        }
        return if (profile == HostProfile.DESKTOP) {
            ControllerMode.TRACKPAD
        } else {
            ControllerMode.DPAD
        }
    }

    fun applyScrollDirection(wheel: Int): Int =
        if (reverseScroll) -wheel else wheel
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

        val perHostModes = buildMap {
            prefs.asMap().forEach { (key, value) ->
                if (key.name.startsWith(HOST_MODE_PREFIX) && value is String) {
                    val mac = key.name.removePrefix(HOST_MODE_PREFIX)
                    ControllerMode.fromId(value)?.let { mode ->
                        put(mac, mode)
                    }
                }
            }
        }

        val perHostNicknames = buildMap {
            prefs.asMap().forEach { (key, value) ->
                if (key.name.startsWith(HOST_NICKNAME_PREFIX) && value is String) {
                    val mac = key.name.removePrefix(HOST_NICKNAME_PREFIX)
                    val trimmed = value.trim()
                    if (trimmed.isNotEmpty()) {
                        put(mac, trimmed)
                    }
                }
            }
        }

        UserSettings(
            lastHostAddress = prefs[KEY_LAST_HOST_ADDRESS],
            lastHostName = prefs[KEY_LAST_HOST_NAME],
            defaultProfile = HostProfile.fromId(prefs[KEY_DEFAULT_PROFILE]) ?: HostProfile.UNIVERSAL,
            hostProfiles = perHostProfiles,
            hostModes = perHostModes,
            hostNicknames = perHostNicknames,
            touchpadSensitivity = (prefs[KEY_TOUCHPAD_SENSITIVITY] ?: 1.6f).coerceIn(0.5f, 4.0f),
            scrollSensitivity = (prefs[KEY_SCROLL_SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 3.0f),
            gyroSensitivity = (prefs[KEY_GYRO_SENSITIVITY] ?: 1.5f).coerceIn(0.5f, 4.0f),
            autoReconnect = prefs[KEY_AUTO_RECONNECT] ?: true,
            vibrationStrength = VibrationStrength.resolve(
                storedId = prefs[KEY_VIBRATION_STRENGTH],
                legacyHapticFeedback = prefs[KEY_HAPTIC_FEEDBACK],
            ),
            buttonClickSound = prefs[KEY_BUTTON_CLICK_SOUND] ?: false,
            hardwareVolumeKeys = prefs[KEY_HARDWARE_VOLUME_KEYS] ?: true,
            keepScreenAwake = prefs[KEY_KEEP_SCREEN_AWAKE] ?: true,
            reverseScroll = prefs[KEY_REVERSE_SCROLL] ?: false,
            horizontalScroll = prefs[KEY_HORIZONTAL_SCROLL] ?: true,
            pointerAcceleration = prefs[KEY_POINTER_ACCELERATION] ?: true,
            notificationMediaControls = prefs[KEY_NOTIFICATION_MEDIA_CONTROLS] ?: true,
            showPresenterMode = prefs[KEY_SHOW_PRESENTER_MODE] ?: false,
            autoOpenSoftKeyboard = prefs[KEY_AUTO_OPEN_SOFT_KEYBOARD] ?: false,
            lastKeyboardMode = KeyboardEntryMode.fromId(prefs[KEY_LAST_KEYBOARD_MODE]),
            quickShortcuts = QuickShortcut.parseSlots(prefs[KEY_QUICK_SHORTCUTS]),
            themeMode = AppThemeMode.fromId(prefs[KEY_THEME_MODE]),
            autoCheckUpdates = prefs[KEY_AUTO_CHECK_UPDATES] ?: true,
            lastUpdateCheckEpochMs = prefs[KEY_LAST_UPDATE_CHECK_MS] ?: 0L,
            skippedUpdateTag = prefs[KEY_SKIPPED_UPDATE_TAG]?.takeIf { it.isNotBlank() },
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

    suspend fun setHostMode(address: String, mode: ControllerMode) {
        val key = stringPreferencesKey(HOST_MODE_PREFIX + address.uppercase())
        dataStore.edit { prefs ->
            prefs[key] = mode.id
        }
    }

    suspend fun setHostNickname(address: String, nickname: String?) {
        val key = stringPreferencesKey(HOST_NICKNAME_PREFIX + address.uppercase())
        val cleaned = nickname?.trim()?.take(MAX_NICKNAME_LENGTH).orEmpty()
        dataStore.edit { prefs ->
            if (cleaned.isEmpty()) {
                prefs.remove(key)
            } else {
                prefs[key] = cleaned
            }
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

    suspend fun setVibrationStrength(strength: VibrationStrength) {
        dataStore.edit { prefs ->
            prefs[KEY_VIBRATION_STRENGTH] = strength.id
            prefs[KEY_HAPTIC_FEEDBACK] = strength.isEnabled
        }
    }

    suspend fun setButtonClickSound(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_BUTTON_CLICK_SOUND] = enabled
        }
    }

    suspend fun setHardwareVolumeKeys(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_HARDWARE_VOLUME_KEYS] = enabled
        }
    }

    suspend fun setKeepScreenAwake(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_KEEP_SCREEN_AWAKE] = enabled
        }
    }

    suspend fun setReverseScroll(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_REVERSE_SCROLL] = enabled
        }
    }

    suspend fun setHorizontalScroll(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_HORIZONTAL_SCROLL] = enabled
        }
    }

    suspend fun setPointerAcceleration(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_POINTER_ACCELERATION] = enabled
        }
    }

    suspend fun setNotificationMediaControls(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATION_MEDIA_CONTROLS] = enabled
        }
    }

    suspend fun setShowPresenterMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_SHOW_PRESENTER_MODE] = enabled
        }
    }

    suspend fun setAutoOpenSoftKeyboard(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AUTO_OPEN_SOFT_KEYBOARD] = enabled
        }
    }

    suspend fun setLastKeyboardMode(mode: KeyboardEntryMode) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_KEYBOARD_MODE] = mode.id
        }
    }

    suspend fun setQuickShortcutSlot(slotIndex: Int, shortcut: QuickShortcut) {
        if (slotIndex !in 0 until QuickShortcut.SLOT_COUNT) return
        dataStore.edit { prefs ->
            val updated = QuickShortcut.parseSlots(prefs[KEY_QUICK_SHORTCUTS]).toMutableList()
            updated[slotIndex] = shortcut
            prefs[KEY_QUICK_SHORTCUTS] = QuickShortcut.serializeSlots(updated)
        }
    }

    suspend fun resetQuickShortcuts() {
        dataStore.edit { prefs ->
            prefs[KEY_QUICK_SHORTCUTS] = QuickShortcut.serializeSlots(QuickShortcut.DEFAULT_SLOTS)
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.id
        }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_AUTO_CHECK_UPDATES] = enabled
        }
    }

    suspend fun setLastUpdateCheckEpochMs(epochMs: Long) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_UPDATE_CHECK_MS] = epochMs
        }
    }

    suspend fun setSkippedUpdateTag(tag: String?) {
        dataStore.edit { prefs ->
            if (tag.isNullOrBlank()) {
                prefs.remove(KEY_SKIPPED_UPDATE_TAG)
            } else {
                prefs[KEY_SKIPPED_UPDATE_TAG] = tag
            }
        }
    }

    companion object {
        private const val HOST_PROFILE_PREFIX = "host_profile_"
        private const val HOST_MODE_PREFIX = "host_mode_"
        private const val HOST_NICKNAME_PREFIX = "host_nickname_"
        const val MAX_NICKNAME_LENGTH = 40
        private val KEY_LAST_HOST_ADDRESS = stringPreferencesKey("last_host_address")
        private val KEY_LAST_HOST_NAME = stringPreferencesKey("last_host_name")
        private val KEY_DEFAULT_PROFILE = stringPreferencesKey("default_profile")
        private val KEY_TOUCHPAD_SENSITIVITY = floatPreferencesKey("touchpad_sensitivity")
        private val KEY_SCROLL_SENSITIVITY = floatPreferencesKey("scroll_sensitivity")
        private val KEY_GYRO_SENSITIVITY = floatPreferencesKey("gyro_sensitivity")
        private val KEY_AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        private val KEY_HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        private val KEY_VIBRATION_STRENGTH = stringPreferencesKey("vibration_strength")
        private val KEY_BUTTON_CLICK_SOUND = booleanPreferencesKey("button_click_sound")
        private val KEY_HARDWARE_VOLUME_KEYS = booleanPreferencesKey("hardware_volume_keys")
        private val KEY_KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        private val KEY_REVERSE_SCROLL = booleanPreferencesKey("reverse_scroll")
        private val KEY_HORIZONTAL_SCROLL = booleanPreferencesKey("horizontal_scroll")
        private val KEY_POINTER_ACCELERATION = booleanPreferencesKey("pointer_acceleration")
        private val KEY_NOTIFICATION_MEDIA_CONTROLS = booleanPreferencesKey("notification_media_controls")
        private val KEY_SHOW_PRESENTER_MODE = booleanPreferencesKey("show_presenter_mode")
        private val KEY_AUTO_OPEN_SOFT_KEYBOARD = booleanPreferencesKey("auto_open_soft_keyboard")
        private val KEY_LAST_KEYBOARD_MODE = stringPreferencesKey("last_keyboard_mode")
        private val KEY_QUICK_SHORTCUTS = stringPreferencesKey("quick_shortcuts")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        private val KEY_LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        private val KEY_SKIPPED_UPDATE_TAG = stringPreferencesKey("skipped_update_tag")
    }
}
