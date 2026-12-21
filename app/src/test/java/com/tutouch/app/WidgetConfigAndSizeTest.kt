package com.tutouch.app

import com.tutouch.app.data.AppThemeMode
import com.tutouch.app.widget.WidgetConfig
import com.tutouch.app.widget.WidgetPalette
import com.tutouch.app.widget.WidgetQuickAction
import com.tutouch.app.widget.WidgetSizeTier
import com.tutouch.app.widget.WidgetStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetConfigAndSizeTest {

    @Test
    fun sizeTierResolvesCompactStandardAndExpandedBreakpoints() {
        assertEquals(WidgetSizeTier.COMPACT_4X1, WidgetSizeTier.fromDimensions(250, 56))
        assertEquals(
            WidgetSizeTier.COMPACT_4X1,
            WidgetSizeTier.fromDimensions(250, WidgetSizeTier.COMPACT_MAX_HEIGHT_DP),
        )
        assertEquals(
            WidgetSizeTier.STANDARD_4X2,
            WidgetSizeTier.fromDimensions(250, WidgetSizeTier.COMPACT_MAX_HEIGHT_DP + 1),
        )
        assertEquals(
            WidgetSizeTier.STANDARD_4X2,
            WidgetSizeTier.fromDimensions(250, WidgetSizeTier.EXPANDED_MIN_HEIGHT_DP - 1),
        )
        assertEquals(
            WidgetSizeTier.EXPANDED_4X4,
            WidgetSizeTier.fromDimensions(250, WidgetSizeTier.EXPANDED_MIN_HEIGHT_DP),
        )
        assertEquals(WidgetSizeTier.EXPANDED_4X4, WidgetSizeTier.fromDimensions(320, 260))
    }

    @Test
    fun sizeTierFallsBackToStandardWhenHeightIsNonPositive() {
        assertEquals(WidgetSizeTier.STANDARD_4X2, WidgetSizeTier.fromDimensions(250, 0))
        assertEquals(WidgetSizeTier.STANDARD_4X2, WidgetSizeTier.fromDimensions(0, -10))
    }

    @Test
    fun widgetStyleFromIdResolvesAllEntriesAndFallsBackToMatchApp() {
        WidgetStyle.entries.forEach { style ->
            assertEquals(style, WidgetStyle.fromId(style.id))
        }
        assertEquals(WidgetStyle.MATCH_APP, WidgetStyle.fromId(null))
        assertEquals(WidgetStyle.MATCH_APP, WidgetStyle.fromId(""))
        assertEquals(WidgetStyle.MATCH_APP, WidgetStyle.fromId("unknown_style"))
    }

    @Test
    fun widgetPaletteResolvesMatchAppAndDedicatedStyles() {
        assertEquals(
            WidgetPalette.DARK_PALETTE,
            WidgetPalette.resolve(WidgetStyle.MATCH_APP, AppThemeMode.DARK),
        )
        assertEquals(
            WidgetPalette.LIGHT_PALETTE,
            WidgetPalette.resolve(WidgetStyle.MATCH_APP, AppThemeMode.LIGHT),
        )
        assertEquals(
            WidgetPalette.DARK_PALETTE,
            WidgetPalette.resolve(WidgetStyle.DARK, AppThemeMode.LIGHT),
        )
        assertEquals(
            WidgetPalette.LIGHT_PALETTE,
            WidgetPalette.resolve(WidgetStyle.LIGHT, AppThemeMode.DARK),
        )
        assertEquals(
            WidgetPalette.GLASS_DARK_PALETTE,
            WidgetPalette.resolve(WidgetStyle.GLASS_DARK, AppThemeMode.LIGHT),
        )
        assertEquals(
            WidgetPalette.GLASS_LIGHT_PALETTE,
            WidgetPalette.resolve(WidgetStyle.GLASS_LIGHT, AppThemeMode.DARK),
        )
    }

    @Test
    fun widgetQuickActionFromIdResolvesAllEntriesAndFallback() {
        WidgetQuickAction.entries.forEach { action ->
            assertEquals(action, WidgetQuickAction.fromId(action.id, WidgetQuickAction.MUTE))
        }
        assertEquals(
            WidgetQuickAction.PLAY_PAUSE,
            WidgetQuickAction.fromId("invalid_action", WidgetQuickAction.PLAY_PAUSE),
        )
        assertEquals(
            WidgetQuickAction.HOME,
            WidgetQuickAction.fromId(null, WidgetQuickAction.HOME),
        )
    }

    @Test
    fun widgetConfigRoundTripsDefaultsAndPinnedHostWithSpecialCharacters() {
        val defaults = WidgetConfig()
        assertEquals(defaults, WidgetConfig.parse(defaults.serialize()))

        val custom = WidgetConfig(
            style = WidgetStyle.GLASS_LIGHT,
            pinnedHostAddress = "AA:BB:CC:DD:EE:FF",
            pinnedHostName = "[TV] Samsung AU7000, 55\" | Living:Room",
            secondaryAction = WidgetQuickAction.SOURCE,
            primaryAction = WidgetQuickAction.HOME,
        )
        assertEquals(custom, WidgetConfig.parse(custom.serialize()))
    }

    @Test
    fun widgetConfigParseHandlesBlankMalformedAndMissingAddressGracefully() {
        val expectedDefaults = WidgetConfig()
        assertEquals(expectedDefaults, WidgetConfig.parse(null))
        assertEquals(expectedDefaults, WidgetConfig.parse(""))
        assertEquals(expectedDefaults, WidgetConfig.parse("   "))
        assertEquals(expectedDefaults, WidgetConfig.parse("corrupted_payload"))

        val withStrayName = WidgetConfig(
            style = WidgetStyle.LIGHT,
            pinnedHostAddress = null,
            pinnedHostName = "Stray Name Without Address",
            secondaryAction = WidgetQuickAction.BACK,
            primaryAction = WidgetQuickAction.SEARCH,
        )
        val parsed = WidgetConfig.parse(withStrayName.serialize())
        assertEquals(WidgetStyle.LIGHT, parsed.style)
        assertNull(parsed.pinnedHostAddress)
        assertNull(parsed.pinnedHostName)
        assertEquals(WidgetQuickAction.BACK, parsed.secondaryAction)
        assertEquals(WidgetQuickAction.SEARCH, parsed.primaryAction)
    }
}
