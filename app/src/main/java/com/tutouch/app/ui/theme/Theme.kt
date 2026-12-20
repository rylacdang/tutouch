package com.tutouch.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.tutouch.app.data.AppThemeMode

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

private val TuTouchLightColorScheme = lightColorScheme(
    primary = SignalVermilion,
    onPrimary = OnVermilion,
    primaryContainer = VermilionContainerLight,
    onPrimaryContainer = OnVermilionContainerLight,
    secondary = WarmBronze,
    onSecondary = OnWarmBronze,
    secondaryContainer = SandContainerLight,
    onSecondaryContainer = OnSandContainerLight,
    background = CeramicBase,
    onBackground = ObsidianInk,
    surface = CeramicBase,
    onSurface = ObsidianInk,
    surfaceVariant = CeramicMid,
    onSurfaceVariant = StoneMutedLight,
    surfaceContainerLowest = CeramicLowest,
    surfaceContainerLow = CeramicLow,
    surfaceContainer = CeramicMid,
    surfaceContainerHigh = CeramicHigh,
    surfaceContainerHighest = CeramicHighest,
    outline = CeramicHairlineStrong,
    outlineVariant = CeramicHairlineSubtle,
    error = LedErrorLight,
    onError = OnVermilion,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

private val TuTouchDarkHardwareColors = TuTouchExtendedColors(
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
    trackpadDot = HairlineSubtle,
)

private val TuTouchLightHardwareColors = TuTouchExtendedColors(
    isLight = true,
    statusConnected = LedConnectedLight,
    statusConnecting = LedConnectingLight,
    statusDisconnected = LedDisconnectedLight,
    keycapResting = CeramicHigh,
    keycapPressed = CeramicHighest,
    keycapSpecularEdge = CeramicRimLight,
    keycapTop = CeramicKeyTop,
    keycapBottom = CeramicKeyBottom,
    keycapPressedTop = CeramicKeyPressedTop,
    keycapPressedBottom = CeramicKeyPressedBottom,
    keycapRimLight = CeramicRimLight,
    keycapShadow = CeramicShadow,
    recessedWellTop = CeramicWellTop,
    recessedWellBottom = CeramicWellBottom,
    vermilionTop = SignalVermilionTop,
    vermilionBottom = SignalVermilionBottom,
    vermilionPressedTop = SignalVermilionPressedTop,
    vermilionPressedBottom = SignalVermilionPressedBottom,
    vermilionRim = SignalVermilionRim,
    sandTop = WarmBronzeTop,
    sandBottom = WarmBronzeBottom,
    sandPressedTop = WarmBronzePressedTop,
    sandPressedBottom = WarmBronzePressedBottom,
    sandRim = WarmBronzeRim,
    trackpadWell = CeramicLowest,
    trackpadDot = CeramicTrackpadDot,
)

object TuTouchTokens {
    val colors: TuTouchExtendedColors
        @Composable
        get() = LocalTuTouchColors.current
}

@Composable
fun TuTouchTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val isLight = themeMode == AppThemeMode.LIGHT
    val colorScheme = if (isLight) TuTouchLightColorScheme else TuTouchDarkColorScheme
    val hardwareColors = if (isLight) TuTouchLightHardwareColors else TuTouchDarkHardwareColors

    CompositionLocalProvider(LocalTuTouchColors provides hardwareColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TuTouchTypography,
            shapes = TuTouchShapes,
            content = content,
        )
    }
}
