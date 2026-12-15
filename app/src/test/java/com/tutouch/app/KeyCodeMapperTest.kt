package com.tutouch.app

import com.tutouch.app.hid.HidConstants
import com.tutouch.app.hid.KeyCodeMapper
import com.tutouch.app.hid.KeyStroke
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeyCodeMapperTest {

    @Test
    fun mapsLowercaseAndUppercaseLettersWithShiftModifier() {
        assertEquals(KeyStroke(HidConstants.KEY_A, HidConstants.MOD_NONE), KeyCodeMapper.mapChar('a'))
        assertEquals(KeyStroke(HidConstants.KEY_A + 25, HidConstants.MOD_NONE), KeyCodeMapper.mapChar('z'))
        assertEquals(KeyStroke(HidConstants.KEY_A, HidConstants.MOD_LEFT_SHIFT), KeyCodeMapper.mapChar('A'))
        assertEquals(KeyStroke(HidConstants.KEY_A + 25, HidConstants.MOD_LEFT_SHIFT), KeyCodeMapper.mapChar('Z'))
    }

    @Test
    fun mapsDigitsAndShiftedNumberRowSymbols() {
        assertEquals(KeyStroke(HidConstants.KEY_1, HidConstants.MOD_NONE), KeyCodeMapper.mapChar('1'))
        assertEquals(KeyStroke(HidConstants.KEY_0, HidConstants.MOD_NONE), KeyCodeMapper.mapChar('0'))
        assertEquals(KeyStroke(HidConstants.KEY_1, HidConstants.MOD_LEFT_SHIFT), KeyCodeMapper.mapChar('!'))
        assertEquals(KeyStroke(HidConstants.KEY_1 + 1, HidConstants.MOD_LEFT_SHIFT), KeyCodeMapper.mapChar('@'))
        assertEquals(KeyStroke(HidConstants.KEY_0, HidConstants.MOD_LEFT_SHIFT), KeyCodeMapper.mapChar(')'))
    }

    @Test
    fun mapsPunctuationAndControlCharacters() {
        assertEquals(KeyStroke(HidConstants.KEY_SPACE), KeyCodeMapper.mapChar(' '))
        assertEquals(KeyStroke(HidConstants.KEY_ENTER), KeyCodeMapper.mapChar('\n'))
        assertEquals(KeyStroke(HidConstants.KEY_TAB), KeyCodeMapper.mapChar('\t'))
        assertEquals(KeyStroke(HidConstants.KEY_SLASH), KeyCodeMapper.mapChar('/'))
        assertEquals(KeyStroke(HidConstants.KEY_SLASH, HidConstants.MOD_LEFT_SHIFT), KeyCodeMapper.mapChar('?'))
        assertEquals(KeyStroke(HidConstants.KEY_SEMICOLON, HidConstants.MOD_LEFT_SHIFT), KeyCodeMapper.mapChar(':'))
        assertEquals(KeyStroke(HidConstants.KEY_MINUS, HidConstants.MOD_LEFT_SHIFT), KeyCodeMapper.mapChar('_'))
    }

    @Test
    fun skipsUnsupportedCharactersSafelyInBatchMapping() {
        assertNull(KeyCodeMapper.mapChar('✓'))
        val strokes = KeyCodeMapper.mapText("Hi!✓")
        assertEquals(
            listOf(
                KeyStroke(HidConstants.KEY_A + 7, HidConstants.MOD_LEFT_SHIFT),
                KeyStroke(HidConstants.KEY_A + 8, HidConstants.MOD_NONE),
                KeyStroke(HidConstants.KEY_1, HidConstants.MOD_LEFT_SHIFT),
            ),
            strokes,
        )
    }

    @Test
    fun mapsNumpadDigitsToTopRowHidCodesAndRejectsOutOfRange() {
        for (digit in 1..9) {
            assertEquals(HidConstants.KEY_1 + (digit - 1), KeyCodeMapper.mapDigit(digit))
        }
        assertEquals(HidConstants.KEY_0, KeyCodeMapper.mapDigit(0))
        assertNull(KeyCodeMapper.mapDigit(-1))
        assertNull(KeyCodeMapper.mapDigit(10))
    }
}
