package com.tutouch.app.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Input
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tutouch.app.data.ControllerMode
import com.tutouch.app.hid.HidConstants
import com.tutouch.app.hid.HostProfile
import com.tutouch.app.hid.RemoteAction
import com.tutouch.app.hid.TrackpadMotionMath
import com.tutouch.app.hid.TwoFingerGesture
import com.tutouch.app.ui.components.TactileHoldKey
import com.tutouch.app.ui.components.TactileMomentaryKey
import com.tutouch.app.ui.theme.TuTouchTokens
import kotlin.math.abs

/**
 * Single unified remote surface designed for effortless one-handed & elder-friendly control:
 * - Full-width D-Pad / Touchpad mode switch at the top (never shifts position)
 * - Prominent labeled Keyboard button right in the main thumb zone in both modes
 * - High-contrast Back, Home, Source, Mute, labeled Vol − / Vol +, and Media always reachable
 */
@Composable
fun ControllerScreen(
    mode: ControllerMode,
    activeProfile: HostProfile,
    showPresenterMode: Boolean,
    touchpadSensitivity: Float,
    scrollSensitivity: Float,
    horizontalScrollEnabled: Boolean,
    pointerAcceleration: Boolean,
    isDragLocked: Boolean,
    hasGyroscope: Boolean,
    isAirMouseActive: Boolean,
    hapticsEnabled: Boolean,
    onModeChange: (ControllerMode) -> Unit,
    onOpenKeyboard: () -> Unit,
    onActionDown: (RemoteAction) -> Unit,
    onActionUp: (RemoteAction) -> Unit,
    onTapAction: (RemoteAction) -> Unit,
    onTapKey: (keyCode: Int, modifiers: Int) -> Unit,
    onMouseMove: (dx: Int, dy: Int) -> Unit,
    onMouseScroll: (wheel: Int) -> Unit,
    onMouseHorizontalScroll: (wheel: Int) -> Unit,
    onPinchZoom: (step: Int) -> Unit,
    onEndModifiedScroll: () -> Unit,
    onMouseClick: (buttonMask: Int) -> Unit,
    onMouseButtonChange: (buttonMask: Int, pressed: Boolean) -> Unit,
    onToggleDragLock: () -> Unit,
    onSetAirMouseActive: (Boolean) -> Unit,
    onToggleAirMouse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val presenterVisible = showPresenterMode ||
        activeProfile == HostProfile.DESKTOP ||
        mode == ControllerMode.PRESENTER

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Stable full-width mode switcher (shows Slides tab for Desktop hosts or when enabled)
        StageModeSwitch(
            mode = mode,
            showPresenter = presenterVisible,
            onModeChange = { next ->
                if (hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onModeChange(next)
            },
        )

        // Primary interactive stage (fills remaining center area)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            when (mode) {
                ControllerMode.DPAD -> {
                    DPadStage(
                        hapticsEnabled = hapticsEnabled,
                        onActionDown = onActionDown,
                        onActionUp = onActionUp,
                        onTapAction = onTapAction,
                    )
                }

                ControllerMode.TRACKPAD -> {
                    TrackpadStage(
                        touchpadSensitivity = touchpadSensitivity,
                        scrollSensitivity = scrollSensitivity,
                        horizontalScrollEnabled = horizontalScrollEnabled,
                        pointerAcceleration = pointerAcceleration,
                        isDragLocked = isDragLocked,
                        hasGyroscope = hasGyroscope,
                        isAirMouseActive = isAirMouseActive,
                        hapticsEnabled = hapticsEnabled,
                        onMouseMove = onMouseMove,
                        onMouseScroll = onMouseScroll,
                        onMouseHorizontalScroll = onMouseHorizontalScroll,
                        onPinchZoom = onPinchZoom,
                        onEndModifiedScroll = onEndModifiedScroll,
                        onMouseClick = onMouseClick,
                        onMouseButtonChange = onMouseButtonChange,
                        onToggleDragLock = {
                            if (hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onToggleDragLock()
                        },
                        onSetAirMouseActive = onSetAirMouseActive,
                        onToggleAirMouse = {
                            if (hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onToggleAirMouse()
                        },
                    )
                }

                ControllerMode.PRESENTER -> {
                    PresenterStage(
                        hasGyroscope = hasGyroscope,
                        isAirMouseActive = isAirMouseActive,
                        hapticsEnabled = hapticsEnabled,
                        onTapKey = onTapKey,
                        onMouseButtonChange = onMouseButtonChange,
                        onSetAirMouseActive = onSetAirMouseActive,
                    )
                }
            }
        }

        // Permanent lower thumb deck with prominent Keyboard button (always visible)
        PermanentThumbDeck(
            activeProfile = activeProfile,
            hapticsEnabled = hapticsEnabled,
            onOpenKeyboard = {
                if (hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onOpenKeyboard()
            },
            onActionDown = onActionDown,
            onActionUp = onActionUp,
            onTapAction = onTapAction,
        )
    }
}

@Composable
private fun StageModeSwitch(
    mode: ControllerMode,
    showPresenter: Boolean,
    onModeChange: (ControllerMode) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ModeSegmentButton(
                label = "D-Pad",
                icon = Icons.Rounded.Gamepad,
                selected = mode == ControllerMode.DPAD,
                compact = showPresenter,
                onClick = { onModeChange(ControllerMode.DPAD) },
                modifier = Modifier.weight(1f),
            )
            ModeSegmentButton(
                label = "Touchpad",
                icon = Icons.Rounded.TouchApp,
                selected = mode == ControllerMode.TRACKPAD,
                compact = showPresenter,
                onClick = { onModeChange(ControllerMode.TRACKPAD) },
                modifier = Modifier.weight(if (showPresenter) 1.12f else 1f),
            )
            if (showPresenter) {
                ModeSegmentButton(
                    label = "Slides",
                    icon = Icons.Rounded.Slideshow,
                    selected = mode == ControllerMode.PRESENTER,
                    compact = true,
                    onClick = { onModeChange(ControllerMode.PRESENTER) },
                    modifier = Modifier.weight(0.95f),
                )
            }
        }
    }
}

