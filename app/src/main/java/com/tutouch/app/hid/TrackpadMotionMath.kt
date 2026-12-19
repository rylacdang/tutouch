package com.tutouch.app.hid

import kotlin.math.hypot

data class PointerDelta(
    val dx: Float,
    val dy: Float,
)

enum class TwoFingerGesture {
    UNDECIDED,
    SCROLL,
    HORIZONTAL_SCROLL,
    PINCH,
}

/**
 * Pure, JVM-testable motion math for trackpad cursor acceleration and
 * two-finger vertical/horizontal scroll vs pinch-to-zoom gesture discrimination.
 */
object TrackpadMotionMath {
    const val DEFAULT_POINTER_BASE_GAIN = 1.45f
    const val SLOW_SPEED_DP_THRESHOLD = 2.5f
    const val ACCEL_RAMP_DP = 14.0f
    const val SLOW_PRECISION_SCALE = 0.78f
    const val MAX_ACCEL_MULTIPLIER = 2.33f
    const val GESTURE_LOCK_THRESHOLD_DP = 8.0f
    const val PINCH_LOCK_THRESHOLD_DP = 14.0f
    const val PINCH_DOMINANCE_RATIO = 1.35f
    const val HORIZONTAL_DOMINANCE_RATIO = 1.25f

    fun accelerationMultiplier(
        speedDp: Float,
        accelerationEnabled: Boolean,
    ): Float {
        if (!accelerationEnabled) return 1.0f
        if (speedDp <= SLOW_SPEED_DP_THRESHOLD) return SLOW_PRECISION_SCALE

        val ramp = ((speedDp - SLOW_SPEED_DP_THRESHOLD) / ACCEL_RAMP_DP)
            .coerceIn(0f, 1.35f)
        return (SLOW_PRECISION_SCALE + ramp * 1.15f)
            .coerceIn(SLOW_PRECISION_SCALE, MAX_ACCEL_MULTIPLIER)
    }

    fun computePointerDelta(
        deltaPxX: Float,
        deltaPxY: Float,
        densityScale: Float,
        sensitivity: Float,
        accelerationEnabled: Boolean,
        baseGain: Float = DEFAULT_POINTER_BASE_GAIN,
    ): PointerDelta {
        val safeDensity = densityScale.coerceAtLeast(1f)
        val deltaDpX = deltaPxX / safeDensity
        val deltaDpY = deltaPxY / safeDensity
        val speedDp = hypot(deltaDpX, deltaDpY)
        val multiplier = accelerationMultiplier(speedDp, accelerationEnabled)
        val effectiveGain = sensitivity * baseGain * multiplier
        return PointerDelta(
            dx = deltaDpX * effectiveGain,
            dy = deltaDpY * effectiveGain,
        )
    }

    fun decideTwoFingerGesture(
        absSpanTravelDp: Float,
        absScrollTravelDp: Float,
        absHorizontalTravelDp: Float = 0f,
        horizontalScrollEnabled: Boolean = true,
    ): TwoFingerGesture {
        val effectiveHorizontalDp = if (horizontalScrollEnabled) absHorizontalTravelDp else 0f
        val maxScrollTravelDp = maxOf(absScrollTravelDp, effectiveHorizontalDp)
        val meetsPinchThreshold = absSpanTravelDp >= PINCH_LOCK_THRESHOLD_DP
        val meetsScrollThreshold = maxScrollTravelDp >= GESTURE_LOCK_THRESHOLD_DP

        if (!meetsPinchThreshold && !meetsScrollThreshold) {
            return TwoFingerGesture.UNDECIDED
        }
        if (meetsPinchThreshold && absSpanTravelDp > maxScrollTravelDp * PINCH_DOMINANCE_RATIO) {
            return TwoFingerGesture.PINCH
        }
        if (!meetsScrollThreshold) {
            return TwoFingerGesture.UNDECIDED
        }
        return if (horizontalScrollEnabled &&
            absHorizontalTravelDp > absScrollTravelDp * HORIZONTAL_DOMINANCE_RATIO
        ) {
            TwoFingerGesture.HORIZONTAL_SCROLL
        } else {
            TwoFingerGesture.SCROLL
        }
    }
}
