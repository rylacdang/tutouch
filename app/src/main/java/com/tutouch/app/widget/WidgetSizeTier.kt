package com.tutouch.app.widget

/**
 * Responsive layout tiers for the resizable TuTouch home-screen AppWidget.
 */
enum class WidgetSizeTier {
    COMPACT_4X1,
    STANDARD_4X2,
    EXPANDED_4X4;

    companion object {
        const val COMPACT_MAX_HEIGHT_DP = 91
        const val EXPANDED_MIN_HEIGHT_DP = 188

        fun fromDimensions(minWidthDp: Int, minHeightDp: Int): WidgetSizeTier {
            if (minHeightDp <= 0) return STANDARD_4X2
            return when {
                minHeightDp <= COMPACT_MAX_HEIGHT_DP -> COMPACT_4X1
                minHeightDp >= EXPANDED_MIN_HEIGHT_DP -> EXPANDED_4X4
                else -> STANDARD_4X2
            }
        }
    }
}
