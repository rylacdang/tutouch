package com.tutouch.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val TuTouchDarkColorScheme = darkColorScheme(
    primary = SignalVermilion,
    onPrimary = OnVermilion,
    primaryContainer = VermilionContainer,
    onPrimaryContainer = OnVermilionContainer,
    secondary = BurnishedSand,
    onSecondary = OnSand,
    secondaryContainer = SandContainer,
    onSecondaryContainer = OnSandContainer,
    background = ObsidianBase,
    onBackground = CeramicInk,
    surface = ObsidianBase,
    onSurface = CeramicInk,
    surfaceVariant = ObsidianMid,
    onSurfaceVariant = StoneMuted,
    surfaceContainerLowest = ObsidianLowest,
    surfaceContainerLow = ObsidianLow,
    surfaceContainer = ObsidianMid,
    surfaceContainerHigh = ObsidianHigh,
    surfaceContainerHighest = ObsidianHighest,
    outline = HairlineStrong,
    outlineVariant = HairlineSubtle,
    error = LedError,
    errorContainer = ErrorContainerWarm,
    onErrorContainer = OnErrorContainerWarm,
)

private val TuTouchHardwareColors = TuTouchExtendedColors(
    statusConnected = LedConnected,
    statusConnecting = LedConnecting,
    statusDisconnected = LedDisconnected,
    keycapResting = ObsidianHigh,
    keycapPressed = ObsidianHighest,
    keycapSpecularEdge = HairlineStrong,
    trackpadWell = ObsidianLowest,
    trackpadDot = HairlineSubtle,
)

object TuTouchTokens {
    val colors: TuTouchExtendedColors
        @Composable
        get() = LocalTuTouchColors.current
}

@Composable
fun TuTouchTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalTuTouchColors provides TuTouchHardwareColors) {
        MaterialTheme(
            colorScheme = TuTouchDarkColorScheme,
            typography = TuTouchTypography,
            shapes = TuTouchShapes,
            content = content,
        )
    }
}
