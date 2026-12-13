package com.tutouch.app.hid

object HidReportBuilder {
    private const val MIN_DELTA = -127
    private const val MAX_DELTA = 127

    /**
     * Builds a 4-byte mouse report: [buttons, dx, dy, wheel].
     * Relative deltas are clamped strictly to -127..127 per HID descriptor limits.
     */
    fun mouseReport(
        buttons: Int = HidConstants.MOUSE_BUTTON_NONE,
        dx: Int = 0,
        dy: Int = 0,
        wheel: Int = 0,
    ): ByteArray = byteArrayOf(
        (buttons and 0x07).toByte(),
        dx.coerceIn(MIN_DELTA, MAX_DELTA).toByte(),
        dy.coerceIn(MIN_DELTA, MAX_DELTA).toByte(),
        wheel.coerceIn(MIN_DELTA, MAX_DELTA).toByte(),
    )

    fun mouseReleaseReport(): ByteArray = mouseReport()

    /**
     * Builds an 8-byte boot keyboard report: [modifiers, 0x00, k1, k2, k3, k4, k5, k6].
     */
    fun keyboardReport(
        modifiers: Int = HidConstants.MOD_NONE,
        keyCodes: IntArray = intArrayOf(),
    ): ByteArray {
        val report = ByteArray(HidConstants.KEYBOARD_REPORT_SIZE)
        report[0] = (modifiers and 0xFF).toByte()
        report[1] = 0x00
        val count = minOf(keyCodes.size, 6)
        for (i in 0 until count) {
            report[2 + i] = (keyCodes[i] and 0xFF).toByte()
        }
        return report
    }

    fun keyboardSingleKeyReport(
        keyCode: Int,
        modifiers: Int = HidConstants.MOD_NONE,
    ): ByteArray = keyboardReport(
        modifiers = modifiers,
        keyCodes = if (keyCode == HidConstants.KEY_NONE) intArrayOf() else intArrayOf(keyCode),
    )

    fun keyboardReleaseReport(): ByteArray = ByteArray(HidConstants.KEYBOARD_REPORT_SIZE)

    /**
     * Builds a 2-byte little-endian Consumer Control report for Usage Page 0x0C.
     */
    fun consumerReport(usageId: Int): ByteArray {
        val clamped = usageId.coerceIn(0, 0x03FF)
        return byteArrayOf(
            (clamped and 0xFF).toByte(),
            ((clamped ushr 8) and 0xFF).toByte(),
        )
    }

    fun consumerReleaseReport(): ByteArray = ByteArray(HidConstants.CONSUMER_REPORT_SIZE)
}