@Composable
private fun ModeSegmentButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (selected) {
        TuTouchTokens.colors.keycapPressed
    } else {
        Color.Transparent
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(999.dp))
            .background(bgColor)
            .semantics {
                role = Role.Tab
                this.selected = selected
                contentDescription = "$label mode"
            }
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(if (compact) 16.dp else 18.dp),
            tint = if (selected) MaterialTheme.colorScheme.primary else contentColor,
        )
        Spacer(modifier = Modifier.width(if (compact) 5.dp else 8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PresenterStage(
    hasGyroscope: Boolean,
    isAirMouseActive: Boolean,
    hapticsEnabled: Boolean,
    onTapKey: (keyCode: Int, modifiers: Int) -> Unit,
    onMouseButtonChange: (buttonMask: Int, pressed: Boolean) -> Unit,
    onSetAirMouseActive: (Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current

    fun triggerClickHaptic() {
        if (hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Slideshow utility bar: Start (F5) · Black Screen (B) · End (Esc)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PresenterUtilityKey(
                label = "Start (F5)",
                icon = Icons.Rounded.PlayArrow,
                iconTint = MaterialTheme.colorScheme.primary,
                onClick = {
                    triggerClickHaptic()
                    onTapKey(HidConstants.KEY_F5, HidConstants.MOD_NONE)
                },
                modifier = Modifier.weight(1.1f),
            )
            PresenterUtilityKey(
                label = "Black (B)",
                icon = Icons.Rounded.DarkMode,
                iconTint = MaterialTheme.colorScheme.secondary,
                onClick = {
                    triggerClickHaptic()
                    onTapKey(HidConstants.KEY_A + ('b' - 'a'), HidConstants.MOD_NONE)
                },
                modifier = Modifier.weight(1f),
            )
            PresenterUtilityKey(
                label = "End (Esc)",
                icon = Icons.Rounded.Close,
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = {
                    triggerClickHaptic()
                    onTapKey(HidConstants.KEY_ESCAPE, HidConstants.MOD_NONE)
                },
                modifier = Modifier.weight(1f),
            )
        }

        // Secondary Previous Slide actuator (distinct size & surface for eyes-free feel)
        TactileHoldKey(
            contentDescriptionText = "Previous slide",
            shape = MaterialTheme.shapes.large,
            containerColor = TuTouchTokens.colors.keycapResting,
            pressedColor = TuTouchTokens.colors.keycapPressed,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            hapticsEnabled = hapticsEnabled,
            repeatable = false,
            onDown = { onTapKey(HidConstants.KEY_LEFT_ARROW, HidConstants.MOD_NONE) },
            onUp = {},
            onTap = { onTapKey(HidConstants.KEY_LEFT_ARROW, HidConstants.MOD_NONE) },
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.68f),
        ) { pressed ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = null,
                    modifier = Modifier.size(30.dp),
                    tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Previous Slide",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        // Primary oversized Next Slide actuator resting in the main thumb zone
        TactileHoldKey(
            contentDescriptionText = "Next slide",
            shape = MaterialTheme.shapes.large,
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
            pressedColor = MaterialTheme.colorScheme.primary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            hapticsEnabled = hapticsEnabled,
            repeatable = false,
            onDown = { onTapKey(HidConstants.KEY_RIGHT_ARROW, HidConstants.MOD_NONE) },
            onUp = {},
            onTap = { onTapKey(HidConstants.KEY_RIGHT_ARROW, HidConstants.MOD_NONE) },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.32f),
        ) { pressed ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Next Slide",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (pressed) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = if (pressed) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
        }

        // Laser pointer (Hold-to-Aim Air Mouse) + Left Click bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (hasGyroscope) {
                TactileMomentaryKey(
                    contentDescriptionText = "Hold to aim pointer with Air Mouse",
                    shape = MaterialTheme.shapes.medium,
                    hapticsEnabled = hapticsEnabled,
                    highlighted = isAirMouseActive,
                    onPressedChange = onSetAirMouseActive,
                    modifier = Modifier
                        .weight(1.5f)
                        .fillMaxHeight(),
                ) { pressed ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (pressed || isAirMouseActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            },
                        )
                        Text(
                            text = if (isAirMouseActive) "Pointer Live" else "Hold to Aim Pointer",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (pressed || isAirMouseActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1.5f)
                        .fillMaxHeight(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Aim Pointer (No Gyro)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            TactileMomentaryKey(
                contentDescriptionText = "Left click",
                shape = MaterialTheme.shapes.medium,
                hapticsEnabled = hapticsEnabled,
                highlighted = false,
                onPressedChange = { pressed ->
                    onMouseButtonChange(HidConstants.MOUSE_BUTTON_LEFT, pressed)
                },
                modifier = Modifier
                    .weight(0.75f)
                    .fillMaxHeight(),
            ) { pressed ->
                Text(
                    text = "Click",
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
}

@Composable
private fun PresenterUtilityKey(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = TuTouchTokens.colors.keycapResting,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxHeight(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
                tint = iconTint,
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DPadStage(
    hapticsEnabled: Boolean,
    onActionDown: (RemoteAction) -> Unit,
    onActionUp: (RemoteAction) -> Unit,
    onTapAction: (RemoteAction) -> Unit,
) {
    // Sculpted circular directional actuator centered with generous breathing room
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .sizeIn(maxWidth = 256.dp, maxHeight = 256.dp)
                .aspectRatio(1f),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Up
                TactileHoldKey(
                    contentDescriptionText = "Navigate up",
                    shape = RoundedCornerShape(28.dp),
                    containerColor = Color.Transparent,
                    pressedColor = TuTouchTokens.colors.keycapPressed,
                    border = null,
                    hapticsEnabled = hapticsEnabled,
                    repeatable = true,
                    onDown = { onActionDown(RemoteAction.DPAD_UP) },
                    onUp = { onActionUp(RemoteAction.DPAD_UP) },
                    onTap = { onTapAction(RemoteAction.DPAD_UP) },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .size(width = 100.dp, height = 66.dp),
                ) { pressed ->
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = null,
                        modifier = Modifier.size(38.dp),
                        tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }

                // Down
                TactileHoldKey(
                    contentDescriptionText = "Navigate down",
                    shape = RoundedCornerShape(28.dp),
                    containerColor = Color.Transparent,
                    pressedColor = TuTouchTokens.colors.keycapPressed,
                    border = null,
                    hapticsEnabled = hapticsEnabled,
                    repeatable = true,
                    onDown = { onActionDown(RemoteAction.DPAD_DOWN) },
                    onUp = { onActionUp(RemoteAction.DPAD_DOWN) },
                    onTap = { onTapAction(RemoteAction.DPAD_DOWN) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .size(width = 100.dp, height = 66.dp),
                ) { pressed ->
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(38.dp),
                        tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }

                // Left
                TactileHoldKey(
                    contentDescriptionText = "Navigate left",
                    shape = RoundedCornerShape(28.dp),
                    containerColor = Color.Transparent,
                    pressedColor = TuTouchTokens.colors.keycapPressed,
                    border = null,
                    hapticsEnabled = hapticsEnabled,
                    repeatable = true,
                    onDown = { onActionDown(RemoteAction.DPAD_LEFT) },
                    onUp = { onActionUp(RemoteAction.DPAD_LEFT) },
                    onTap = { onTapAction(RemoteAction.DPAD_LEFT) },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 10.dp)
                        .size(width = 66.dp, height = 100.dp),
                ) { pressed ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = null,
                        modifier = Modifier.size(38.dp),
                        tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }

                // Right
                TactileHoldKey(
                    contentDescriptionText = "Navigate right",
                    shape = RoundedCornerShape(28.dp),
                    containerColor = Color.Transparent,
                    pressedColor = TuTouchTokens.colors.keycapPressed,
                    border = null,
                    hapticsEnabled = hapticsEnabled,
                    repeatable = true,
                    onDown = { onActionDown(RemoteAction.DPAD_RIGHT) },
                    onUp = { onActionUp(RemoteAction.DPAD_RIGHT) },
                    onTap = { onTapAction(RemoteAction.DPAD_RIGHT) },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .size(width = 66.dp, height = 100.dp),
                ) { pressed ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(38.dp),
                        tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }

                // Signature recessed OK actuator
                TactileHoldKey(
                    contentDescriptionText = "Confirm OK",
                    shape = CircleShape,
                    containerColor = TuTouchTokens.colors.keycapResting,
                    pressedColor = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    hapticsEnabled = hapticsEnabled,
                    repeatable = false,
                    onDown = { onActionDown(RemoteAction.OK) },
                    onUp = { onActionUp(RemoteAction.OK) },
                    onTap = { onTapAction(RemoteAction.OK) },
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(92.dp),
                ) { pressed ->
                    Text(
                        text = "OK",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (pressed) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackpadStage(
    touchpadSensitivity: Float,
    scrollSensitivity: Float,
    horizontalScrollEnabled: Boolean,
    pointerAcceleration: Boolean,
    isDragLocked: Boolean,
    hasGyroscope: Boolean,
    isAirMouseActive: Boolean,
    hapticsEnabled: Boolean,
    onMouseMove: (dx: Int, dy: Int) -> Unit,
    onMouseScroll: (wheel: Int) -> Unit,
    onMouseHorizontalScroll: (wheel: Int) -> Unit,
    onPinchZoom: (step: Int) -> Unit,
    onEndModifiedScroll: () -> Unit,
    onMouseClick: (buttonMask: Int) -> Unit,
    onMouseButtonChange: (buttonMask: Int, pressed: Boolean) -> Unit,
    onToggleDragLock: () -> Unit,
    onSetAirMouseActive: (Boolean) -> Unit,
    onToggleAirMouse: () -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val tapSlopPx = remember(density) { with(density) { 12.dp.toPx() } }
    val densityScale = density.density.coerceAtLeast(1f)

    val latestTouchSens by rememberUpdatedState(touchpadSensitivity)
    val latestScrollSens by rememberUpdatedState(scrollSensitivity)
    val latestHorizontalScroll by rememberUpdatedState(horizontalScrollEnabled)
    val latestPointerAccel by rememberUpdatedState(pointerAcceleration)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestOnMove by rememberUpdatedState(onMouseMove)
    val latestOnScroll by rememberUpdatedState(onMouseScroll)
    val latestOnHorizontalScroll by rememberUpdatedState(onMouseHorizontalScroll)
    val latestOnPinchZoom by rememberUpdatedState(onPinchZoom)
    val latestOnEndModifiedScroll by rememberUpdatedState(onEndModifiedScroll)
    val latestOnClick by rememberUpdatedState(onMouseClick)

    // Read strictly inside drawWithCache -> onDrawBehind so 120Hz finger motion causes 0 recompositions
    val touchOffsetState = remember { mutableStateOf(Offset.Unspecified) }

    val wellColor = TuTouchTokens.colors.trackpadWell
    val reticleColor = TuTouchTokens.colors.trackpadDot
    val touchGlowTint = MaterialTheme.colorScheme.primary
    val borderColor = when {
        isAirMouseActive -> MaterialTheme.colorScheme.primary
        isDragLocked -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Clear labeled Trackpad options row (Drag Lock + Air Mouse)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TrackpadOptionPill(
                label = if (isDragLocked) "Drag Lock: On" else "Drag Lock",
                icon = if (isDragLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                active = isDragLocked,
                enabled = true,
                useSecondaryAccent = true,
                onClick = onToggleDragLock,
                modifier = Modifier.weight(1f),
            )
            TrackpadOptionPill(
                label = when {
                    !hasGyroscope -> "Air Mouse (No Gyro)"
                    isAirMouseActive -> "Air Mouse: On"
                    else -> "Air Mouse"
                },
                icon = Icons.Rounded.ScreenRotation,
                active = isAirMouseActive,
                enabled = hasGyroscope,
                useSecondaryAccent = false,
                onClick = onToggleAirMouse,
                modifier = Modifier.weight(1f),
            )
        }

        // Recessed matte trackpad well
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = MaterialTheme.shapes.large,
            color = wellColor,
            border = BorderStroke(if (isAirMouseActive || isDragLocked) 1.5.dp else 1.dp, borderColor),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val inset = 18.dp.toPx()
                        val cornerLen = 10.dp.toPx()
                        val strokePx = 1.2.dp.toPx()
                        val glowRadius = 56.dp.toPx()
                        // Cached once on size change so 120Hz touch draws allocate zero objects
                        val glowBrush = Brush.radialGradient(
                            colors = listOf(
                                touchGlowTint.copy(alpha = 0.24f),
                                Color.Transparent,
                            ),
                            center = Offset.Zero,
                            radius = glowRadius,
                        )

                        onDrawBehind {
                            drawLine(reticleColor, Offset(inset, inset), Offset(inset + cornerLen, inset), strokePx)
                            drawLine(reticleColor, Offset(inset, inset), Offset(inset, inset + cornerLen), strokePx)

                            drawLine(reticleColor, Offset(size.width - inset, inset), Offset(size.width - inset - cornerLen, inset), strokePx)
                            drawLine(reticleColor, Offset(size.width - inset, inset), Offset(size.width - inset, inset + cornerLen), strokePx)

                            drawLine(reticleColor, Offset(inset, size.height - inset), Offset(inset + cornerLen, size.height - inset), strokePx)
                            drawLine(reticleColor, Offset(inset, size.height - inset), Offset(inset, size.height - inset - cornerLen), strokePx)

                            drawLine(reticleColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset - cornerLen, size.height - inset), strokePx)
                            drawLine(reticleColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - cornerLen), strokePx)

                            val pos = touchOffsetState.value
                            if (pos != Offset.Unspecified) {
                                translate(left = pos.x, top = pos.y) {
                                    drawCircle(
                                        brush = glowBrush,
                                        radius = glowRadius,
                                        center = Offset.Zero,
                                    )
                                }
                            }
                        }
                    }
                    .pointerInput(tapSlopPx, densityScale) {
                        awaitEachGesture {
                            val firstDown = awaitFirstDown(requireUnconsumed = false)
                            firstDown.consume()
                            touchOffsetState.value = firstDown.position

                            val startTimeMs = SystemClock.uptimeMillis()
                            var maxPointers = 1
                            var totalDistancePx = 0f
                            var accumX = 0f
                            var accumY = 0f
                            var accumScroll = 0f
                            var accumHorizontalScroll = 0f
                            var accumZoom = 0f
                            var twoFingerGesture = TwoFingerGesture.UNDECIDED
                            var netSpanDp = 0f
                            var netScrollYDp = 0f
                            var netScrollXDp = 0f
                            var usedModifiedWheel = false

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressedChanges = event.changes.filter { it.pressed }
                                    if (pressedChanges.isEmpty()) break

                                    maxPointers = maxOf(maxPointers, pressedChanges.size)
                                    touchOffsetState.value = pressedChanges.first().position

                                    if (pressedChanges.size == 1 && maxPointers == 1) {
                                        val change = pressedChanges.first()
                                        val delta = change.positionChange()
                                        if (delta != Offset.Zero) {
                                            totalDistancePx += delta.getDistance()
                                            val step = TrackpadMotionMath.computePointerDelta(
                                                deltaPxX = delta.x,
                                                deltaPxY = delta.y,
                                                densityScale = densityScale,
                                                sensitivity = latestTouchSens,
                                                accelerationEnabled = latestPointerAccel,
                                                baseGain = POINTER_BASE_GAIN,
                                            )
                                            accumX += step.dx
                                            accumY += step.dy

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
                                        val first = pressedChanges[0]
                                        val second = pressedChanges[1]
                                        val prevSpanPx = (second.previousPosition - first.previousPosition).getDistance()
                                        val currSpanPx = (second.position - first.position).getDistance()
                                        val spanDeltaDp = (currSpanPx - prevSpanPx) / densityScale
                                        val avgDxPx = (first.positionChange().x + second.positionChange().x) / 2f
                                        val avgDyPx = (first.positionChange().y + second.positionChange().y) / 2f
                                        val avgDxDp = avgDxPx / densityScale
                                        val avgDyDp = avgDyPx / densityScale

                                        totalDistancePx += abs(avgDxPx) + abs(avgDyPx) + abs(currSpanPx - prevSpanPx) * 0.5f

                                        if (twoFingerGesture == TwoFingerGesture.UNDECIDED) {
                                            netSpanDp += spanDeltaDp
                                            netScrollYDp += avgDyDp
                                            netScrollXDp += avgDxDp
                                            twoFingerGesture = TrackpadMotionMath.decideTwoFingerGesture(
                                                absSpanTravelDp = abs(netSpanDp),
                                                absScrollTravelDp = abs(netScrollYDp),
                                                absHorizontalTravelDp = abs(netScrollXDp),
                                                horizontalScrollEnabled = latestHorizontalScroll,
                                            )
                                        }

                                        when (twoFingerGesture) {
                                            TwoFingerGesture.PINCH -> {
                                                if (spanDeltaDp != 0f) {
                                                    accumZoom += spanDeltaDp * PINCH_ZOOM_GAIN
                                                    val zoomStep = accumZoom.toInt().coerceIn(-4, 4)
                                                    if (zoomStep != 0) {
                                                        accumZoom -= zoomStep
                                                        usedModifiedWheel = true
                                                        latestOnPinchZoom(zoomStep)
                                                    }
                                                }
                                            }

                                            TwoFingerGesture.SCROLL -> {
                                                if (avgDyPx != 0f) {
                                                    val scrollGain = (latestScrollSens * SCROLL_BASE_GAIN) / densityScale
                                                    accumScroll += avgDyPx * scrollGain

                                                    val wheel = accumScroll.toInt().coerceIn(-12, 12)
                                                    if (wheel != 0) {
                                                        accumScroll -= wheel
                                                        latestOnScroll(wheel)
                                                    }
                                                }
                                            }

                                            TwoFingerGesture.HORIZONTAL_SCROLL -> {
                                                if (avgDxPx != 0f) {
                                                    val scrollGain = (latestScrollSens * HORIZONTAL_SCROLL_BASE_GAIN) / densityScale
                                                    accumHorizontalScroll += avgDxPx * scrollGain

                                                    val wheel = accumHorizontalScroll.toInt().coerceIn(-6, 6)
                                                    if (wheel != 0) {
                                                        accumHorizontalScroll -= wheel
                                                        usedModifiedWheel = true
                                                        latestOnHorizontalScroll(wheel)
                                                    }
                                                }
                                            }

                                            TwoFingerGesture.UNDECIDED -> Unit
                                        }

                                        for (i in pressedChanges.indices) {
                                            pressedChanges[i].consume()
                                        }
                                    }
                                }
                            } finally {
                                touchOffsetState.value = Offset.Unspecified
                                if (usedModifiedWheel) {
                                    latestOnEndModifiedScroll()
                                }
                            }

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
                val hintText = when {
                    isAirMouseActive -> "Air Mouse live — move phone to aim"
                    isDragLocked -> "Drag lock active — left click held"
                    else -> "Slide to move · 2 fingers to scroll or pinch to zoom"
                }
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        isAirMouseActive -> MaterialTheme.colorScheme.primary
                        isDragLocked -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Tactile mouse paddle bar (Left | Hold Aim or Mid | Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TactileMomentaryKey(
                contentDescriptionText = "Left click",
                shape = MaterialTheme.shapes.medium,
                hapticsEnabled = hapticsEnabled,
                highlighted = isDragLocked,
                onPressedChange = { pressed ->
                    onMouseButtonChange(HidConstants.MOUSE_BUTTON_LEFT, pressed)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) { pressed ->
                Text(
                    text = "Left Click",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (pressed || isDragLocked) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (hasGyroscope) {
                TactileMomentaryKey(
                    contentDescriptionText = "Hold to aim with Air Mouse",
                    shape = MaterialTheme.shapes.medium,
                    hapticsEnabled = hapticsEnabled,
                    highlighted = isAirMouseActive,
                    onPressedChange = onSetAirMouseActive,
                    modifier = Modifier
                        .weight(0.85f)
                        .fillMaxHeight(),
                ) { pressed ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (pressed || isAirMouseActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.secondary
                            },
                        )
                        Text(
                            text = "Aim",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (pressed || isAirMouseActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            } else {
                TactileMomentaryKey(
                    contentDescriptionText = "Middle click",
                    shape = MaterialTheme.shapes.medium,
                    hapticsEnabled = hapticsEnabled,
                    highlighted = false,
                    onPressedChange = { pressed ->
                        onMouseButtonChange(HidConstants.MOUSE_BUTTON_MIDDLE, pressed)
                    },
                    modifier = Modifier
                        .width(68.dp)
                        .fillMaxHeight(),
                ) {
                    Text(
                        text = "Mid",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            TactileMomentaryKey(
                contentDescriptionText = "Right click",
                shape = MaterialTheme.shapes.medium,
                hapticsEnabled = hapticsEnabled,
                highlighted = false,
                onPressedChange = { pressed ->
                    onMouseButtonChange(HidConstants.MOUSE_BUTTON_RIGHT, pressed)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) { pressed ->
                Text(
                    text = "Right Click",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (pressed) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TrackpadOptionPill(
    label: String,
    icon: ImageVector,
    active: Boolean,
    enabled: Boolean,
    useSecondaryAccent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainerLow
        active && useSecondaryAccent -> MaterialTheme.colorScheme.secondaryContainer
        active -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = when {
        !enabled -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        active && useSecondaryAccent -> MaterialTheme.colorScheme.secondary
        active -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        active && useSecondaryAccent -> MaterialTheme.colorScheme.onSecondaryContainer
        active -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .semantics {
                role = Role.Switch
                selected = active
                contentDescription = label
            }
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
                tint = when {
                    !enabled -> contentColor
                    active && useSecondaryAccent -> MaterialTheme.colorScheme.secondary
                    active -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.secondary
                },
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PermanentThumbDeck(
    activeProfile: HostProfile,
    hapticsEnabled: Boolean,
    onOpenKeyboard: () -> Unit,
    onActionDown: (RemoteAction) -> Unit,
    onActionUp: (RemoteAction) -> Unit,
    onTapAction: (RemoteAction) -> Unit,
) {
    val homeLabel = if (activeProfile == HostProfile.DESKTOP) "Super" else "Home"
    val sourceLabel = if (activeProfile == HostProfile.DESKTOP) "Switch" else "Source"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Prominent Keyboard bar right in the thumb & eye zone (paired cleanly with Menu)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                onClick = onOpenKeyboard,
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .weight(1.75f)
                    .fillMaxHeight(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = null,
                        modifier = Modifier.size(21.dp),
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Keyboard",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                    )
                }
            }

            TactileHoldKey(
                contentDescriptionText = "Menu",
                shape = MaterialTheme.shapes.medium,
                containerColor = TuTouchTokens.colors.keycapResting,
                pressedColor = TuTouchTokens.colors.keycapPressed,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                hapticsEnabled = hapticsEnabled,
                repeatable = false,
                onDown = { onActionDown(RemoteAction.MENU) },
                onUp = { onActionUp(RemoteAction.MENU) },
                onTap = { onTapAction(RemoteAction.MENU) },
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight(),
            ) { pressed ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Menu",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Core 4-button navigation strip (high-contrast labels for dim living rooms)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DeckActionKey(
                label = "Back",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                hapticsEnabled = hapticsEnabled,
                onDown = { onActionDown(RemoteAction.BACK) },
                onUp = { onActionUp(RemoteAction.BACK) },
                onTap = { onTapAction(RemoteAction.BACK) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            DeckActionKey(
                label = homeLabel,
                icon = Icons.Rounded.Home,
                hapticsEnabled = hapticsEnabled,
                emphasized = true,
                onDown = { onActionDown(RemoteAction.HOME) },
                onUp = { onActionUp(RemoteAction.HOME) },
                onTap = { onTapAction(RemoteAction.HOME) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            DeckActionKey(
                label = sourceLabel,
                icon = Icons.AutoMirrored.Rounded.Input,
                hapticsEnabled = hapticsEnabled,
                onDown = { onActionDown(RemoteAction.SOURCE) },
                onUp = { onActionUp(RemoteAction.SOURCE) },
                onTap = { onTapAction(RemoteAction.SOURCE) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            DeckActionKey(
                label = "Mute",
                icon = Icons.AutoMirrored.Rounded.VolumeOff,
                hapticsEnabled = hapticsEnabled,
                onDown = { onActionDown(RemoteAction.MUTE) },
                onUp = { onActionUp(RemoteAction.MUTE) },
                onTap = { onTapAction(RemoteAction.MUTE) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        // Bottom hardware strip: clearly labeled Vol − / Vol + rocker + Media transport
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Unified Volume Rocker with explicit Vol − / Vol + labels
            Surface(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TactileHoldKey(
                        contentDescriptionText = "Volume down",
                        shape = RoundedCornerShape(999.dp),
                        containerColor = Color.Transparent,
                        pressedColor = TuTouchTokens.colors.keycapPressed,
                        border = null,
                        hapticsEnabled = hapticsEnabled,
                        repeatable = true,
                        onDown = { onActionDown(RemoteAction.VOLUME_DOWN) },
                        onUp = { onActionUp(RemoteAction.VOLUME_DOWN) },
                        onTap = { onTapAction(RemoteAction.VOLUME_DOWN) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) { pressed ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp),
                                tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Vol −",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    )

                    TactileHoldKey(
                        contentDescriptionText = "Volume up",
                        shape = RoundedCornerShape(999.dp),
                        containerColor = Color.Transparent,
                        pressedColor = TuTouchTokens.colors.keycapPressed,
                        border = null,
                        hapticsEnabled = hapticsEnabled,
                        repeatable = true,
                        onDown = { onActionDown(RemoteAction.VOLUME_UP) },
                        onUp = { onActionUp(RemoteAction.VOLUME_UP) },
                        onTap = { onTapAction(RemoteAction.VOLUME_UP) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) { pressed ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp),
                                tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Vol +",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Unified Media Transport
            Surface(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TactileHoldKey(
                        contentDescriptionText = "Previous track",
                        shape = RoundedCornerShape(999.dp),
                        containerColor = Color.Transparent,
                        pressedColor = TuTouchTokens.colors.keycapPressed,
                        border = null,
                        hapticsEnabled = hapticsEnabled,
                        repeatable = false,
                        onDown = { onActionDown(RemoteAction.MEDIA_PREV) },
                        onUp = { onActionUp(RemoteAction.MEDIA_PREV) },
                        onTap = { onTapAction(RemoteAction.MEDIA_PREV) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) { pressed ->
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    TactileHoldKey(
                        contentDescriptionText = "Play or pause",
                        shape = RoundedCornerShape(999.dp),
                        containerColor = TuTouchTokens.colors.keycapResting,
                        pressedColor = MaterialTheme.colorScheme.primary,
                        border = null,
                        hapticsEnabled = hapticsEnabled,
                        repeatable = false,
                        onDown = { onActionDown(RemoteAction.PLAY_PAUSE) },
                        onUp = { onActionUp(RemoteAction.PLAY_PAUSE) },
                        onTap = { onTapAction(RemoteAction.PLAY_PAUSE) },
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight(),
                    ) { pressed ->
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = if (pressed) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                    }

                    TactileHoldKey(
                        contentDescriptionText = "Next track",
                        shape = RoundedCornerShape(999.dp),
                        containerColor = Color.Transparent,
                        pressedColor = TuTouchTokens.colors.keycapPressed,
                        border = null,
                        hapticsEnabled = hapticsEnabled,
                        repeatable = false,
                        onDown = { onActionDown(RemoteAction.MEDIA_NEXT) },
                        onUp = { onActionUp(RemoteAction.MEDIA_NEXT) },
                        onTap = { onTapAction(RemoteAction.MEDIA_NEXT) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) { pressed ->
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckActionKey(
    label: String,
    icon: ImageVector,
    hapticsEnabled: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    TactileHoldKey(
        contentDescriptionText = label,
        shape = MaterialTheme.shapes.medium,
        containerColor = if (emphasized) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            TuTouchTokens.colors.keycapResting
        },
        pressedColor = TuTouchTokens.colors.keycapPressed,
        border = BorderStroke(
            1.dp,
            if (emphasized) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        hapticsEnabled = hapticsEnabled,
        repeatable = false,
        onDown = onDown,
        onUp = onUp,
        onTap = onTap,
        modifier = modifier,
    ) { pressed ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = when {
                    pressed || emphasized -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (emphasized) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val TAP_MAX_DURATION_MS = 280L
private const val POINTER_BASE_GAIN = TrackpadMotionMath.DEFAULT_POINTER_BASE_GAIN
private const val SCROLL_BASE_GAIN = 0.08f
private const val HORIZONTAL_SCROLL_BASE_GAIN = 0.09f
private const val PINCH_ZOOM_GAIN = 0.06f
