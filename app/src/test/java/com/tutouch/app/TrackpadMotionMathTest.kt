package com.tutouch.app

import com.tutouch.app.hid.TrackpadMotionMath
import com.tutouch.app.hid.TwoFingerGesture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackpadMotionMathTest {

    @Test
    fun linearModeAlwaysReturnsUnityMultiplier() {
        assertEquals(1.0f, TrackpadMotionMath.accelerationMultiplier(0.5f, false), 0.0001f)
        assertEquals(1.0f, TrackpadMotionMath.accelerationMultiplier(6.0f, false), 0.0001f)
        assertEquals(1.0f, TrackpadMotionMath.accelerationMultiplier(40.0f, false), 0.0001f)
    }

    @Test
    fun accelerationAttenuatesMicroMovesAndBoostsFastFlicksWithCap() {
        val micro = TrackpadMotionMath.accelerationMultiplier(1.0f, true)
        val medium = TrackpadMotionMath.accelerationMultiplier(8.0f, true)
        val fast = TrackpadMotionMath.accelerationMultiplier(18.0f, true)
        val extreme = TrackpadMotionMath.accelerationMultiplier(120.0f, true)

        assertEquals(TrackpadMotionMath.SLOW_PRECISION_SCALE, micro, 0.0001f)
        assertTrue(medium > micro)
        assertTrue(fast > medium)
        assertTrue(fast > 1.0f)
        assertEquals(TrackpadMotionMath.MAX_ACCEL_MULTIPLIER, extreme, 0.0001f)
    }

    @Test
    fun computePointerDeltaSlowIsSteadierAndFastTravelsFartherWhenEnabled() {
        val slowLinear = TrackpadMotionMath.computePointerDelta(
            deltaPxX = 3f,
            deltaPxY = 0f,
            densityScale = 3f,
            sensitivity = 1.6f,
            accelerationEnabled = false,
        )
        val slowAccel = TrackpadMotionMath.computePointerDelta(
            deltaPxX = 3f,
            deltaPxY = 0f,
            densityScale = 3f,
            sensitivity = 1.6f,
            accelerationEnabled = true,
        )
        assertTrue(slowAccel.dx < slowLinear.dx)

        val fastLinear = TrackpadMotionMath.computePointerDelta(
            deltaPxX = 60f,
            deltaPxY = 0f,
            densityScale = 3f,
            sensitivity = 1.6f,
            accelerationEnabled = false,
        )
        val fastAccel = TrackpadMotionMath.computePointerDelta(
            deltaPxX = 60f,
            deltaPxY = 0f,
            densityScale = 3f,
            sensitivity = 1.6f,
            accelerationEnabled = true,
        )
        assertTrue(fastAccel.dx > fastLinear.dx)
    }

    @Test
    fun twoFingerGestureRemainsUndecidedBelowThreshold() {
        assertEquals(
            TwoFingerGesture.UNDECIDED,
            TrackpadMotionMath.decideTwoFingerGesture(
                absSpanTravelDp = 4.0f,
                absScrollTravelDp = 5.0f,
            ),
        )
    }

    @Test
    fun twoFingerGestureLocksToPinchWhenSpanDominates() {
        assertEquals(
            TwoFingerGesture.PINCH,
            TrackpadMotionMath.decideTwoFingerGesture(
                absSpanTravelDp = 16.0f,
                absScrollTravelDp = 4.0f,
            ),
        )
    }

    @Test
    fun slightSingleFingerLeadBelowPinchThresholdDoesNotFalseLockToPinch() {
        assertEquals(
            TwoFingerGesture.UNDECIDED,
            TrackpadMotionMath.decideTwoFingerGesture(
                absSpanTravelDp = 10.0f,
                absScrollTravelDp = 1.0f,
                absHorizontalTravelDp = 5.0f,
                horizontalScrollEnabled = true,
            ),
        )
    }

    @Test
    fun twoFingerGestureLocksToScrollForParallelDragEvenWithMinorFingerDrift() {
        assertEquals(
            TwoFingerGesture.SCROLL,
            TrackpadMotionMath.decideTwoFingerGesture(
                absSpanTravelDp = 5.0f,
                absScrollTravelDp = 10.0f,
            ),
        )
        assertEquals(
            TwoFingerGesture.SCROLL,
            TrackpadMotionMath.decideTwoFingerGesture(
                absSpanTravelDp = 9.0f,
                absScrollTravelDp = 8.5f,
            ),
        )
    }

    @Test
    fun twoFingerGestureLocksToHorizontalScrollWhenHorizontalDragDominates() {
        assertEquals(
            TwoFingerGesture.HORIZONTAL_SCROLL,
            TrackpadMotionMath.decideTwoFingerGesture(
                absSpanTravelDp = 3.0f,
                absScrollTravelDp = 4.0f,
                absHorizontalTravelDp = 12.0f,
                horizontalScrollEnabled = true,
            ),
        )
    }

    @Test
    fun twoFingerGestureIgnoresHorizontalScrollWhenToggleIsDisabled() {
        assertEquals(
            TwoFingerGesture.UNDECIDED,
            TrackpadMotionMath.decideTwoFingerGesture(
                absSpanTravelDp = 2.0f,
                absScrollTravelDp = 3.0f,
                absHorizontalTravelDp = 14.0f,
                horizontalScrollEnabled = false,
            ),
        )
        assertEquals(
            TwoFingerGesture.SCROLL,
            TrackpadMotionMath.decideTwoFingerGesture(
                absSpanTravelDp = 2.0f,
                absScrollTravelDp = 9.0f,
                absHorizontalTravelDp = 18.0f,
                horizontalScrollEnabled = false,
            ),
        )
    }

    @Test
    fun pinchStillWinsOverHorizontalTravelWhenSpanDominates() {
        assertEquals(
            TwoFingerGesture.PINCH,
            TrackpadMotionMath.decideTwoFingerGesture(
                absSpanTravelDp = 16.0f,
                absScrollTravelDp = 2.0f,
                absHorizontalTravelDp = 10.0f,
                horizontalScrollEnabled = true,
            ),
        )
    }
}
