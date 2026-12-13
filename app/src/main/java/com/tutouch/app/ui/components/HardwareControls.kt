package com.tutouch.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tutouch.app.ui.theme.TuTouchTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shared tactile hardware key surface enforcing:
 * - Minimum 48x48dp touch target
 * - Draw-phase scale feedback via Modifier.graphicsLayer (zero recompositions during press tween)
 * - Safe press/release pairing for both discrete HID buttons and repeatable controls
 */
@Composable
fun TactileHoldKey(
    contentDescriptionText: String,
    shape: Shape,
    hapticsEnabled: Boolean,
    repeatable: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = TuTouchTokens.colors.keycapResting,
    pressedColor: Color = TuTouchTokens.colors.keycapPressed,
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    content: @Composable BoxScope.(pressed: Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var isPressed by remember { mutableStateOf(false) }

    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 70),
        label = "KeyPressScale",
    )

    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestRepeatable by rememberUpdatedState(repeatable)
    val latestOnDown by rememberUpdatedState(onDown)
    val latestOnUp by rememberUpdatedState(onUp)
    val latestOnTap by rememberUpdatedState(onTap)

    Surface(
        shape = shape,
        color = if (isPressed) pressedColor else containerColor,
        border = border,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                val scale = scaleState.value
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                role = Role.Button
                contentDescription = contentDescriptionText
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    if (latestHaptics) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }

                    val repeatJob = if (latestRepeatable) {
                        scope.launch {
                            latestOnTap()
                            delay(KEY_REPEAT_INITIAL_DELAY_MS)
                            while (true) {
                                latestOnTap()
                                delay(KEY_REPEAT_INTERVAL_MS)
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

/**
 * Simple moment-press tactile surface (e.g. Hold Aim or physical mouse button) that
 * reports exact boolean press state without key-repeat coroutines.
 */
@Composable
fun TactileMomentaryKey(
    contentDescriptionText: String,
    shape: Shape,
    hapticsEnabled: Boolean,
    highlighted: Boolean,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = TuTouchTokens.colors.keycapResting,
    activeColor: Color = MaterialTheme.colorScheme.primaryContainer,
    border: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    activeBorder: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
    content: @Composable BoxScope.(pressed: Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var isPressed by remember { mutableStateOf(false) }

    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 70),
        label = "MomentaryScale",
    )

    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestOnPressedChange by rememberUpdatedState(onPressedChange)
    val isActive = isPressed || highlighted

    Surface(
        shape = shape,
        color = if (isActive) activeColor else containerColor,
        border = if (isActive) activeBorder else border,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                val scale = scaleState.value
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                role = Role.Button
                contentDescription = contentDescriptionText
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    if (latestHaptics) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    latestOnPressedChange(true)
                    try {
                        waitForUpOrCancellation()
                    } finally {
                        isPressed = false
                        latestOnPressedChange(false)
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

private const val KEY_REPEAT_INITIAL_DELAY_MS = 360L
private const val KEY_REPEAT_INTERVAL_MS = 95L
