package com.tutouch.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Warm Matte Obsidian hardware surfaces (calibrated for dark living-room use)
val ObsidianLowest = Color(0xFF0A0A09)   // Recessed trackpad well / deep trough
val ObsidianBase = Color(0xFF121110)     // Primary matte chassis background
val ObsidianLow = Color(0xFF181715)      // Sheets, top bar, recessed decks
val ObsidianMid = Color(0xFF1F1E1B)      // Primary control bed & D-Pad housing
val ObsidianHigh = Color(0xFF2A2724)     // Tactile physical keycap resting surface
val ObsidianHighest = Color(0xFF38342F)  // Active / depressed keycap highlight

// Skeuomorphic bevel & recess stops (Obsidian Dark)
val ObsidianKeyTop = Color(0xFF312E2A)
val ObsidianKeyBottom = Color(0xFF201E1B)
val ObsidianKeyPressedTop = Color(0xFF191715)
val ObsidianKeyPressedBottom = Color(0xFF262320)
val ObsidianRimLight = Color(0xFF4B463F)
val ObsidianShadow = Color(0xB8000000)
val ObsidianWellTop = Color(0xFF0C0B0A)
val ObsidianWellBottom = Color(0xFF171614)

// Signal Vermilion — tactile Braun / hardware LED accent (restrained, purposeful)
val SignalVermilion = Color(0xFFF25C2A)
val SignalVermilionTop = Color(0xFFFF7242)
val SignalVermilionBottom = Color(0xFFD94414)
val SignalVermilionPressedTop = Color(0xFFC93C10)
val SignalVermilionPressedBottom = Color(0xFFE85222)
val SignalVermilionRim = Color(0xFFFF9B76)
val OnVermilion = Color(0xFFFFFAF6)
val VermilionContainer = Color(0xFF3D1B10)
val OnVermilionContainer = Color(0xFFFFD8C8)

// Burnished Sand — secondary warm metallic/anodized tone for profiles & utility states
val BurnishedSand = Color(0xFFCBBBA0)
val BurnishedSandTop = Color(0xFFDDCDB2)
val BurnishedSandBottom = Color(0xFFB5A285)
val BurnishedSandPressedTop = Color(0xFFA69376)
val BurnishedSandPressedBottom = Color(0xFFC9B79B)
val BurnishedSandRim = Color(0xFFEFE3CE)
val OnSand = Color(0xFF1D1A15)
val SandContainer = Color(0xFF2B261F)
val OnSandContainer = Color(0xFFF0E8DA)

// Ceramic Warm Off-White & Muted Stone ink
val CeramicInk = Color(0xFFF4F1EA)
val StoneMuted = Color(0xFFA49E94)
val StoneSubtle = Color(0xFF777168)

// Crisp warm hairlines
val HairlineSubtle = Color(0xFF2D2B27)
val HairlineStrong = Color(0xFF565149)

// Status & Error roles
val LedConnected = Color(0xFF34C769)
val LedConnecting = Color(0xFFEAB308)
val LedDisconnected = Color(0xFF78716C)
val LedError = Color(0xFFEF5350)
val ErrorContainerWarm = Color(0xFF431616)
val OnErrorContainerWarm = Color(0xFFFFDAD6)

@Immutable
data class TuTouchExtendedColors(
    val isLight: Boolean,
    val statusConnected: Color,
    val statusConnecting: Color,
    val statusDisconnected: Color,
    val keycapResting: Color,
    val keycapPressed: Color,
    val keycapSpecularEdge: Color,
    val keycapTop: Color,
    val keycapBottom: Color,
    val keycapPressedTop: Color,
    val keycapPressedBottom: Color,
    val keycapRimLight: Color,
    val keycapShadow: Color,
    val recessedWellTop: Color,
    val recessedWellBottom: Color,
    val vermilionTop: Color,
    val vermilionBottom: Color,
    val vermilionPressedTop: Color,
    val vermilionPressedBottom: Color,
    val vermilionRim: Color,
    val sandTop: Color,
    val sandBottom: Color,
    val sandPressedTop: Color,
    val sandPressedBottom: Color,
    val sandRim: Color,
    val trackpadWell: Color,
    val trackpadDot: Color,
)

val LocalTuTouchColors = staticCompositionLocalOf {
    TuTouchExtendedColors(
        isLight = false,
        statusConnected = LedConnected,
        statusConnecting = LedConnecting,
        statusDisconnected = LedDisconnected,
        keycapResting = ObsidianHigh,
        keycapPressed = ObsidianHighest,
        keycapSpecularEdge = ObsidianRimLight,
        keycapTop = ObsidianKeyTop,
        keycapBottom = ObsidianKeyBottom,
        keycapPressedTop = ObsidianKeyPressedTop,
        keycapPressedBottom = ObsidianKeyPressedBottom,
        keycapRimLight = ObsidianRimLight,
        keycapShadow = ObsidianShadow,
        recessedWellTop = ObsidianWellTop,
        recessedWellBottom = ObsidianWellBottom,
        vermilionTop = SignalVermilionTop,
        vermilionBottom = SignalVermilionBottom,
        vermilionPressedTop = SignalVermilionPressedTop,
        vermilionPressedBottom = SignalVermilionPressedBottom,
        vermilionRim = SignalVermilionRim,
        sandTop = BurnishedSandTop,
        sandBottom = BurnishedSandBottom,
        sandPressedTop = BurnishedSandPressedTop,
        sandPressedBottom = BurnishedSandPressedBottom,
        sandRim = BurnishedSandRim,
        trackpadWell = ObsidianLowest,
        trackpadDot = Color(0xFF2C2A26),
    )
}
