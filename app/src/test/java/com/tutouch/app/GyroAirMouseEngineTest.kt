package com.tutouch.app

import com.tutouch.app.sensor.GyroFilter
import com.tutouch.app.sensor.GyroMouseDelta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GyroAirMouseEngineTest {

    @Test
    fun motionWithinDeadzoneProducesZeroDelta() {
        val filter = GyroFilter()
        repeat(10) {
            val delta = filter.process(
                gyroX = 0.03f,
                gyroY = -0.02f,
                gyroZ = 0.04f,
                sensitivity = 2.0f,
            )
            assertEquals(GyroMouseDelta(0, 0), delta)
        }
    }

    @Test
    fun yawAndPitchDirectionsMapToExpectedCursorSigns() {
        val rightFilter = GyroFilter()
        // Sweeping right produces negative gyroZ -> positive dx
        val rightDelta = rightFilter.process(gyroX = 0f, gyroY = 0f, gyroZ = -1.2f, sensitivity = 1.5f)
        assertTrue("Expected positive dx when turning right, got ${rightDelta.dx}", rightDelta.dx > 0)
        assertEquals(0, rightDelta.dy)

        val leftFilter = GyroFilter()
        val leftDelta = leftFilter.process(gyroX = 0f, gyroY = 0f, gyroZ = 1.2f, sensitivity = 1.5f)
        assertTrue("Expected negative dx when turning left, got ${leftDelta.dx}", leftDelta.dx < 0)

        val upFilter = GyroFilter()
        // Tilting nose up produces positive gyroX -> negative screen dy
        val upDelta = upFilter.process(gyroX = 1.2f, gyroY = 0f, gyroZ = 0f, sensitivity = 1.5f)
        assertTrue("Expected negative dy when tilting up, got ${upDelta.dy}", upDelta.dy < 0)

        val downFilter = GyroFilter()
        val downDelta = downFilter.process(gyroX = -1.2f, gyroY = 0f, gyroZ = 0f, sensitivity = 1.5f)
        assertTrue("Expected positive dy when tilting down, got ${downDelta.dy}", downDelta.dy > 0)
    }

    @Test
    fun lowPassSmoothingRampsUpGraduallyUnderConstantRotation() {
        val filter = GyroFilter()
        val first = filter.process(gyroX = 0f, gyroY = 0f, gyroZ = -1.0f, sensitivity = 1.5f)
        val second = filter.process(gyroX = 0f, gyroY = 0f, gyroZ = -1.0f, sensitivity = 1.5f)
        val third = filter.process(gyroX = 0f, gyroY = 0f, gyroZ = -1.0f, sensitivity = 1.5f)

        assertTrue("Expected smooth ramp-up: $first -> $second -> $third", first.dx < second.dx && second.dx <= third.dx)
    }

    @Test
    fun extremeVelocityClampsStrictlyWithinHidByteRange() {
        val filter = GyroFilter()
        val positiveSpike = filter.process(gyroX = -100f, gyroY = 0f, gyroZ = -100f, sensitivity = 4.0f)
        assertEquals(127, positiveSpike.dx)
        assertEquals(127, positiveSpike.dy)

        filter.reset()
        val negativeSpike = filter.process(gyroX = 100f, gyroY = 0f, gyroZ = 100f, sensitivity = 4.0f)
        assertEquals(-127, negativeSpike.dx)
        assertEquals(-127, negativeSpike.dy)
    }

    @Test
    fun resetClearsSmoothingMomentumAndAccumulators() {
        val filter = GyroFilter()
        filter.process(gyroX = 1.5f, gyroY = 0f, gyroZ = -1.5f, sensitivity = 2.0f)
        filter.reset()

        val afterReset = filter.process(gyroX = 0f, gyroY = 0f, gyroZ = 0f, sensitivity = 2.0f)
        assertEquals(GyroMouseDelta(0, 0), afterReset)
    }
}
