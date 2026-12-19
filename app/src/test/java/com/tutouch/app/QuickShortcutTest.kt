package com.tutouch.app

import com.tutouch.app.hid.HidConstants
import com.tutouch.app.hid.QuickShortcut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickShortcutTest {

    @Test
    fun fromIdResolvesAllCatalogShortcutsAndRejectsUnknown() {
        QuickShortcut.entries.forEach { shortcut ->
            assertEquals(shortcut, QuickShortcut.fromId(shortcut.id))
        }
        assertNull(QuickShortcut.fromId("unknown_shortcut"))
        assertNull(QuickShortcut.fromId(null))
    }

    @Test
    fun parseSlotsFallsBackToDefaultsForBlankPartialOrInvalidInput() {
        assertEquals(QuickShortcut.DEFAULT_SLOTS, QuickShortcut.parseSlots(null))
        assertEquals(QuickShortcut.DEFAULT_SLOTS, QuickShortcut.parseSlots(""))
        assertEquals(QuickShortcut.DEFAULT_SLOTS, QuickShortcut.parseSlots("   "))

        assertEquals(
            listOf(
                QuickShortcut.YT_BACK_10,
                QuickShortcut.DEFAULT_SLOTS[1],
                QuickShortcut.YT_FWD_10,
                QuickShortcut.DEFAULT_SLOTS[3],
            ),
            QuickShortcut.parseSlots("yt_j, invalid_id, yt_l"),
        )
    }

    @Test
    fun serializeAndParseRoundTripPreservesExactFourSlots() {
        val custom = listOf(
            QuickShortcut.REOPEN_TAB,
            QuickShortcut.YT_BACK_10,
            QuickShortcut.YT_PLAY_PAUSE,
            QuickShortcut.YT_FWD_10,
        )
        val encoded = QuickShortcut.serializeSlots(custom)
        assertEquals("ctrl_shift_t,yt_j,yt_k,yt_l", encoded)
        assertEquals(custom, QuickShortcut.parseSlots(encoded))
    }

    @Test
    fun multiModifierAndYoutubeShortcutsMapExpectedHidCodes() {
        assertEquals(
            HidConstants.MOD_LEFT_CTRL or HidConstants.MOD_LEFT_SHIFT,
            QuickShortcut.REOPEN_TAB.modifiers,
        )
        assertEquals(HidConstants.KEY_A + ('t' - 'a'), QuickShortcut.REOPEN_TAB.keyCode)

        assertEquals(HidConstants.MOD_NONE, QuickShortcut.YT_PLAY_PAUSE.modifiers)
        assertEquals(HidConstants.KEY_A + ('k' - 'a'), QuickShortcut.YT_PLAY_PAUSE.keyCode)
    }
}
