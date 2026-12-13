package com.tutouch.app.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tutouch.app.hid.HidConstants
import kotlin.math.abs

@Composable
fun TouchpadScreen(
    touchpadSensitivity: Float,
    scrollSensitivity: Float,
    isDragLocked: Boolean,
    hasGyroscope: Boolean,
    isAirMouseActive: Boolean,
    hapticsEnabled: Boolean,
    onMouseMove: (dx: Int, dy: Int) -> Unit,
    onMouseScroll: (wheel: Int) -> Unit,
    onMouseClick: (buttonMask: Int) -> Unit,
    onMouseButtonChange: (buttonMask: Int, pressed: Boolean) -> Unit,
    onToggleDragLock: () -> Unit,
    onSetAirMouseActive: (Boolean) -> Unit,
    onToggleAirMouse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val tapSlopPx = with(density) { 12.dp.toPx() }
    val densityScale = density.density.coerceAtLeast(1f)

    val latestTouchSens by rememberUpdatedState(touchpadSensitivity)
    val latestScrollSens by rememberUpdatedState(scrollSensitivity)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestOnMove by rememberUpdatedState(onMouseMove)
    val latestOnScroll by rememberUpdatedState(onMouseScroll)
    val latestOnClick by rememberUpdatedState(onMouseClick)

    var activeTouchOffset by remember { mutableStateOf<Offset?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Control bar above touchpad (Drag Lock + Air Mouse Toggle / Hold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = isDragLocked,
                onClick = {
                    if (hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onToggleDragLock()
                },
                label = {
                    Text(text = if (isDragLocked) "Drag Lock" else "Drag")
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (isDragLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
            )

            FilterChip(
                selected = isAirMouseActive,
                enabled = hasGyroscope,
                onClick = {
                    if (hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onToggleAirMouse()
                },
                label = {
                    Text(
                        text = when {
                            !hasGyroscope -> "Air Mouse (No Gyro)"
                            isAirMouseActive -> "Air Mouse On"
                            else -> "Air Mouse"
                        },
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.ScreenRotation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
            )

            Spacer(modifier = Modifier.weight(1f))

            if (hasGyroscope) {
                HoldAirMousePill(
                    active = isAirMouseActive,
                    hapticsEnabled = hapticsEnabled,
                    onHoldChange = onSetAirMouseActive,
                )
            }
        }

        // Main multi-touch trackpad surface
        val dotColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        val glowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
        val padBorderColor = if (isDragLocked || isAirMouseActive) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(if (isDragLocked) 1.5.dp else 1.dp, padBorderColor),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(tapSlopPx, densityScale) {
                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            firstDown.consume()
                            activeTouchOffset = firstDown.position

                            val startTimeMs = SystemClock.uptimeMillis()
                            var maxPointers = 1
                            var totalDistancePx = 0f
                            var accumX = 0f
                            var accumY = 0f
                            var accumScroll = 0f

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressedChanges = event.changes.filter { it.pressed }
                                if (pressedChanges.isEmpty()) {
                                    break
                                }

                                maxPointers = maxOf(maxPointers, pressedChanges.size)
                                activeTouchOffset = pressedChanges.first().position

                                if (pressedChanges.size == 1 && maxPointers == 1) {
                                    val change = pressedChanges.first()
                                    val delta = change.positionChange()
                                    if (delta != Offset.Zero) {
                                        totalDistancePx += delta.getDistance()
                                        val gain = (latestTouchSens * POINTER_BASE_GAIN) / densityScale
                                        accumX += delta.x * gain
                                        accumY += delta.y * gain

                                        val dx = accumX.toInt().coerceIn(-127, 127)
                                        val dy = accumY.toInt().coerceIn(-127, 127)
                                        if (dx != 0 || dy != 0) {
                                            accumX -= dx
                                            accumY -= dy
                                            latestOnMove(dx, dy)
                                        }
                                        change.consume()
                                    }
                                } else if (pressedChanges.size >= 2) {
                                    val avgDy = pressedChanges
                                        .take(2)
                                        .map { it.positionChange().y }
                                        .average()
                                        .toFloat()

                                    if (avgDy != 0f) {
                                        totalDistancePx += abs(avgDy)
                                        val scrollGain = (latestScrollSens * SCROLL_BASE_GAIN) / densityScale
                                        accumScroll += avgDy * scrollGain

                                        val wheel = accumScroll.toInt().coerceIn(-12, 12)
                                        if (wheel != 0) {
                                            accumScroll -= wheel
                                            latestOnScroll(wheel)
                                        }
                                    }
                                    pressedChanges.forEach { it.consume() }
                                }
                            }

                            activeTouchOffset = null
                            val elapsedMs = SystemClock.uptimeMillis() - startTimeMs
                            if (elapsedMs <= TAP_MAX_DURATION_MS && totalDistancePx < tapSlopPx) {
                                if (latestHaptics) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                if (maxPointers >= 2) {
                                    latestOnClick(HidConstants.MOUSE_BUTTON_RIGHT)
                                } else {
                                    latestOnClick(HidConstants.MOUSE_BUTTON_LEFT)
                                }
                            }
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val spacingPx = 28.dp.toPx()
                    val dotRadius = 1.4.dp.toPx()
                    var x = spacingPx
                    while (x < size.width) {
                        var y = spacingPx
                        while (y < size.height) {
                            drawCircle(
                                color = dotColor,
                                radius = dotRadius,
                                center = Offset(x, y),
                            )
                            y += spacingPx
                        }
                        x += spacingPx
                    }

                    activeTouchOffset?.let { pos ->
                        drawCircle(
                            color = glowColor,
                            radius = 34.dp.toPx(),
                            center = pos,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when {
                        isAirMouseActive -> {
                            Text(
                                text = "Air Mouse active · Move phone to aim cursor",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        isDragLocked -> {
                            Text(
                                text = "Dragging with left button held",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        else -> {
                            Text(
                                text = "1-finger move & tap · 2-finger scroll & right-click",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            )
                        }
                    }
                }
            }
        }

        // Physical Left / Middle / Right click deck
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MouseButtonPad(
                label = "Left Click",
                buttonMask = HidConstants.MOUSE_BUTTON_LEFT,
                hapticsEnabled = hapticsEnabled,
                highlighted = isDragLocked,
                onButtonChange = onMouseButtonChange,
                modifier = Modifier.weight(1f),
            )
            MouseButtonPad(
                label = "Mid",
                buttonMask = HidConstants.MOUSE_BUTTON_MIDDLE,
                hapticsEnabled = hapticsEnabled,
                highlighted = false,
                onButtonChange = onMouseButtonChange,
                modifier = Modifier.width(68.dp),
            )
            MouseButtonPad(
                label = "Right Click",
                buttonMask = HidConstants.MOUSE_BUTTON_RIGHT,
                hapticsEnabled = hapticsEnabled,
                highlighted = false,
                onButtonChange = onMouseButtonChange,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MouseButtonPad(
    label: String,
    buttonMask: Int,
    hapticsEnabled: Boolean,
    highlighted: Boolean,
    onButtonChange: (buttonMask: Int, pressed: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var isPressed by remember { mutableStateOf(false) }
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestOnChange by rememberUpdatedState(onButtonChange)

    val containerColor = when {
        isPressed -> MaterialTheme.colorScheme.primaryContainer
        highlighted -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = if (isPressed || highlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .height(64.dp)
            .pointerInput(buttonMask) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    if (latestHaptics) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    latestOnChange(buttonMask, true)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        isPressed = false
                        latestOnChange(buttonMask, false)
                    }
                }
            },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (highlighted) {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isPressed || highlighted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}

private const val TAP_MAX_DURATION_MS = 280L
private const val POINTER_BASE_GAIN = 1.45f
private const val SCROLL_BASE_GAIN = 0.08f

@Composable
private fun HoldAirMousePill(
    active: Boolean,
    hapticsEnabled: Boolean,
    onHoldChange: (Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var isHolding by remember { mutableStateOf(false) }
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestOnHold by rememberUpdatedState(onHoldChange)

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (isHolding || active) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            1.dp,
            if (isHolding || active) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier
            .height(34.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isHolding = true
                    if (latestHaptics) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    latestOnHold(true)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        isHolding = false
                        latestOnHold(false)
                    }
                }
            },
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Hold Aim",
                style = MaterialTheme.typography.labelMedium,
                color = if (isHolding || active) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}
