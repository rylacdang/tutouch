package com.tutouch.app

import com.tutouch.app.bluetooth.BluetoothHidService
import com.tutouch.app.bluetooth.BondedHost
import com.tutouch.app.data.ControllerMode
import com.tutouch.app.data.UserSettings
import com.tutouch.app.hid.HidCommand
import com.tutouch.app.hid.HidConstants
import com.tutouch.app.hid.HostProfile
import com.tutouch.app.hid.RemoteAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HostProfileMapperTest {

    @Test
    fun universalProfileUsesStandardConsumerHomeAndBack() {
        assertEquals(
            HidCommand.ConsumerKey(HidConstants.CONSUMER_AC_BACK),
            HostProfile.UNIVERSAL.mapAction(RemoteAction.BACK),
        )
        assertEquals(
            HidCommand.ConsumerKey(HidConstants.CONSUMER_AC_HOME),
            HostProfile.UNIVERSAL.mapAction(RemoteAction.HOME),
        )
        assertEquals(
            HidCommand.ConsumerKey(HidConstants.CONSUMER_VOLUME_UP),
            HostProfile.UNIVERSAL.mapAction(RemoteAction.VOLUME_UP),
        )
    }

    @Test
    fun samsungTizenProfileMapsEscBackF5HomeF6SourceAndF8ToF10Volume() {
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_ESCAPE),
            HostProfile.SAMSUNG_TIZEN.mapAction(RemoteAction.BACK),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_F5),
            HostProfile.SAMSUNG_TIZEN.mapAction(RemoteAction.HOME),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_F6),
            HostProfile.SAMSUNG_TIZEN.mapAction(RemoteAction.SOURCE),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_F8),
            HostProfile.SAMSUNG_TIZEN.mapAction(RemoteAction.MUTE),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_F9),
            HostProfile.SAMSUNG_TIZEN.mapAction(RemoteAction.VOLUME_DOWN),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_F10),
            HostProfile.SAMSUNG_TIZEN.mapAction(RemoteAction.VOLUME_UP),
        )
    }

    @Test
    fun samsungTizenProfileMapsMediaTransportKeysToKeyboardShortcuts() {
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_SPACE),
            HostProfile.SAMSUNG_TIZEN.mapAction(RemoteAction.PLAY_PAUSE),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_RIGHT_ARROW),
            HostProfile.SAMSUNG_TIZEN.mapAction(RemoteAction.MEDIA_NEXT),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_LEFT_ARROW),
            HostProfile.SAMSUNG_TIZEN.mapAction(RemoteAction.MEDIA_PREV),
        )
    }

    @Test
    fun lgWebOsProfileUsesEscapeBackAndConsumerHome() {
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_ESCAPE),
            HostProfile.LG_WEBOS.mapAction(RemoteAction.BACK),
        )
        assertEquals(
            HidCommand.ConsumerKey(HidConstants.CONSUMER_AC_HOME),
            HostProfile.LG_WEBOS.mapAction(RemoteAction.HOME),
        )
    }

    @Test
    fun desktopProfileUsesSuperHomeAndAltTabSwitch() {
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_ESCAPE),
            HostProfile.DESKTOP.mapAction(RemoteAction.BACK),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_NONE, HidConstants.MOD_LEFT_GUI),
            HostProfile.DESKTOP.mapAction(RemoteAction.HOME),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_TAB, HidConstants.MOD_LEFT_ALT),
            HostProfile.DESKTOP.mapAction(RemoteAction.SOURCE),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_TAB, HidConstants.MOD_LEFT_ALT),
            HostProfile.DESKTOP.mapAction(RemoteAction.APP_SWITCH),
        )
    }

    @Test
    fun dpadAndMediaKeysResolveConsistentlyAcrossProfiles() {
        HostProfile.entries.forEach { profile ->
            assertEquals(HidCommand.KeyboardKey(HidConstants.KEY_UP_ARROW), profile.mapAction(RemoteAction.DPAD_UP))
            assertEquals(HidCommand.KeyboardKey(HidConstants.KEY_DOWN_ARROW), profile.mapAction(RemoteAction.DPAD_DOWN))
            assertEquals(HidCommand.KeyboardKey(HidConstants.KEY_LEFT_ARROW), profile.mapAction(RemoteAction.DPAD_LEFT))
            assertEquals(HidCommand.KeyboardKey(HidConstants.KEY_RIGHT_ARROW), profile.mapAction(RemoteAction.DPAD_RIGHT))
            assertEquals(HidCommand.KeyboardKey(HidConstants.KEY_ENTER), profile.mapAction(RemoteAction.OK))
        }

        listOf(HostProfile.UNIVERSAL, HostProfile.LG_WEBOS, HostProfile.DESKTOP).forEach { profile ->
            assertEquals(HidCommand.ConsumerKey(HidConstants.CONSUMER_PLAY_PAUSE), profile.mapAction(RemoteAction.PLAY_PAUSE))
            assertEquals(HidCommand.ConsumerKey(HidConstants.CONSUMER_SCAN_NEXT), profile.mapAction(RemoteAction.MEDIA_NEXT))
            assertEquals(HidCommand.ConsumerKey(HidConstants.CONSUMER_SCAN_PREV), profile.mapAction(RemoteAction.MEDIA_PREV))
        }
    }

    @Test
    fun deviceNameAutoDetectionIdentifiesCommonBrands() {
        assertEquals(HostProfile.SAMSUNG_TIZEN, HostProfile.detectFromDeviceName("Samsung AU7000 55"))
        assertEquals(HostProfile.SAMSUNG_TIZEN, HostProfile.detectFromDeviceName("Living Room QLED"))
        assertEquals(HostProfile.LG_WEBOS, HostProfile.detectFromDeviceName("[LG] webOS TV C3"))
        assertEquals(HostProfile.LG_WEBOS, HostProfile.detectFromDeviceName("LG Smart TV"))
        assertEquals(HostProfile.DESKTOP, HostProfile.detectFromDeviceName("DESKTOP-RYAN"))
        assertEquals(HostProfile.DESKTOP, HostProfile.detectFromDeviceName("MacBook Pro"))
        assertEquals(HostProfile.UNIVERSAL, HostProfile.detectFromDeviceName("Google TV Streamer"))
        assertEquals(HostProfile.UNIVERSAL, HostProfile.detectFromDeviceName(null))
    }

    @Test
    fun fromIdResolvesKnownIdsAndRejectsUnknown() {
        HostProfile.entries.forEach { profile ->
            assertEquals(profile, HostProfile.fromId(profile.id))
        }
        assertNull(HostProfile.fromId("unknown_profile"))
    }

    @Test
    fun userSettingsProfileResolutionRespectsSavedOverridePrecedence() {
        val samsungHost = BondedHost(address = "aa:bb:cc:dd:ee:01", name = "Samsung TV")
        val genericHost = BondedHost(address = "aa:bb:cc:dd:ee:02", name = "Living Room Box")

        val settings = UserSettings(
            defaultProfile = HostProfile.DESKTOP,
            hostProfiles = mapOf("AA:BB:CC:DD:EE:01" to HostProfile.UNIVERSAL),
        )

        // Saved MAC override wins over name detection
        assertEquals(HostProfile.UNIVERSAL, settings.resolveProfile(samsungHost))
        // Generic device falls back to user's configured default profile
        assertEquals(HostProfile.DESKTOP, settings.resolveProfile(genericHost))
        // Unsaved Samsung host uses auto-detection
        assertEquals(
            HostProfile.SAMSUNG_TIZEN,
            UserSettings().resolveProfile(samsungHost),
        )
    }

    @Test
    fun controllerModeFromIdResolvesKnownModesAndRejectsUnknown() {
        ControllerMode.entries.forEach { mode ->
            assertEquals(mode, ControllerMode.fromId(mode.id))
        }
        assertNull(ControllerMode.fromId("airmouse"))
        assertNull(ControllerMode.fromId(null))
    }

    @Test
    fun preferredModeDefaultsToTrackpadForDesktopAndDPadForTvs() {
        val desktopHost = BondedHost(address = "11:22:33:44:55:aa", name = "DESKTOP-RYAN")
        val samsungTv = BondedHost(address = "11:22:33:44:55:bb", name = "Samsung AU7000 55")
        val lgTv = BondedHost(address = "11:22:33:44:55:cc", name = "[LG] webOS TV")
        val universalBox = BondedHost(address = "11:22:33:44:55:dd", name = "Google TV Streamer")

        val defaults = UserSettings()
        assertEquals(ControllerMode.TRACKPAD, defaults.resolvePreferredMode(desktopHost))
        assertEquals(ControllerMode.DPAD, defaults.resolvePreferredMode(samsungTv))
        assertEquals(ControllerMode.DPAD, defaults.resolvePreferredMode(lgTv))
        assertEquals(ControllerMode.DPAD, defaults.resolvePreferredMode(universalBox))
        assertEquals(ControllerMode.DPAD, defaults.resolvePreferredMode(null))
    }

    @Test
    fun preferredModeRespectsSavedPerMacOverrideCaseInsensitively() {
        val desktopHost = BondedHost(address = "aa:bb:cc:dd:ee:10", name = "MacBook Pro")
        val samsungTv = BondedHost(address = "aa:bb:cc:dd:ee:20", name = "Samsung QLED")

        val settings = UserSettings(
            hostModes = mapOf(
                "AA:BB:CC:DD:EE:10" to ControllerMode.DPAD,
                "AA:BB:CC:DD:EE:20" to ControllerMode.TRACKPAD,
            ),
        )

        assertEquals(ControllerMode.DPAD, settings.resolvePreferredMode(desktopHost))
        assertEquals(ControllerMode.TRACKPAD, settings.resolvePreferredMode(samsungTv))

        val presenterSettings = UserSettings(
            hostModes = mapOf("AA:BB:CC:DD:EE:10" to ControllerMode.PRESENTER),
        )
        assertEquals(ControllerMode.PRESENTER, presenterSettings.resolvePreferredMode(desktopHost))
    }

    @Test
    fun scrollDirectionInvertsWheelOnlyWhenReverseScrollEnabled() {
        val standard = UserSettings(reverseScroll = false)
        assertEquals(3, standard.applyScrollDirection(3))
        assertEquals(-4, standard.applyScrollDirection(-4))
        assertEquals(0, standard.applyScrollDirection(0))

        val reversed = UserSettings(reverseScroll = true)
        assertEquals(-3, reversed.applyScrollDirection(3))
        assertEquals(4, reversed.applyScrollDirection(-4))
        assertEquals(0, reversed.applyScrollDirection(0))
    }

    @Test
    fun powerAndSearchActionsMapPerHostProfile() {
        HostProfile.entries.forEach { profile ->
            assertEquals(
                HidCommand.ConsumerKey(HidConstants.CONSUMER_POWER),
                profile.mapAction(RemoteAction.POWER),
            )
        }

        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_A + ('f' - 'a'), HidConstants.MOD_LEFT_CTRL),
            HostProfile.DESKTOP.mapAction(RemoteAction.SEARCH),
        )
        assertEquals(
            HidCommand.ConsumerKey(HidConstants.CONSUMER_AC_SEARCH),
            HostProfile.UNIVERSAL.mapAction(RemoteAction.SEARCH),
        )
        assertEquals(
            HidCommand.ConsumerKey(HidConstants.CONSUMER_AC_SEARCH),
            HostProfile.SAMSUNG_TIZEN.mapAction(RemoteAction.SEARCH),
        )
        assertEquals(
            HidCommand.ConsumerKey(HidConstants.CONSUMER_AC_SEARCH),
            HostProfile.LG_WEBOS.mapAction(RemoteAction.SEARCH),
        )
    }

    @Test
    fun notificationActionsResolveUsingActiveHostProfile() {
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_SPACE),
            BluetoothHidService.resolveNotificationActionCommand(
                BluetoothHidService.ACTION_PLAY_PAUSE,
                HostProfile.SAMSUNG_TIZEN,
            ),
        )
        assertEquals(
            HidCommand.ConsumerKey(HidConstants.CONSUMER_PLAY_PAUSE),
            BluetoothHidService.resolveNotificationActionCommand(
                BluetoothHidService.ACTION_PLAY_PAUSE,
                HostProfile.UNIVERSAL,
            ),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_F8),
            BluetoothHidService.resolveNotificationActionCommand(
                BluetoothHidService.ACTION_MUTE,
                HostProfile.SAMSUNG_TIZEN,
            ),
        )
        assertEquals(
            HidCommand.ConsumerKey(HidConstants.CONSUMER_MUTE),
            BluetoothHidService.resolveNotificationActionCommand(
                BluetoothHidService.ACTION_MUTE,
                HostProfile.UNIVERSAL,
            ),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_F9),
            BluetoothHidService.resolveNotificationActionCommand(
                BluetoothHidService.ACTION_VOLUME_DOWN,
                HostProfile.SAMSUNG_TIZEN,
            ),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_F10),
            BluetoothHidService.resolveNotificationActionCommand(
                BluetoothHidService.ACTION_VOLUME_UP,
                HostProfile.SAMSUNG_TIZEN,
            ),
        )
        assertEquals(
            HidCommand.ConsumerKey(HidConstants.CONSUMER_VOLUME_DOWN),
            BluetoothHidService.resolveNotificationActionCommand(
                BluetoothHidService.ACTION_VOLUME_DOWN,
                HostProfile.DESKTOP,
            ),
        )
        assertEquals(
            HidCommand.ConsumerKey(HidConstants.CONSUMER_VOLUME_UP),
            BluetoothHidService.resolveNotificationActionCommand(
                BluetoothHidService.ACTION_VOLUME_UP,
                HostProfile.DESKTOP,
            ),
        )
        assertNull(
            BluetoothHidService.resolveNotificationActionCommand(
                "com.tutouch.app.action.UNKNOWN",
                HostProfile.UNIVERSAL,
            ),
        )
    }
}
