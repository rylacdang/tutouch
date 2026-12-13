package com.tutouch.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val TuTouchDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnCyan,
    primaryContainer = CyanContainer,
    onPrimaryContainer = OnCyanContainer,
    secondary = AccentIndigo,
    onSecondary = OledBlack,
    secondaryContainer = IndigoContainer,
    onSecondaryContainer = OnIndigoContainer,
    background = OledBlack,
    onBackground = TextPrimary,
    surface = OledBlack,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceBase,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = SurfaceLowest,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceBase,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,
    outline = OutlineStrong,
    outlineVariant = OutlineSubtle,
    error = StatusError,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
)

@Composable
fun TuTouchTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = TuTouchDarkColorScheme,
        typography = TuTouchTypography,
        content = content,
    )
}
