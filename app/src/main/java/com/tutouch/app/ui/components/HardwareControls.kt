package com.tutouch.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tutouch.app.ui.theme.TuTouchTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tactile skeuomorphic hardware key surface enforcing:
 * - Minimum 48x48dp touch target
 * - Sculpted top-lit vertical bevel gradient, specular rim edge, and soft resting shadow
 * - Draw-phase scale & depth press feedback via Modifier.graphicsLayer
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
    useBevel: Boolean = false,
    bevelTopColor: Color = TuTouchTokens.colors.keycapTop,
    bevelBottomColor: Color = TuTouchTokens.colors.keycapBottom,
    pressedTopColor: Color = TuTouchTokens.colors.keycapPressedTop,
    pressedBottomColor: Color = TuTouchTokens.colors.keycapPressedBottom,
    rimHighlightColor: Color = TuTouchTokens.colors.keycapRimLight,
    shadowElevation: Dp = 5.dp,
    minTouchSize: Dp = 48.dp,
    content: @Composable BoxScope.(pressed: Boolean) -> Unit,
) {
    val hw = TuTouchTokens.colors
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var isPressed by remember { mutableStateOf(false) }

    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.955f else 1f,
        animationSpec = tween(durationMillis = 70),
        label = "KeyPressScale",
    )

    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestRepeatable by rememberUpdatedState(repeatable)
    val latestOnDown by rememberUpdatedState(onDown)
    val latestOnUp by rememberUpdatedState(onUp)
    val latestOnTap by rememberUpdatedState(onTap)

    val activeBorder: BorderStroke? = when {
        useBevel && !isPressed -> BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(rimHighlightColor, outlineVariant),
            ),
        )
        useBevel && isPressed -> BorderStroke(1.dp, outlineVariant)
        else -> border
    }

    val shadowModifier = if (useBevel && shadowElevation > 0.dp && !isPressed) {
        Modifier.shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = hw.keycapShadow,
            spotColor = hw.keycapShadow,
            clip = false,
        )
    } else {
        Modifier
    }

    val surfaceModifier = if (useBevel) {
        Modifier.drawWithCache {
            val top = if (isPressed) pressedTopColor else bevelTopColor
            val bottom = if (isPressed) pressedBottomColor else bevelBottomColor
            val fillBrush = Brush.verticalGradient(colors = listOf(top, bottom))
            onDrawBehind {
                drawRect(brush = fillBrush)
            }
        }
    } else {
        Modifier.background(if (isPressed) pressedColor else containerColor)
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = minTouchSize, minHeight = minTouchSize)
            .graphicsLayer {
                val scale = scaleState.value
                scaleX = scale
                scaleY = scale
            }
            .then(shadowModifier)
            .clip(shape)
            .then(surfaceModifier)
            .then(if (activeBorder != null) Modifier.border(activeBorder, shape) else Modifier)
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
        contentAlignment = Alignment.Center,
    ) {
        content(isPressed)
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
    useBevel: Boolean = true,
    shadowElevation: Dp = 4.dp,
    content: @Composable BoxScope.(pressed: Boolean) -> Unit,
) {
    val hw = TuTouchTokens.colors
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val haptics = LocalHapticFeedback.current
    var isPressed by remember { mutableStateOf(false) }

    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = tween(durationMillis = 70),
        label = "MomentaryScale",
    )

    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestOnPressedChange by rememberUpdatedState(onPressedChange)
    val isActive = isPressed || highlighted

    val resolvedBorder = when {
        isActive -> activeBorder
        useBevel -> BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(colors = listOf(hw.keycapRimLight, outlineVariant)),
        )
        else -> border
    }

    val shadowModifier = if (useBevel && shadowElevation > 0.dp && !isPressed) {
        Modifier.shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = hw.keycapShadow,
            spotColor = hw.keycapShadow,
            clip = false,
        )
    } else {
        Modifier
    }

    val fillModifier = if (useBevel && !isActive) {
        Modifier.drawWithCache {
            val fillBrush = Brush.verticalGradient(colors = listOf(hw.keycapTop, hw.keycapBottom))
            onDrawBehind {
                drawRect(brush = fillBrush)
            }
        }
    } else if (useBevel && isPressed && !highlighted) {
        Modifier.drawWithCache {
            val fillBrush = Brush.verticalGradient(
                colors = listOf(hw.keycapPressedTop, hw.keycapPressedBottom),
            )
            onDrawBehind {
                drawRect(brush = fillBrush)
            }
        }
    } else {
        Modifier.background(if (isActive) activeColor else containerColor)
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                val scale = scaleState.value
                scaleX = scale
                scaleY = scale
            }
            .then(shadowModifier)
            .clip(shape)
            .then(fillModifier)
            .then(if (resolvedBorder != null) Modifier.border(resolvedBorder, shape) else Modifier)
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
        contentAlignment = Alignment.Center,
    ) {
        content(isPressed)
    }
}

/**
 * Recessed skeuomorphic housing tray (used for top mode troughs, vertical rockers, and the D-Pad dish).
 */
@Composable
fun SkeuoRecessedContainer(
    shape: Shape,
    modifier: Modifier = Modifier,
    topColor: Color = TuTouchTokens.colors.recessedWellTop,
    bottomColor: Color = TuTouchTokens.colors.recessedWellBottom,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val hw = TuTouchTokens.colors
    Box(
        modifier = modifier
            .clip(shape)
            .drawWithCache {
                val brush = Brush.verticalGradient(colors = listOf(topColor, bottomColor))
                onDrawBehind {
                    drawRect(brush = brush)
                }
            }
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            borderColor,
                            hw.keycapRimLight.copy(alpha = if (hw.isLight) 0.7f else 0.35f),
                        ),
                    ),
                ),
                shape = shape,
            ),
        contentAlignment = contentAlignment,
        content = content,
    )
}

/**
 * Raised clickable skeuomorphic button for discrete UI actions (e.g. opening Keyboard sheet or guarded Power).
 */
@Composable
fun SkeuoActionButton(
    contentDescriptionText: String,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    topColor: Color = TuTouchTokens.colors.keycapTop,
    bottomColor: Color = TuTouchTokens.colors.keycapBottom,
    rimColor: Color = TuTouchTokens.colors.keycapRimLight,
    borderBottomColor: Color = MaterialTheme.colorScheme.outlineVariant,
    shadowElevation: Dp = 4.dp,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val hw = TuTouchTokens.colors
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .then(
                if (enabled && shadowElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = shadowElevation,
                        shape = shape,
                        ambientColor = hw.keycapShadow,
                        spotColor = hw.keycapShadow,
                        clip = false,
                    )
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .drawWithCache {
                val brush = Brush.verticalGradient(colors = listOf(topColor, bottomColor))
                onDrawBehind {
                    drawRect(brush = brush)
                }
            }
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(colors = listOf(rimColor, borderBottomColor)),
                ),
                shape = shape,
            )
            .semantics {
                role = Role.Button
                contentDescription = contentDescriptionText
            }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

private const val KEY_REPEAT_INITIAL_DELAY_MS = 360L
private const val KEY_REPEAT_INTERVAL_MS = 95L
