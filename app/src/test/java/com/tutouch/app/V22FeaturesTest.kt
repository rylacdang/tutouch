package com.tutouch.app

import com.tutouch.app.bluetooth.BondedHost
import com.tutouch.app.data.KeyboardEntryMode
import com.tutouch.app.data.UserSettings
import com.tutouch.app.data.VibrationStrength
import com.tutouch.app.update.ApkUpdater
import com.tutouch.app.update.SemVerComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V22FeaturesTest {

    @Test
    fun semVerComparatorHandlesVPrefixMultiDigitAndPrereleases() {
        assertTrue(SemVerComparator.isNewerVersion("v2.2.0", "2.1.0"))
        assertTrue(SemVerComparator.isNewerVersion("2.10.0", "2.2.0"))
        assertTrue(SemVerComparator.isNewerVersion("v3.0.0", "2.9.9"))
        assertTrue(SemVerComparator.isNewerVersion("2.2.0", "2.2.0-rc.1"))
        assertTrue(SemVerComparator.isNewerVersion("2.2.0-beta.2", "2.2.0-beta.1"))
        assertTrue(SemVerComparator.isNewerVersion("2.2.0-rc.1", "2.2.0-beta.9"))

        assertFalse(SemVerComparator.isNewerVersion("v2.2.0", "2.2.0"))
        assertFalse(SemVerComparator.isNewerVersion("2.2", "2.2.0"))
        assertFalse(SemVerComparator.isNewerVersion("2.2.0+build42", "2.2.0"))
        assertFalse(SemVerComparator.isNewerVersion("v2.1.9", "2.2.0"))
        assertFalse(SemVerComparator.isNewerVersion("2.2.0-rc.1", "2.2.0"))
        assertFalse(SemVerComparator.isNewerVersion(null, "2.2.0"))
        assertFalse(SemVerComparator.isNewerVersion("not-a-version", "2.2.0"))
        assertFalse(SemVerComparator.isNewerVersion("2.3.0", ""))
    }

    @Test
    fun apkUpdaterExtractsValidSha256Digests() {
        val sampleHash = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
        assertEquals(
            sampleHash,
            ApkUpdater.extractExpectedSha256("${sampleHash.uppercase()}  tutouch-v2.2.0.apk\n"),
        )
        assertEquals(sampleHash, ApkUpdater.extractExpectedSha256(sampleHash))
        assertNull(ApkUpdater.extractExpectedSha256("too-short-hash tutouch.apk"))
        assertNull(ApkUpdater.extractExpectedSha256(""))
        assertNull(ApkUpdater.extractExpectedSha256(null))
    }

    @Test
    fun vibrationStrengthParsesMigratesLegacyFlagAndScalesMonotonically() {
        VibrationStrength.entries.forEach { strength ->
            assertEquals(strength, VibrationStrength.fromId(strength.id))
        }
        assertNull(VibrationStrength.fromId("ultra"))

        // Legacy migration from boolean hapticFeedback
        assertEquals(VibrationStrength.OFF, VibrationStrength.resolve(null, false))
        assertEquals(VibrationStrength.LIGHT, VibrationStrength.resolve(null, true))
        assertEquals(VibrationStrength.LIGHT, VibrationStrength.resolve(null, null))
        assertEquals(VibrationStrength.STRONG, VibrationStrength.resolve("strong", false))

        assertFalse(VibrationStrength.OFF.isEnabled)
        assertTrue(VibrationStrength.LIGHT.isEnabled)
        assertTrue(VibrationStrength.LIGHT.durationMs < VibrationStrength.MEDIUM.durationMs)
        assertTrue(VibrationStrength.MEDIUM.durationMs < VibrationStrength.STRONG.durationMs)
        assertTrue(VibrationStrength.LIGHT.amplitude < VibrationStrength.MEDIUM.amplitude)
        assertTrue(VibrationStrength.MEDIUM.amplitude < VibrationStrength.STRONG.amplitude)
    }

    @Test
    fun customDeviceNicknamesResolveCaseInsensitivelyWithFallback() {
        val tv = BondedHost(name = "[TV] Samsung AU7000 55 TV", address = "aa:bb:cc:dd:ee:01")
        val laptop = BondedHost(name = "DESKTOP-0577VEE", address = "aa:bb:cc:dd:ee:02")

        val settings = UserSettings(
            lastHostAddress = "aa:bb:cc:dd:ee:01",
            lastHostName = tv.name,
            hostNicknames = mapOf(
                "AA:BB:CC:DD:EE:01" to "Living Room TV",
                "AA:BB:CC:DD:EE:02" to "   ",
            ),
        )

        assertEquals("Living Room TV", settings.resolveDisplayName(tv))
        assertEquals("DESKTOP-0577VEE", settings.resolveDisplayName(laptop))
        assertEquals("Living Room TV", settings.resolveLastHostDisplayName())
        assertEquals(
            "Fallback Name",
            settings.resolveDisplayName("11:22:33:44:55:66", "Fallback Name"),
        )
    }

    @Test
    fun keyboardEntryModeAndV22UserSettingsDefaultsMatchSpec() {
        KeyboardEntryMode.entries.forEach { mode ->
            assertEquals(mode, KeyboardEntryMode.fromId(mode.id))
        }
        assertEquals(KeyboardEntryMode.LIVE, KeyboardEntryMode.fromId(null))
        assertEquals(KeyboardEntryMode.LIVE, KeyboardEntryMode.fromId("unknown"))

        val defaults = UserSettings()
        assertEquals(VibrationStrength.LIGHT, defaults.vibrationStrength)
        assertTrue(defaults.hapticFeedback)
        assertFalse(defaults.buttonClickSound)
        assertTrue(defaults.autoCheckUpdates)
        assertFalse(defaults.autoOpenSoftKeyboard)
        assertEquals(KeyboardEntryMode.LIVE, defaults.lastKeyboardMode)
        assertTrue(defaults.hostNicknames.isEmpty())
    }
}
