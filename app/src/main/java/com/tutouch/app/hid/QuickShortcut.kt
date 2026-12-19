package com.tutouch.app.hid

/**
 * Curated catalog of one-tap USB HID keyboard shortcuts users can assign
 * to the 4 customizable slots at the bottom of KeyboardSheet.
 */
enum class QuickShortcut(
    val id: String,
    val label: String,
    val description: String,
    val keyCode: Int,
    val modifiers: Int,
) {
    ALT_TAB(
        id = "alt_tab",
        label = "Alt+Tab",
        description = "Switch open windows or apps",
        keyCode = HidConstants.KEY_TAB,
        modifiers = HidConstants.MOD_LEFT_ALT,
    ),
    FULLSCREEN(
        id = "f11",
        label = "F11",
        description = "Toggle browser fullscreen",
        keyCode = HidConstants.KEY_F11,
        modifiers = HidConstants.MOD_NONE,
    ),
    CLOSE_TAB(
        id = "ctrl_w",
        label = "Ctrl+W",
        description = "Close current browser tab",
        keyCode = HidConstants.KEY_A + ('w' - 'a'),
        modifiers = HidConstants.MOD_LEFT_CTRL,
    ),
    LOCK_PC(
        id = "win_l",
        label = "Win+L",
        description = "Lock Windows PC",
        keyCode = HidConstants.KEY_A + ('l' - 'a'),
        modifiers = HidConstants.MOD_LEFT_GUI,
    ),
    REOPEN_TAB(
        id = "ctrl_shift_t",
        label = "Reopen",
        description = "Reopen closed tab (Ctrl+Shift+T)",
        keyCode = HidConstants.KEY_A + ('t' - 'a'),
        modifiers = HidConstants.MOD_LEFT_CTRL or HidConstants.MOD_LEFT_SHIFT,
    ),
    CLOSE_APP(
        id = "alt_f4",
        label = "Alt+F4",
        description = "Close active desktop window",
        keyCode = HidConstants.KEY_F4,
        modifiers = HidConstants.MOD_LEFT_ALT,
    ),
    UNDO(
        id = "ctrl_z",
        label = "Undo",
        description = "Undo last action (Ctrl+Z)",
        keyCode = HidConstants.KEY_A + ('z' - 'a'),
        modifiers = HidConstants.MOD_LEFT_CTRL,
    ),
    NEW_TAB(
        id = "ctrl_t",
        label = "New Tab",
        description = "Open new browser tab (Ctrl+T)",
        keyCode = HidConstants.KEY_A + ('t' - 'a'),
        modifiers = HidConstants.MOD_LEFT_CTRL,
    ),
    YT_BACK_10(
        id = "yt_j",
        label = "-10s (J)",
        description = "Rewind 10s in YouTube (J)",
        keyCode = HidConstants.KEY_A + ('j' - 'a'),
        modifiers = HidConstants.MOD_NONE,
    ),
    YT_PLAY_PAUSE(
        id = "yt_k",
        label = "Play (K)",
        description = "Play or pause YouTube (K)",
        keyCode = HidConstants.KEY_A + ('k' - 'a'),
        modifiers = HidConstants.MOD_NONE,
    ),
    YT_FWD_10(
        id = "yt_l",
        label = "+10s (L)",
        description = "Forward 10s in YouTube (L)",
        keyCode = HidConstants.KEY_A + ('l' - 'a'),
        modifiers = HidConstants.MOD_NONE,
    ),
    YT_CAPTIONS(
        id = "yt_c",
        label = "CC (C)",
        description = "Toggle captions in YouTube (C)",
        keyCode = HidConstants.KEY_A + ('c' - 'a'),
        modifiers = HidConstants.MOD_NONE,
    );

    companion object {
        const val SLOT_COUNT = 4

        val DEFAULT_SLOTS: List<QuickShortcut> = listOf(
            ALT_TAB,
            FULLSCREEN,
            CLOSE_TAB,
            LOCK_PC,
        )

        fun fromId(id: String?): QuickShortcut? = entries.firstOrNull { it.id == id }

        fun parseSlots(serialized: String?): List<QuickShortcut> {
            if (serialized.isNullOrBlank()) return DEFAULT_SLOTS
            val tokens = serialized.split(",")
            return List(SLOT_COUNT) { index ->
                fromId(tokens.getOrNull(index)?.trim()) ?: DEFAULT_SLOTS[index]
            }
        }

        fun serializeSlots(slots: List<QuickShortcut>): String =
            List(SLOT_COUNT) { index ->
                (slots.getOrNull(index) ?: DEFAULT_SLOTS[index]).id
            }.joinToString(",")
    }
}
