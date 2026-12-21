package com.tutouch.app.widget

import androidx.annotation.DrawableRes
import com.tutouch.app.R
import com.tutouch.app.data.AppThemeMode

/**
 * Selectable visual styles for each TuTouch home-screen widget instance.
 */
enum class WidgetStyle(
    val id: String,
    val label: String,
) {
    MATCH_APP("match_app", "Match App"),
    DARK("dark", "Dark"),
    LIGHT("light", "White"),
    GLASS_DARK("glass_dark", "Glass Dark"),
    GLASS_LIGHT("glass_light", "Glass Light");

    companion object {
        fun fromId(id: String?): WidgetStyle =
            entries.firstOrNull { it.id == id } ?: MATCH_APP
    }
}

data class WidgetPalette(
    @DrawableRes val rootBgRes: Int,
    @DrawableRes val rockerBgRes: Int,
    @DrawableRes val rockerHalfBgRes: Int,
    @DrawableRes val circleKeyBgRes: Int,
    @DrawableRes val sandCircleBgRes: Int,
    @DrawableRes val dpadDishBgRes: Int,
    @DrawableRes val primaryCircleBgRes: Int,
    @DrawableRes val chipConnectBgRes: Int,
    @DrawableRes val chipDisconnectBgRes: Int,
    val hostNameColor: Int,
    val statusConnectedColor: Int,
    val statusConnectingColor: Int,
    val statusDisconnectedColor: Int,
    val chipConnectTextColor: Int,
    val chipDisconnectTextColor: Int,
    val volLabelColor: Int,
    val dividerColor: Int,
    val iconTint: Int,
    val homeIconTint: Int,
    val primaryIconTint: Int,
) {
    companion object {
        fun resolve(style: WidgetStyle, appThemeMode: AppThemeMode): WidgetPalette {
            val effectiveStyle = if (style == WidgetStyle.MATCH_APP) {
                if (appThemeMode == AppThemeMode.LIGHT) WidgetStyle.LIGHT else WidgetStyle.DARK
            } else {
                style
            }
            return when (effectiveStyle) {
                WidgetStyle.DARK, WidgetStyle.MATCH_APP -> DARK_PALETTE
                WidgetStyle.LIGHT -> LIGHT_PALETTE
                WidgetStyle.GLASS_DARK -> GLASS_DARK_PALETTE
                WidgetStyle.GLASS_LIGHT -> GLASS_LIGHT_PALETTE
            }
        }

        val DARK_PALETTE = WidgetPalette(
            rootBgRes = R.drawable.widget_bg,
            rockerBgRes = R.drawable.widget_rocker_bg,
            rockerHalfBgRes = R.drawable.widget_rocker_half_bg,
            circleKeyBgRes = R.drawable.widget_circle_key_bg,
            sandCircleBgRes = R.drawable.widget_sand_circle_bg,
            dpadDishBgRes = R.drawable.widget_dpad_dish_bg,
            primaryCircleBgRes = R.drawable.widget_primary_circle_bg,
            chipConnectBgRes = R.drawable.widget_chip_connect_bg,
            chipDisconnectBgRes = R.drawable.widget_chip_disconnect_bg,
            hostNameColor = 0xFFF4F1EA.toInt(),
            statusConnectedColor = 0xFF34C769.toInt(),
            statusConnectingColor = 0xFFEAB308.toInt(),
            statusDisconnectedColor = 0xFF8C867D.toInt(),
            chipConnectTextColor = 0xFFF0E8DA.toInt(),
            chipDisconnectTextColor = 0xFFA49E94.toInt(),
            volLabelColor = 0xFFA49E94.toInt(),
            dividerColor = 0xFF2B2824.toInt(),
            iconTint = 0xFFF4F1EA.toInt(),
            homeIconTint = 0xFF1D1A15.toInt(),
            primaryIconTint = 0xFFFFFAF6.toInt(),
        )

        val LIGHT_PALETTE = WidgetPalette(
            rootBgRes = R.drawable.widget_bg_light,
            rockerBgRes = R.drawable.widget_rocker_bg_light,
            rockerHalfBgRes = R.drawable.widget_rocker_half_bg_light,
            circleKeyBgRes = R.drawable.widget_circle_key_bg_light,
            sandCircleBgRes = R.drawable.widget_sand_circle_bg_light,
            dpadDishBgRes = R.drawable.widget_dpad_dish_bg_light,
            primaryCircleBgRes = R.drawable.widget_primary_circle_bg,
            chipConnectBgRes = R.drawable.widget_chip_connect_bg_light,
            chipDisconnectBgRes = R.drawable.widget_chip_disconnect_bg_light,
            hostNameColor = 0xFF1A1816.toInt(),
            statusConnectedColor = 0xFF1CA656.toInt(),
            statusConnectingColor = 0xFFC98A00.toInt(),
            statusDisconnectedColor = 0xFF6B6359.toInt(),
            chipConnectTextColor = 0xFFFFFAF4.toInt(),
            chipDisconnectTextColor = 0xFF5D564C.toInt(),
            volLabelColor = 0xFF5D564C.toInt(),
            dividerColor = 0xFFD5CEC2.toInt(),
            iconTint = 0xFF1A1816.toInt(),
            homeIconTint = 0xFF241B10.toInt(),
            primaryIconTint = 0xFFFFFAF6.toInt(),
        )

        val GLASS_DARK_PALETTE = WidgetPalette(
            rootBgRes = R.drawable.widget_bg_glass_dark,
            rockerBgRes = R.drawable.widget_rocker_bg_glass_dark,
            rockerHalfBgRes = R.drawable.widget_rocker_half_bg,
            circleKeyBgRes = R.drawable.widget_circle_key_bg_glass_dark,
            sandCircleBgRes = R.drawable.widget_sand_circle_bg,
            dpadDishBgRes = R.drawable.widget_dpad_dish_bg_glass_dark,
            primaryCircleBgRes = R.drawable.widget_primary_circle_bg,
            chipConnectBgRes = R.drawable.widget_chip_connect_bg,
            chipDisconnectBgRes = R.drawable.widget_chip_disconnect_bg_glass_dark,
            hostNameColor = 0xFFF7F4EE.toInt(),
            statusConnectedColor = 0xFF34C769.toInt(),
            statusConnectingColor = 0xFFEAB308.toInt(),
            statusDisconnectedColor = 0xFFD0C9BE.toInt(),
            chipConnectTextColor = 0xFFF4EDE0.toInt(),
            chipDisconnectTextColor = 0xFFE0DAD0.toInt(),
            volLabelColor = 0xFFD0C9BE.toInt(),
            dividerColor = 0x38FFFFFF,
            iconTint = 0xFFF7F4EE.toInt(),
            homeIconTint = 0xFF1D1A15.toInt(),
            primaryIconTint = 0xFFFFFAF6.toInt(),
        )

        val GLASS_LIGHT_PALETTE = WidgetPalette(
            rootBgRes = R.drawable.widget_bg_glass_light,
            rockerBgRes = R.drawable.widget_rocker_bg_glass_light,
            rockerHalfBgRes = R.drawable.widget_rocker_half_bg_light,
            circleKeyBgRes = R.drawable.widget_circle_key_bg_glass_light,
            sandCircleBgRes = R.drawable.widget_sand_circle_bg_light,
            dpadDishBgRes = R.drawable.widget_dpad_dish_bg_glass_light,
            primaryCircleBgRes = R.drawable.widget_primary_circle_bg,
            chipConnectBgRes = R.drawable.widget_chip_connect_bg_light,
            chipDisconnectBgRes = R.drawable.widget_chip_disconnect_bg_glass_light,
            hostNameColor = 0xFF1A1816.toInt(),
            statusConnectedColor = 0xFF17924B.toInt(),
            statusConnectingColor = 0xFFB87D00.toInt(),
            statusDisconnectedColor = 0xFF4D473F.toInt(),
            chipConnectTextColor = 0xFFFFFAF4.toInt(),
            chipDisconnectTextColor = 0xFF3B352E.toInt(),
            volLabelColor = 0xFF4D473F.toInt(),
            dividerColor = 0x401A1816,
            iconTint = 0xFF1A1816.toInt(),
            homeIconTint = 0xFF241B10.toInt(),
            primaryIconTint = 0xFFFFFAF6.toInt(),
        )
    }
}
