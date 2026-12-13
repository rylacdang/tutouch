package com.tutouch.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Input
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tutouch.app.hid.HostProfile
import com.tutouch.app.hid.RemoteAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RemoteScreen(
    activeProfile: HostProfile,
    hapticsEnabled: Boolean,
    onActionDown: (RemoteAction) -> Unit,
    onActionUp: (RemoteAction) -> Unit,
    onTapAction: (RemoteAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sourceLabel = if (activeProfile == HostProfile.DESKTOP) "Switch" else "Source"
    val homeLabel = if (activeProfile == HostProfile.DESKTOP) "Super" else "Home"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Top utility keys
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RemoteActionButton(
                label = sourceLabel,
                icon = Icons.AutoMirrored.Rounded.Input,
                hapticsEnabled = hapticsEnabled,
                repeatable = false,
                onDown = { onActionDown(RemoteAction.SOURCE) },
                onUp = { onActionUp(RemoteAction.SOURCE) },
                onTap = { onTapAction(RemoteAction.SOURCE) },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
            )
            RemoteActionButton(
                label = "Menu",
                icon = Icons.Rounded.Menu,
                hapticsEnabled = hapticsEnabled,
                repeatable = false,
                onDown = { onActionDown(RemoteAction.MENU) },
                onUp = { onActionUp(RemoteAction.MENU) },
                onTap = { onTapAction(RemoteAction.MENU) },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
            )
            RemoteActionButton(
                label = "Mute",
                icon = Icons.AutoMirrored.Rounded.VolumeOff,
                hapticsEnabled = hapticsEnabled,
                repeatable = false,
                onDown = { onActionDown(RemoteAction.MUTE) },
                onUp = { onActionUp(RemoteAction.MUTE) },
                onTap = { onTapAction(RemoteAction.MUTE) },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
            )
        }

        // Tactile circular D-Pad + OK centerpiece
        DPadCluster(
            hapticsEnabled = hapticsEnabled,
            onActionDown = onActionDown,
            onActionUp = onActionUp,
            onTapAction = onTapAction,
        )

        // Core Navigation Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RemoteActionButton(
                label = "Back",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                hapticsEnabled = hapticsEnabled,
                repeatable = false,
                onDown = { onActionDown(RemoteAction.BACK) },
                onUp = { onActionUp(RemoteAction.BACK) },
                onTap = { onTapAction(RemoteAction.BACK) },
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
            )
            RemoteActionButton(
                label = homeLabel,
                icon = Icons.Rounded.Home,
                hapticsEnabled = hapticsEnabled,
                repeatable = false,
                accent = true,
                onDown = { onActionDown(RemoteAction.HOME) },
                onUp = { onActionUp(RemoteAction.HOME) },
                onTap = { onTapAction(RemoteAction.HOME) },
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
            )
            RemoteActionButton(
                label = "Apps",
                icon = Icons.Rounded.Apps,
                hapticsEnabled = hapticsEnabled,
                repeatable = false,
                onDown = { onActionDown(RemoteAction.APP_SWITCH) },
                onUp = { onActionUp(RemoteAction.APP_SWITCH) },
                onTap = { onTapAction(RemoteAction.APP_SWITCH) },
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp),
            )
        }

        // Volume Rocker
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RemoteActionButton(
                    label = "Vol −",
                    icon = Icons.AutoMirrored.Rounded.VolumeDown,
                    hapticsEnabled = hapticsEnabled,
                    repeatable = true,
                    onDown = { onActionDown(RemoteAction.VOLUME_DOWN) },
                    onUp = { onActionUp(RemoteAction.VOLUME_DOWN) },
                    onTap = { onTapAction(RemoteAction.VOLUME_DOWN) },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                )
                RemoteActionButton(
                    label = "Vol +",
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    hapticsEnabled = hapticsEnabled,
                    repeatable = true,
                    onDown = { onActionDown(RemoteAction.VOLUME_UP) },
                    onUp = { onActionUp(RemoteAction.VOLUME_UP) },
                    onTap = { onTapAction(RemoteAction.VOLUME_UP) },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                )
            }
        }

        // Media Playback Deck
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RemoteActionButton(
                label = "Prev",
                icon = Icons.Rounded.SkipPrevious,
                hapticsEnabled = hapticsEnabled,
                repeatable = false,
                onDown = { onActionDown(RemoteAction.MEDIA_PREV) },
                onUp = { onActionUp(RemoteAction.MEDIA_PREV) },
                onTap = { onTapAction(RemoteAction.MEDIA_PREV) },
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
            )
            RemoteActionButton(
                label = "Play / Pause",
                icon = Icons.Rounded.PlayArrow,
                hapticsEnabled = hapticsEnabled,
                repeatable = false,
                accent = true,
                onDown = { onActionDown(RemoteAction.PLAY_PAUSE) },
                onUp = { onActionUp(RemoteAction.PLAY_PAUSE) },
                onTap = { onTapAction(RemoteAction.PLAY_PAUSE) },
                modifier = Modifier
                    .weight(1.3f)
                    .height(56.dp),
            )
            RemoteActionButton(
                label = "Next",
                icon = Icons.Rounded.SkipNext,
                hapticsEnabled = hapticsEnabled,
                repeatable = false,
                onDown = { onActionDown(RemoteAction.MEDIA_NEXT) },
                onUp = { onActionUp(RemoteAction.MEDIA_NEXT) },
                onTap = { onTapAction(RemoteAction.MEDIA_NEXT) },
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun DPadCluster(
    hapticsEnabled: Boolean,
    onActionDown: (RemoteAction) -> Unit,
    onActionUp: (RemoteAction) -> Unit,
    onTapAction: (RemoteAction) -> Unit,
) {
    Surface(
        modifier = Modifier.size(236.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            DPadDirectionButton(
                icon = Icons.Rounded.KeyboardArrowUp,
                contentDescription = "Up",
                hapticsEnabled = hapticsEnabled,
                onDown = { onActionDown(RemoteAction.DPAD_UP) },
                onUp = { onActionUp(RemoteAction.DPAD_UP) },
                onTap = { onTapAction(RemoteAction.DPAD_UP) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .size(width = 88.dp, height = 60.dp),
            )

            DPadDirectionButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Down",
                hapticsEnabled = hapticsEnabled,
                onDown = { onActionDown(RemoteAction.DPAD_DOWN) },
                onUp = { onActionUp(RemoteAction.DPAD_DOWN) },
                onTap = { onTapAction(RemoteAction.DPAD_DOWN) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .size(width = 88.dp, height = 60.dp),
            )

            DPadDirectionButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Left",
                hapticsEnabled = hapticsEnabled,
                onDown = { onActionDown(RemoteAction.DPAD_LEFT) },
                onUp = { onActionUp(RemoteAction.DPAD_LEFT) },
                onTap = { onTapAction(RemoteAction.DPAD_LEFT) },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp)
                    .size(width = 60.dp, height = 88.dp),
            )

            DPadDirectionButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Right",
                hapticsEnabled = hapticsEnabled,
                onDown = { onActionDown(RemoteAction.DPAD_RIGHT) },
                onUp = { onActionUp(RemoteAction.DPAD_RIGHT) },
                onTap = { onTapAction(RemoteAction.DPAD_RIGHT) },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .size(width = 60.dp, height = 88.dp),
            )

            HoldableSurface(
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                pressedColor = MaterialTheme.colorScheme.primary,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                hapticsEnabled = hapticsEnabled,
                repeatable = false,
                onDown = { onActionDown(RemoteAction.OK) },
                onUp = { onActionUp(RemoteAction.OK) },
                onTap = { onTapAction(RemoteAction.OK) },
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(86.dp),
            ) { pressed ->
                Text(
                    text = "OK",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (pressed) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                )
            }
        }
    }
}

