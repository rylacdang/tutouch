package com.tutouch.app.hid

data class KeyStroke(
    val keyCode: Int,
    val modifiers: Int = HidConstants.MOD_NONE,
)

/**
 * Translates US ANSI printable ASCII characters and common control characters
 * into USB HID keyboard scancodes + modifier masks.
 */
object KeyCodeMapper {
    fun mapChar(char: Char): KeyStroke? = when (char) {
        in 'a'..'z' -> KeyStroke(HidConstants.KEY_A + (char - 'a'))
        in 'A'..'Z' -> KeyStroke(HidConstants.KEY_A + (char - 'A'), HidConstants.MOD_LEFT_SHIFT)
        in '1'..'9' -> KeyStroke(HidConstants.KEY_1 + (char - '1'))
        '0' -> KeyStroke(HidConstants.KEY_0)
        '\n', '\r' -> KeyStroke(HidConstants.KEY_ENTER)
        '\t' -> KeyStroke(HidConstants.KEY_TAB)
        ' ' -> KeyStroke(HidConstants.KEY_SPACE)

        // Unshifted punctuation
        '-' -> KeyStroke(HidConstants.KEY_MINUS)
        '=' -> KeyStroke(HidConstants.KEY_EQUAL)
        '[' -> KeyStroke(HidConstants.KEY_LEFT_BRACKET)
        ']' -> KeyStroke(HidConstants.KEY_RIGHT_BRACKET)
        '\\' -> KeyStroke(HidConstants.KEY_BACKSLASH)
        ';' -> KeyStroke(HidConstants.KEY_SEMICOLON)
        '\'' -> KeyStroke(HidConstants.KEY_APOSTROPHE)
        '`' -> KeyStroke(HidConstants.KEY_GRAVE)
        ',' -> KeyStroke(HidConstants.KEY_COMMA)
        '.' -> KeyStroke(HidConstants.KEY_PERIOD)
        '/' -> KeyStroke(HidConstants.KEY_SLASH)

        // Shifted number-row symbols
        '!' -> KeyStroke(HidConstants.KEY_1, HidConstants.MOD_LEFT_SHIFT)
        '@' -> KeyStroke(HidConstants.KEY_1 + 1, HidConstants.MOD_LEFT_SHIFT)
        '#' -> KeyStroke(HidConstants.KEY_1 + 2, HidConstants.MOD_LEFT_SHIFT)
        '$' -> KeyStroke(HidConstants.KEY_1 + 3, HidConstants.MOD_LEFT_SHIFT)
        '%' -> KeyStroke(HidConstants.KEY_1 + 4, HidConstants.MOD_LEFT_SHIFT)
        '^' -> KeyStroke(HidConstants.KEY_1 + 5, HidConstants.MOD_LEFT_SHIFT)
        '&' -> KeyStroke(HidConstants.KEY_1 + 6, HidConstants.MOD_LEFT_SHIFT)
        '*' -> KeyStroke(HidConstants.KEY_1 + 7, HidConstants.MOD_LEFT_SHIFT)
        '(' -> KeyStroke(HidConstants.KEY_1 + 8, HidConstants.MOD_LEFT_SHIFT)
        ')' -> KeyStroke(HidConstants.KEY_0, HidConstants.MOD_LEFT_SHIFT)

        // Shifted punctuation
        '_' -> KeyStroke(HidConstants.KEY_MINUS, HidConstants.MOD_LEFT_SHIFT)
        '+' -> KeyStroke(HidConstants.KEY_EQUAL, HidConstants.MOD_LEFT_SHIFT)
        '{' -> KeyStroke(HidConstants.KEY_LEFT_BRACKET, HidConstants.MOD_LEFT_SHIFT)
        '}' -> KeyStroke(HidConstants.KEY_RIGHT_BRACKET, HidConstants.MOD_LEFT_SHIFT)
        '|' -> KeyStroke(HidConstants.KEY_BACKSLASH, HidConstants.MOD_LEFT_SHIFT)
        ':' -> KeyStroke(HidConstants.KEY_SEMICOLON, HidConstants.MOD_LEFT_SHIFT)
        '"' -> KeyStroke(HidConstants.KEY_APOSTROPHE, HidConstants.MOD_LEFT_SHIFT)
        '~' -> KeyStroke(HidConstants.KEY_GRAVE, HidConstants.MOD_LEFT_SHIFT)
        '<' -> KeyStroke(HidConstants.KEY_COMMA, HidConstants.MOD_LEFT_SHIFT)
        '>' -> KeyStroke(HidConstants.KEY_PERIOD, HidConstants.MOD_LEFT_SHIFT)
        '?' -> KeyStroke(HidConstants.KEY_SLASH, HidConstants.MOD_LEFT_SHIFT)

        else -> null
    }

    fun mapDigit(digit: Int): Int? = when (digit) {
        in 1..9 -> HidConstants.KEY_1 + (digit - 1)
        0 -> HidConstants.KEY_0
        else -> null
    }

    fun mapText(text: String): List<KeyStroke> = text.mapNotNull(::mapChar)
}
