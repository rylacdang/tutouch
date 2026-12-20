package com.tutouch.app

import com.tutouch.app.bluetooth.BondedHost
import com.tutouch.app.data.AppThemeMode
import com.tutouch.app.data.ControllerMode
import com.tutouch.app.data.UserSettings
import com.tutouch.app.hid.HostProfile
import com.tutouch.app.hid.QuickShortcut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserSettingsAndThemeTest {

    @Test
    fun appThemeModeParsesKnownIdsAndDefaultsToDark() {
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromId("dark"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromId("light"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromId(null))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromId(""))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromId("system"))
    }

    @Test
    fun userSettingsDefaultsMatchV2Expectations() {
        val defaults = UserSettings()
        assertEquals(AppThemeMode.DARK, defaults.themeMode)
        assertEquals(HostProfile.UNIVERSAL, defaults.defaultProfile)
        assertEquals(QuickShortcut.DEFAULT_SLOTS, defaults.quickShortcuts)
        assertTrue(defaults.autoReconnect)
        assertTrue(defaults.hapticFeedback)
        assertTrue(defaults.hardwareVolumeKeys)
        assertTrue(defaults.keepScreenAwake)
        assertTrue(defaults.horizontalScroll)
        assertTrue(defaults.pointerAcceleration)
        assertTrue(defaults.notificationMediaControls)
        assertFalse(defaults.reverseScroll)
        assertFalse(defaults.showPresenterMode)
    }

    @Test
    fun controllerModeRoundTripsAllEntries() {
        ControllerMode.entries.forEach { mode ->
            assertEquals(mode, ControllerMode.fromId(mode.id))
        }
        assertNull(ControllerMode.fromId("unknown"))
    }

    @Test
    fun resolvePreferredModeRespectsHostProfileAndSavedOverrides() {
        val tv = BondedHost(name = "Samsung AU7000 TV", address = "aa:bb:cc:dd:ee:01")
        val pc = BondedHost(name = "DESKTOP-OFFICE", address = "aa:bb:cc:dd:ee:02")
        val defaults = UserSettings()

        assertEquals(ControllerMode.DPAD, defaults.resolvePreferredMode(tv))
        assertEquals(ControllerMode.TRACKPAD, defaults.resolvePreferredMode(pc))

        val withOverride = defaults.copy(
            hostModes = mapOf(
                "AA:BB:CC:DD:EE:02" to ControllerMode.PRESENTER,
                "AA:BB:CC:DD:EE:01" to ControllerMode.TRACKPAD,
            ),
        )
        assertEquals(ControllerMode.PRESENTER, withOverride.resolvePreferredMode(pc))
        assertEquals(ControllerMode.TRACKPAD, withOverride.resolvePreferredMode(tv))
    }

    @Test
    fun applyScrollDirectionFlipsOnlyWhenReverseScrollEnabled() {
        assertEquals(4, UserSettings(reverseScroll = false).applyScrollDirection(4))
        assertEquals(-4, UserSettings(reverseScroll = true).applyScrollDirection(4))
        assertEquals(3, UserSettings(reverseScroll = true).applyScrollDirection(-3))
    }
}
