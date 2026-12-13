package com.tutouch.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Warm Matte Obsidian hardware surfaces (calibrated for dark living-room use)
val ObsidianLowest = Color(0xFF0A0A09)   // Recessed trackpad well / deep trough
val ObsidianBase = Color(0xFF111110)     // Primary matte chassis background
val ObsidianLow = Color(0xFF181715)      // Sheets, top bar, recessed decks
val ObsidianMid = Color(0xFF1F1E1B)      // Primary control bed & D-Pad housing
val ObsidianHigh = Color(0xFF2A2825)     // Tactile physical keycap resting surface
val ObsidianHighest = Color(0xFF383530)  // Active / depressed keycap highlight

// Signal Vermilion — tactile Braun / hardware LED accent (restrained, purposeful)
val SignalVermilion = Color(0xFFF25C2A)
val OnVermilion = Color(0xFF160803)
val VermilionContainer = Color(0xFF3D1B10)
val OnVermilionContainer = Color(0xFFFFD8C8)

// Burnished Sand — secondary warm metallic/anodized tone for profiles & utility states
val BurnishedSand = Color(0xFFCBBBA0)
val OnSand = Color(0xFF1D1A15)
val SandContainer = Color(0xFF2D2922)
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
    val statusConnected: Color,
    val statusConnecting: Color,
    val statusDisconnected: Color,
    val keycapResting: Color,
    val keycapPressed: Color,
    val keycapSpecularEdge: Color,
    val trackpadWell: Color,
    val trackpadDot: Color,
)

val LocalTuTouchColors = staticCompositionLocalOf {
    TuTouchExtendedColors(
        statusConnected = LedConnected,
        statusConnecting = LedConnecting,
        statusDisconnected = LedDisconnected,
        keycapResting = ObsidianHigh,
        keycapPressed = ObsidianHighest,
        keycapSpecularEdge = Color(0xFF423E38),
        trackpadWell = ObsidianLowest,
        trackpadDot = Color(0xFF2C2A26),
    )
}