@Composable
private fun DPadDirectionButton(
    icon: ImageVector,
    contentDescription: String,
    hapticsEnabled: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HoldableSurface(
        shape = RoundedCornerShape(24.dp),
        containerColor = Color.Transparent,
        pressedColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        border = null,
        hapticsEnabled = hapticsEnabled,
        repeatable = true,
        onDown = onDown,
        onUp = onUp,
        onTap = onTap,
        modifier = modifier,
    ) { pressed ->
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(34.dp),
            tint = if (pressed) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
private fun RemoteActionButton(
    label: String,
    icon: ImageVector,
    hapticsEnabled: Boolean,
    repeatable: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
) {
    val containerColor = if (accent) {
        MaterialTheme.colorScheme.surfaceContainerHighest
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val pressedColor = if (accent) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val border = if (accent) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    HoldableSurface(
        shape = RoundedCornerShape(16.dp),
        containerColor = containerColor,
        pressedColor = pressedColor,
        border = border,
        hapticsEnabled = hapticsEnabled,
        repeatable = repeatable,
        onDown = onDown,
        onUp = onUp,
        onTap = onTap,
        modifier = modifier,
    ) { pressed ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(18.dp),
                tint = if (pressed || accent) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (pressed) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun HoldableSurface(
    shape: Shape,
    containerColor: Color,
    pressedColor: Color,
    border: BorderStroke?,
    hapticsEnabled: Boolean,
    repeatable: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (pressed: Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var isPressed by remember { mutableStateOf(false) }

    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestRepeatable by rememberUpdatedState(repeatable)
    val latestOnDown by rememberUpdatedState(onDown)
    val latestOnUp by rememberUpdatedState(onUp)
    val latestOnTap by rememberUpdatedState(onTap)

    Surface(
        shape = shape,
        color = if (isPressed) pressedColor else containerColor,
        border = border,
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                isPressed = true
                if (latestHaptics) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }

                val repeatJob = if (latestRepeatable) {
                    scope.launch {
                        latestOnTap()
                        delay(REPEAT_INITIAL_DELAY_MS)
                        while (true) {
                            latestOnTap()
                            delay(REPEAT_INTERVAL_MS)
                        }
                    }
                } else {
                    latestOnDown()
                    null
                }

                try {
                    waitForUpOrCancellation()
                } finally {
                    isPressed = false
                    if (repeatJob != null) {
                        repeatJob.cancel()
                    } else {
                        latestOnUp()
                    }
                }
            }
        },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            content(isPressed)
        }
    }
}

private const val REPEAT_INITIAL_DELAY_MS = 360L
private const val REPEAT_INTERVAL_MS = 95L
