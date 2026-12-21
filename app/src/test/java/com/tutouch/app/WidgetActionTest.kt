package com.tutouch.app

import com.tutouch.app.bluetooth.BluetoothHidService
import com.tutouch.app.hid.HidCommand
import com.tutouch.app.hid.HidConstants
import com.tutouch.app.hid.HostProfile
import com.tutouch.app.hid.RemoteAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetActionTest {

    @Test
    fun resolveRemoteActionCommandMapsDpadAndNavigationForSamsungTizen() {
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_UP_ARROW),
            BluetoothHidService.resolveRemoteActionCommand(RemoteAction.DPAD_UP.name, HostProfile.SAMSUNG_TIZEN),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_ENTER),
            BluetoothHidService.resolveRemoteActionCommand(RemoteAction.OK.name, HostProfile.SAMSUNG_TIZEN),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_ESCAPE),
            BluetoothHidService.resolveRemoteActionCommand(RemoteAction.BACK.name, HostProfile.SAMSUNG_TIZEN),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_F5),
            BluetoothHidService.resolveRemoteActionCommand(RemoteAction.HOME.name, HostProfile.SAMSUNG_TIZEN),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_SPACE),
            BluetoothHidService.resolveRemoteActionCommand(RemoteAction.PLAY_PAUSE.name, HostProfile.SAMSUNG_TIZEN),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_F8),
            BluetoothHidService.resolveRemoteActionCommand(RemoteAction.MUTE.name, HostProfile.SAMSUNG_TIZEN),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_F9),
            BluetoothHidService.resolveRemoteActionCommand(RemoteAction.VOLUME_DOWN.name, HostProfile.SAMSUNG_TIZEN),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_F10),
            BluetoothHidService.resolveRemoteActionCommand(RemoteAction.VOLUME_UP.name, HostProfile.SAMSUNG_TIZEN),
        )
    }

    @Test
    fun resolveRemoteActionCommandMapsUniversalAndDesktopProfiles() {
        assertEquals(
            HidCommand.ConsumerKey(HidConstants.CONSUMER_AC_BACK),
            BluetoothHidService.resolveRemoteActionCommand(RemoteAction.BACK.name, HostProfile.UNIVERSAL),
        )
        assertEquals(
            HidCommand.ConsumerKey(HidConstants.CONSUMER_AC_HOME),
            BluetoothHidService.resolveRemoteActionCommand(RemoteAction.HOME.name, HostProfile.UNIVERSAL),
        )
        assertEquals(
            HidCommand.ConsumerKey(HidConstants.CONSUMER_PLAY_PAUSE),
            BluetoothHidService.resolveRemoteActionCommand(RemoteAction.PLAY_PAUSE.name, HostProfile.DESKTOP),
        )
        assertEquals(
            HidCommand.KeyboardKey(HidConstants.KEY_A + ('f' - 'a'), HidConstants.MOD_LEFT_CTRL),
            BluetoothHidService.resolveRemoteActionCommand(RemoteAction.SEARCH.name, HostProfile.DESKTOP),
        )
    }

    @Test
    fun resolveRemoteActionCommandRejectsNullBlankAndUnknownActions() {
        assertNull(BluetoothHidService.resolveRemoteActionCommand(null, HostProfile.UNIVERSAL))
        assertNull(BluetoothHidService.resolveRemoteActionCommand("", HostProfile.UNIVERSAL))
        assertNull(BluetoothHidService.resolveRemoteActionCommand("NOT_A_REAL_ACTION", HostProfile.UNIVERSAL))
    }

    @Test
    fun legacyNotificationActionsRemainCompatible() {
        assertEquals(
            HostProfile.SAMSUNG_TIZEN.mapAction(RemoteAction.PLAY_PAUSE),
            BluetoothHidService.resolveNotificationActionCommand(
                BluetoothHidService.ACTION_PLAY_PAUSE,
                HostProfile.SAMSUNG_TIZEN,
            ),
        )
        assertEquals(
            HostProfile.UNIVERSAL.mapAction(RemoteAction.MUTE),
            BluetoothHidService.resolveNotificationActionCommand(
                BluetoothHidService.ACTION_MUTE,
                HostProfile.UNIVERSAL,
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
