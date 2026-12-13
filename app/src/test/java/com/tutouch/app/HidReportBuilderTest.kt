package com.tutouch.app

import com.tutouch.app.hid.HidConstants
import com.tutouch.app.hid.HidDescriptor
import com.tutouch.app.hid.HidReportBuilder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HidReportBuilderTest {

    @Test
    fun descriptorHasBalancedCollectionsAndAllThreeReportIds() {
        val desc = HidDescriptor.REPORT_DESCRIPTOR
        assertTrue(desc.isNotEmpty())

        var collectionsOpened = 0
        var collectionsClosed = 0
        val foundReportIds = mutableSetOf<Int>()

        var i = 0
        while (i < desc.size) {
            val opcode = desc[i].toInt() and 0xFF
            when (opcode) {
                0xA1 -> {
                    collectionsOpened++
                    i += 2
                }
                0xC0 -> {
                    collectionsClosed++
                    i += 1
                }
                0x85 -> {
                    foundReportIds += desc[i + 1].toInt() and 0xFF
                    i += 2
                }
                0x26, 0x2A -> i += 3 // 2-byte data items (16-bit logical/usage max)
                else -> i += 2
            }
        }

        assertEquals(collectionsOpened, collectionsClosed)
        assertEquals(
            setOf(
                HidConstants.REPORT_ID_MOUSE,
                HidConstants.REPORT_ID_KEYBOARD,
                HidConstants.REPORT_ID_CONSUMER,
            ),
            foundReportIds,
        )
    }

    @Test
    fun mouseReportEncodesButtonsAndClampsDeltas() {
        val report = HidReportBuilder.mouseReport(
            buttons = HidConstants.MOUSE_BUTTON_LEFT or HidConstants.MOUSE_BUTTON_RIGHT or 0xF0,
            dx = 250,
            dy = -300,
            wheel = 500,
        )

        assertEquals(HidConstants.MOUSE_REPORT_SIZE, report.size)
        assertEquals(0x03.toByte(), report[0])
        assertEquals(127.toByte(), report[1])
        assertEquals((-127).toByte(), report[2])
        assertEquals(127.toByte(), report[3])
    }

    @Test
    fun mouseReleaseReportIsAllZeros() {
        assertArrayEquals(
            byteArrayOf(0, 0, 0, 0),
            HidReportBuilder.mouseReleaseReport(),
        )
    }

    @Test
    fun keyboardReportEnforcesEightBytesAndSixKeyRollover() {
        val report = HidReportBuilder.keyboardReport(
            modifiers = HidConstants.MOD_LEFT_CTRL or HidConstants.MOD_LEFT_SHIFT,
            keyCodes = intArrayOf(0x04, 0x05, 0x06, 0x07, 0x08, 0x09, 0x0A),
        )

        assertEquals(HidConstants.KEYBOARD_REPORT_SIZE, report.size)
        assertArrayEquals(
            byteArrayOf(0x03, 0x00, 0x04, 0x05, 0x06, 0x07, 0x08, 0x09),
            report,
        )
    }

    @Test
    fun keyboardSingleKeyAndReleaseReportsMatchLayout() {
        val single = HidReportBuilder.keyboardSingleKeyReport(
            keyCode = HidConstants.KEY_ENTER,
            modifiers = HidConstants.MOD_LEFT_ALT,
        )
        assertArrayEquals(
            byteArrayOf(HidConstants.MOD_LEFT_ALT.toByte(), 0, HidConstants.KEY_ENTER.toByte(), 0, 0, 0, 0, 0),
            single,
        )
        assertArrayEquals(
            ByteArray(HidConstants.KEYBOARD_REPORT_SIZE),
            HidReportBuilder.keyboardReleaseReport(),
        )
    }

    @Test
    fun consumerReportEncodesLittleEndianSixteenBitUsageIds() {
        val homeReport = HidReportBuilder.consumerReport(HidConstants.CONSUMER_AC_HOME)
        assertEquals(HidConstants.CONSUMER_REPORT_SIZE, homeReport.size)
        assertArrayEquals(byteArrayOf(0x23.toByte(), 0x02.toByte()), homeReport)

        val volUpReport = HidReportBuilder.consumerReport(HidConstants.CONSUMER_VOLUME_UP)
        assertArrayEquals(byteArrayOf(0xE9.toByte(), 0x00.toByte()), volUpReport)

        val clampedHigh = HidReportBuilder.consumerReport(0xFFFF)
        assertArrayEquals(byteArrayOf(0xFF.toByte(), 0x03.toByte()), clampedHigh)

        val clampedLow = HidReportBuilder.consumerReport(-10)
        assertArrayEquals(byteArrayOf(0x00, 0x00), clampedLow)

        assertArrayEquals(byteArrayOf(0x00, 0x00), HidReportBuilder.consumerReleaseReport())
    }
}
