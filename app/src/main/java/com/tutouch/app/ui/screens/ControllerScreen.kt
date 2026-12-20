package com.tutouch.app.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tutouch.app.R
import com.tutouch.app.data.ControllerMode
import com.tutouch.app.hid.HidConstants
import com.tutouch.app.hid.HostProfile
import com.tutouch.app.hid.RemoteAction
import com.tutouch.app.hid.TrackpadMotionMath
import com.tutouch.app.hid.TwoFingerGesture
import com.tutouch.app.ui.components.SkeuoActionButton
import com.tutouch.app.ui.components.SkeuoRecessedContainer
import com.tutouch.app.ui.components.TactileHoldKey
import com.tutouch.app.ui.components.TactileMomentaryKey
import com.tutouch.app.ui.theme.TuTouchTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2

/**
 * TuTouch v2.0 adaptive controller surface (zero bottom navigation bar):
 * - Top recessed hardware switch flips cleanly between Remote, Touchpad, and Slides
 * - Each mode owns its full vertical screen budget without a permanent 3-row bottom deck
 * - Keyboard & Numpad opens as a slide-up sheet from one clear Burnished Sand trigger pill
 */
@Composable
fun ControllerScreen(
    mode: ControllerMode,
    activeProfile: HostProfile,
    isConnected: Boolean,
    connectedHostName: String?,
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
    onTriggerHostPower: () -> Unit,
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

    var showPowerConfirmDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Stable top recessed mode switch (no bottom navbar)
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

        // Purpose-built adaptive stage filling the entire remaining screen height
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when (mode) {
                ControllerMode.DPAD -> {
                    RemoteStage(
                        activeProfile = activeProfile,
                        hapticsEnabled = hapticsEnabled,
                        onRequestPower = {
                            if (hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            showPowerConfirmDialog = true
                        },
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

                ControllerMode.TRACKPAD -> {
                    TrackpadStage(
                        activeProfile = activeProfile,
                        touchpadSensitivity = touchpadSensitivity,
                        scrollSensitivity = scrollSensitivity,
                        horizontalScrollEnabled = horizontalScrollEnabled,
                        pointerAcceleration = pointerAcceleration,
                        isDragLocked = isDragLocked,
                        hasGyroscope = hasGyroscope,
                        isAirMouseActive = isAirMouseActive,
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
                        activeProfile = activeProfile,
                        hasGyroscope = hasGyroscope,
                        isAirMouseActive = isAirMouseActive,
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
                        onTapKey = onTapKey,
                        onMouseButtonChange = onMouseButtonChange,
                        onSetAirMouseActive = onSetAirMouseActive,
                    )
                }
            }
        }
    }

    if (showPowerConfirmDialog) {
        val targetName = connectedHostName ?: "connected device"
        AlertDialog(
            onDismissRequest = { showPowerConfirmDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = {
                Text(
                    text = if (isConnected) "Send Power / Sleep?" else "No device connected",
                    style = MaterialTheme.typography.titleMedium,
                )
            },
            text = {
                Text(
                    text = if (isConnected) {
                        "This sends a Bluetooth HID Power / Sleep command to $targetName. Support depends on your TV or computer."
                    } else {
                        "Connect to a paired TV or computer from the top device bar before sending a Power command."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPowerConfirmDialog = false
                        if (isConnected) {
                            onTriggerHostPower()
                        }
                    },
                ) {
                    Text(
                        text = if (isConnected) "Send Power" else "OK",
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            dismissButton = if (isConnected) {
                {
                    TextButton(onClick = { showPowerConfirmDialog = false }) {
                        Text("Cancel")
                    }
                }
            } else {
                null
            },
        )
    }
}

@Composable
private fun StageModeSwitch(
    mode: ControllerMode,
    showPresenter: Boolean,
    onModeChange: (ControllerMode) -> Unit,
) {
    SkeuoRecessedContainer(
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ModeSegmentButton(
                label = "Remote",
                icon = Icons.Rounded.SettingsRemote,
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
    val hw = TuTouchTokens.colors
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val pillShape = RoundedCornerShape(999.dp)
    val selectedModifiers = if (selected) {
        Modifier
            .shadow(
                elevation = 3.dp,
                shape = pillShape,
                ambientColor = hw.keycapShadow,
                spotColor = hw.keycapShadow,
                clip = false,
            )
            .clip(pillShape)
            .drawWithCache {
                val fill = Brush.verticalGradient(colors = listOf(hw.keycapTop, hw.keycapBottom))
                onDrawBehind { drawRect(brush = fill) }
            }
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(colors = listOf(hw.keycapRimLight, outlineVariant)),
                ),
                shape = pillShape,
            )
    } else {
        Modifier.clip(pillShape)
    }

    Row(
        modifier = modifier
            .fillMaxHeight()
            .then(selectedModifiers)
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

/**
 * Physical living-room TV remote layout with skeuomorphic bevels, specular rims,
 * recessed circular D-Pad dish, vertical VOL / MEDIA rockers, and a bottom Keyboard pill.
 */
@Composable
private fun RemoteStage(
    activeProfile: HostProfile,
    hapticsEnabled: Boolean,
    onRequestPower: () -> Unit,
    onOpenKeyboard: () -> Unit,
    onActionDown: (RemoteAction) -> Unit,
    onActionUp: (RemoteAction) -> Unit,
    onTapAction: (RemoteAction) -> Unit,
) {
    val hw = TuTouchTokens.colors
    val isCompactHeight = LocalConfiguration.current.screenHeightDp < COMPACT_SCREEN_HEIGHT_DP
    val topCircleSize = if (isCompactHeight) 48.dp else 54.dp
    val lowerMinHeight = if (isCompactHeight) 174.dp else 212.dp
    val lowerMaxHeight = if (isCompactHeight) 208.dp else 252.dp
    val keyboardPillHeight = if (isCompactHeight) 48.dp else 50.dp
    val homeLabel = if (activeProfile == HostProfile.DESKTOP) "Super" else "Home"
    val sourceLabel = if (activeProfile == HostProfile.DESKTOP) "Switch" else "Source"

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // 1. Top circular utility deck: Power · Source · Home · Menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            RemoteLabeledCircleClickKey(
                label = "Power",
                icon = Icons.Rounded.PowerSettingsNew,
                circleSize = topCircleSize,
                topColor = hw.vermilionTop,
                bottomColor = hw.vermilionBottom,
                rimColor = hw.vermilionRim,
                borderBottomColor = hw.vermilionBottom,
                iconTint = MaterialTheme.colorScheme.onPrimary,
                onClick = onRequestPower,
            )

            RemoteLabeledCircleHoldKey(
                label = sourceLabel,
                icon = Icons.AutoMirrored.Rounded.Input,
                circleSize = topCircleSize,
                hapticsEnabled = hapticsEnabled,
                onDown = { onActionDown(RemoteAction.SOURCE) },
                onUp = { onActionUp(RemoteAction.SOURCE) },
                onTap = { onTapAction(RemoteAction.SOURCE) },
            )

            RemoteLabeledCircleHoldKey(
                label = homeLabel,
                icon = Icons.Rounded.Home,
                circleSize = topCircleSize,
                hapticsEnabled = hapticsEnabled,
                bevelTopColor = hw.sandTop,
                bevelBottomColor = hw.sandBottom,
                pressedTopColor = hw.sandPressedTop,
                pressedBottomColor = hw.sandPressedBottom,
                rimHighlightColor = hw.sandRim,
                iconTint = MaterialTheme.colorScheme.onSecondary,
                pressedIconTint = MaterialTheme.colorScheme.onSecondary,
                onDown = { onActionDown(RemoteAction.HOME) },
                onUp = { onActionUp(RemoteAction.HOME) },
                onTap = { onTapAction(RemoteAction.HOME) },
            )

            RemoteLabeledCircleHoldKey(
                label = "Menu",
                icon = Icons.Rounded.Menu,
                circleSize = topCircleSize,
                hapticsEnabled = hapticsEnabled,
                onDown = { onActionDown(RemoteAction.MENU) },
                onUp = { onActionUp(RemoteAction.MENU) },
                onTap = { onTapAction(RemoteAction.MENU) },
            )
        }

        // 2. Sculpted Circular D-Pad Dish (scales smoothly between compact & tall screens)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.06f)
                .padding(vertical = if (isCompactHeight) 2.dp else 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            SculptedDPadWheel(
                isCompact = isCompactHeight,
                hapticsEnabled = hapticsEnabled,
                onActionDown = onActionDown,
                onActionUp = onActionUp,
                onTapAction = onTapAction,
            )
        }

        // 3. Lower Classic Remote Deck: Vertical VOL Rocker | Mute · Back · Search | Vertical MEDIA Rocker
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.96f)
                .sizeIn(minHeight = lowerMinHeight, maxHeight = lowerMaxHeight)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: Tall vertical VOL + / - pill rocker
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center,
            ) {
                VerticalVolumeRocker(
                    isCompact = isCompactHeight,
                    hapticsEnabled = hapticsEnabled,
                    onActionDown = onActionDown,
                    onActionUp = onActionUp,
                    onTapAction = onTapAction,
                )
            }

            // Center: 3 stacked circular keys (Mute, Back, Search)
            Column(
                modifier = Modifier
                    .weight(1.06f)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                RemoteCenterCompactCircleKey(
                    label = "Mute",
                    icon = Icons.AutoMirrored.Rounded.VolumeOff,
                    isCompact = isCompactHeight,
                    hapticsEnabled = hapticsEnabled,
                    onDown = { onActionDown(RemoteAction.MUTE) },
                    onUp = { onActionUp(RemoteAction.MUTE) },
                    onTap = { onTapAction(RemoteAction.MUTE) },
                )
                RemoteCenterCompactCircleKey(
                    label = "Back",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    isCompact = isCompactHeight,
                    hapticsEnabled = hapticsEnabled,
                    onDown = { onActionDown(RemoteAction.BACK) },
                    onUp = { onActionUp(RemoteAction.BACK) },
                    onTap = { onTapAction(RemoteAction.BACK) },
                )
                RemoteCenterCompactCircleKey(
                    label = "Search",
                    icon = Icons.Rounded.Search,
                    isCompact = isCompactHeight,
                    hapticsEnabled = hapticsEnabled,
                    onDown = { onActionDown(RemoteAction.SEARCH) },
                    onUp = { onActionUp(RemoteAction.SEARCH) },
                    onTap = { onTapAction(RemoteAction.SEARCH) },
                )
            }

            // Right: Tall vertical MEDIA pill rocker (Next / Vermilion Play-Pause / Prev)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center,
            ) {
                VerticalMediaRocker(
                    isCompact = isCompactHeight,
                    hapticsEnabled = hapticsEnabled,
                    onActionDown = onActionDown,
                    onActionUp = onActionUp,
                    onTapAction = onTapAction,
                )
            }
        }

        Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else 8.dp))

        // 4. Prominent bottom Keyboard & Numpad pill (slide-up sheet trigger — NOT a bottom navbar)
        SkeuoActionButton(
            contentDescriptionText = "Open Keyboard and Numpad",
            shape = RoundedCornerShape(999.dp),
            topColor = MaterialTheme.colorScheme.secondaryContainer,
            bottomColor = if (hw.isLight) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                hw.keycapBottom
            },
            rimColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f),
            borderBottomColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
            shadowElevation = 4.dp,
            onClick = onOpenKeyboard,
            modifier = Modifier
                .fillMaxWidth()
                .height(keyboardPillHeight),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = null,
                    modifier = Modifier
                        .size(20.dp)
                        .offset(y = 0.5.dp),
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Keyboard & Numpad",
                    style = MaterialTheme.typography.titleSmall.copy(
                        lineHeight = MaterialTheme.typography.titleSmall.fontSize,
                    ),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun RemoteLabeledCircleClickKey(
    label: String,
    icon: ImageVector,
    circleSize: androidx.compose.ui.unit.Dp,
    topColor: Color,
    bottomColor: Color,
    rimColor: Color,
    borderBottomColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        SkeuoActionButton(
            contentDescriptionText = label,
            shape = CircleShape,
            topColor = topColor,
            bottomColor = bottomColor,
            rimColor = rimColor,
            borderBottomColor = borderBottomColor,
            shadowElevation = 6.dp,
            onClick = onClick,
            modifier = Modifier.size(circleSize),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(23.dp),
                tint = iconTint,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun RemoteLabeledCircleHoldKey(
    label: String,
    icon: ImageVector,
    circleSize: androidx.compose.ui.unit.Dp,
    hapticsEnabled: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
    onTap: () -> Unit,
    bevelTopColor: Color = TuTouchTokens.colors.keycapTop,
    bevelBottomColor: Color = TuTouchTokens.colors.keycapBottom,
    pressedTopColor: Color = TuTouchTokens.colors.keycapPressedTop,
    pressedBottomColor: Color = TuTouchTokens.colors.keycapPressedBottom,
    rimHighlightColor: Color = TuTouchTokens.colors.keycapRimLight,
    iconTint: Color = MaterialTheme.colorScheme.onSurface,
    pressedIconTint: Color = MaterialTheme.colorScheme.primary,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        TactileHoldKey(
            contentDescriptionText = label,
            shape = CircleShape,
            hapticsEnabled = hapticsEnabled,
            repeatable = false,
            useBevel = true,
            bevelTopColor = bevelTopColor,
            bevelBottomColor = bevelBottomColor,
            pressedTopColor = pressedTopColor,
            pressedBottomColor = pressedBottomColor,
            rimHighlightColor = rimHighlightColor,
            shadowElevation = 6.dp,
            onDown = onDown,
            onUp = onUp,
            onTap = onTap,
            modifier = Modifier.size(circleSize),
        ) { pressed ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = if (pressed) pressedIconTint else iconTint,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun RemoteCenterCompactCircleKey(
    label: String,
    icon: ImageVector,
    isCompact: Boolean,
    hapticsEnabled: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
    onTap: () -> Unit,
) {
    val capSize = if (isCompact) 46.dp else 54.dp
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        TactileHoldKey(
            contentDescriptionText = label,
            shape = CircleShape,
            hapticsEnabled = hapticsEnabled,
            repeatable = false,
            useBevel = true,
            shadowElevation = 5.dp,
            minTouchSize = capSize,
            onDown = onDown,
            onUp = onUp,
            onTap = onTap,
            modifier = Modifier.size(capSize),
        ) { pressed ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(if (isCompact) 20.dp else 23.dp),
                tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun SculptedDPadWheel(
    isCompact: Boolean,
    hapticsEnabled: Boolean,
    onActionDown: (RemoteAction) -> Unit,
    onActionUp: (RemoteAction) -> Unit,
    onTapAction: (RemoteAction) -> Unit,
) {
    val hw = TuTouchTokens.colors
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestOnTap by rememberUpdatedState(onTapAction)

    var pressedDirection by remember { mutableStateOf<RemoteAction?>(null) }

    val maxWheelSize = if (isCompact) 200.dp else 242.dp
    val minWheelSize = if (isCompact) 168.dp else 184.dp
    val collarSize = if (isCompact) 76.dp else 88.dp
    val okSize = if (isCompact) 68.dp else 80.dp
    val arrowSize = if (isCompact) 30.dp else 34.dp
    val arrowEdgeInset = if (isCompact) 14.dp else 18.dp

    // Outer recessed circular dish housing the raised sculpted 4-wedge wheel
    SkeuoRecessedContainer(
        shape = CircleShape,
        modifier = Modifier
            .sizeIn(minWidth = minWheelSize, minHeight = minWheelSize, maxWidth = maxWheelSize, maxHeight = maxWheelSize)
            .aspectRatio(1f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isCompact) 6.dp else 7.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    ambientColor = hw.keycapShadow,
                    spotColor = hw.keycapShadow,
                    clip = false,
                )
                .clip(CircleShape)
                .drawWithCache {
                    val wheelBrush = Brush.verticalGradient(
                        colors = listOf(hw.keycapTop, hw.keycapBottom),
                    )
                    val pressedWedgeBrush = Brush.verticalGradient(
                        colors = listOf(hw.keycapPressedTop, hw.keycapPressedBottom),
                    )
                    val pressedAccentWash = primaryColor.copy(alpha = if (hw.isLight) 0.14f else 0.20f)
                    val seamDarkColor = if (hw.isLight) {
                        outlineVariant.copy(alpha = 0.95f)
                    } else {
                        Color(0xFF0A0908)
                    }
                    val seamHighlightColor = if (hw.isLight) {
                        Color.White.copy(alpha = 0.85f)
                    } else {
                        hw.keycapRimLight.copy(alpha = 0.55f)
                    }
                    val darkStrokePx = if (hw.isLight) 1.5.dp.toPx() else 2.2.dp.toPx()
                    val highlightStrokePx = 1.dp.toPx()
                    val highlightShiftPx = 1.1.dp.toPx()

                    onDrawBehind {
                        // 1. Base beveled circular wheel
                        drawCircle(brush = wheelBrush)

                        // 2. Full 90-degree wedge cut press highlight spanning rim-to-collar
                        val activeDir = pressedDirection
                        if (activeDir != null) {
                            val startAngle = when (activeDir) {
                                RemoteAction.DPAD_UP -> -135f
                                RemoteAction.DPAD_RIGHT -> -45f
                                RemoteAction.DPAD_DOWN -> 45f
                                RemoteAction.DPAD_LEFT -> 135f
                                else -> null
                            }
                            if (startAngle != null) {
                                drawArc(
                                    brush = pressedWedgeBrush,
                                    startAngle = startAngle,
                                    sweepAngle = 90f,
                                    useCenter = true,
                                )
                                drawArc(
                                    color = pressedAccentWash,
                                    startAngle = startAngle,
                                    sweepAngle = 90f,
                                    useCenter = true,
                                )
                            }
                        }

                        // 3. Sculpted 2-pass 45-degree molded diagonal grooves (crisp in Dark & Light)
                        drawLine(
                            color = seamDarkColor,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height),
                            strokeWidth = darkStrokePx,
                        )
                        drawLine(
                            color = seamHighlightColor,
                            start = Offset(highlightShiftPx, -highlightShiftPx),
                            end = Offset(size.width + highlightShiftPx, size.height - highlightShiftPx),
                            strokeWidth = highlightStrokePx,
                        )

                        drawLine(
                            color = seamDarkColor,
                            start = Offset(size.width, 0f),
                            end = Offset(0f, size.height),
                            strokeWidth = darkStrokePx,
                        )
                        drawLine(
                            color = seamHighlightColor,
                            start = Offset(size.width + highlightShiftPx, highlightShiftPx),
                            end = Offset(highlightShiftPx, size.height + highlightShiftPx),
                            strokeWidth = highlightStrokePx,
                        )
                    }
                }
                .border(
                    BorderStroke(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(hw.keycapRimLight, outlineVariant),
                        ),
                    ),
                    shape = CircleShape,
                )
                .pointerInput(collarSize) {
                    val innerDeadRadiusPx = (collarSize / 2).toPx()
                    awaitEachGesture {
                        // requireUnconsumed = true ensures taps on the center OK dome never reach the ring
                        val down = awaitFirstDown(requireUnconsumed = true)
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val outerRadiusPx = minOf(cx, cy)
                        val dx = down.position.x - cx
                        val dy = down.position.y - cy
                        val distSq = dx * dx + dy * dy
                        if (distSq <= innerDeadRadiusPx * innerDeadRadiusPx ||
                            distSq > outerRadiusPx * outerRadiusPx
                        ) {
                            return@awaitEachGesture
                        }

                        val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))

                        val direction = when {
                            angleDeg >= -135.0 && angleDeg < -45.0 -> RemoteAction.DPAD_UP
                            angleDeg >= -45.0 && angleDeg < 45.0 -> RemoteAction.DPAD_RIGHT
                            angleDeg >= 45.0 && angleDeg < 135.0 -> RemoteAction.DPAD_DOWN
                            else -> RemoteAction.DPAD_LEFT
                        }

                        down.consume()
                        pressedDirection = direction
                        if (latestHaptics) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }

                        val repeatJob = scope.launch {
                            latestOnTap(direction)
                            delay(DPAD_REPEAT_INITIAL_DELAY_MS)
                            while (true) {
                                latestOnTap(direction)
                                delay(DPAD_REPEAT_INTERVAL_MS)
                            }
                        }

                        try {
                            waitForUpOrCancellation()
                        } finally {
                            repeatJob.cancel()
                            pressedDirection = null
                        }
                    }
                },
        ) {
            // Up indicator + TalkBack accessibility action
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = arrowEdgeInset)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Navigate up"
                        onClick {
                            onTapAction(RemoteAction.DPAD_UP)
                            true
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    modifier = Modifier.size(arrowSize),
                    tint = if (pressedDirection == RemoteAction.DPAD_UP) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }

            // Down indicator + TalkBack accessibility action
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = arrowEdgeInset)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Navigate down"
                        onClick {
                            onTapAction(RemoteAction.DPAD_DOWN)
                            true
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(arrowSize),
                    tint = if (pressedDirection == RemoteAction.DPAD_DOWN) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }

            // Left indicator + TalkBack accessibility action
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = arrowEdgeInset)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Navigate left"
                        onClick {
                            onTapAction(RemoteAction.DPAD_LEFT)
                            true
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = null,
                    modifier = Modifier.size(arrowSize),
                    tint = if (pressedDirection == RemoteAction.DPAD_LEFT) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }

            // Right indicator + TalkBack accessibility action
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = arrowEdgeInset)
                    .semantics {
                        role = Role.Button
                        contentDescription = "Navigate right"
                        onClick {
                            onTapAction(RemoteAction.DPAD_RIGHT)
                            true
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(arrowSize),
                    tint = if (pressedDirection == RemoteAction.DPAD_RIGHT) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }

            // Sculpted Signal Vermilion center OK dome sitting inside a recessed collar
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(collarSize)
                    .clip(CircleShape)
                    .background(hw.recessedWellTop),
                contentAlignment = Alignment.Center,
            ) {
                TactileHoldKey(
                    contentDescriptionText = "Confirm OK",
                    shape = CircleShape,
                    hapticsEnabled = hapticsEnabled,
                    repeatable = false,
                    useBevel = true,
                    bevelTopColor = hw.vermilionTop,
                    bevelBottomColor = hw.vermilionBottom,
                    pressedTopColor = hw.vermilionPressedTop,
                    pressedBottomColor = hw.vermilionPressedBottom,
                    rimHighlightColor = hw.vermilionRim,
                    shadowElevation = 7.dp,
                    onDown = { onActionDown(RemoteAction.OK) },
                    onUp = { onActionUp(RemoteAction.OK) },
                    onTap = { onTapAction(RemoteAction.OK) },
                    modifier = Modifier.size(okSize),
                ) {
                    Text(
                        text = "OK",
                        style = if (isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun VerticalVolumeRocker(
    isCompact: Boolean,
    hapticsEnabled: Boolean,
    onActionDown: (RemoteAction) -> Unit,
    onActionUp: (RemoteAction) -> Unit,
    onTapAction: (RemoteAction) -> Unit,
) {
    val hw = TuTouchTokens.colors
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val pillShape = RoundedCornerShape(999.dp)

    Box(
        modifier = Modifier
            .width(if (isCompact) 68.dp else 74.dp)
            .fillMaxHeight()
            .padding(vertical = 4.dp)
            .shadow(
                elevation = 6.dp,
                shape = pillShape,
                ambientColor = hw.keycapShadow,
                spotColor = hw.keycapShadow,
                clip = false,
            )
            .clip(pillShape)
            .drawWithCache {
                val fill = Brush.verticalGradient(colors = listOf(hw.keycapTop, hw.keycapBottom))
                onDrawBehind { drawRect(brush = fill) }
            }
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(colors = listOf(hw.keycapRimLight, outlineVariant)),
                ),
                shape = pillShape,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            TactileHoldKey(
                contentDescriptionText = "Volume up",
                shape = RoundedCornerShape(topStart = 999.dp, topEnd = 999.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
                containerColor = Color.Transparent,
                pressedColor = hw.keycapPressedTop.copy(alpha = 0.78f),
                border = null,
                hapticsEnabled = hapticsEnabled,
                repeatable = true,
                onDown = { onActionDown(RemoteAction.VOLUME_UP) },
                onUp = { onActionUp(RemoteAction.VOLUME_UP) },
                onTap = { onTapAction(RemoteAction.VOLUME_UP) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { pressed ->
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                    tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }

            Text(
                text = "VOL",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )

            TactileHoldKey(
                contentDescriptionText = "Volume down",
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 999.dp, bottomEnd = 999.dp),
                containerColor = Color.Transparent,
                pressedColor = hw.keycapPressedTop.copy(alpha = 0.78f),
                border = null,
                hapticsEnabled = hapticsEnabled,
                repeatable = true,
                onDown = { onActionDown(RemoteAction.VOLUME_DOWN) },
                onUp = { onActionUp(RemoteAction.VOLUME_DOWN) },
                onTap = { onTapAction(RemoteAction.VOLUME_DOWN) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { pressed ->
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                    tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun VerticalMediaRocker(
    isCompact: Boolean,
    hapticsEnabled: Boolean,
    onActionDown: (RemoteAction) -> Unit,
    onActionUp: (RemoteAction) -> Unit,
    onTapAction: (RemoteAction) -> Unit,
) {
    val hw = TuTouchTokens.colors
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val pillShape = RoundedCornerShape(999.dp)
    val playDomeSize = if (isCompact) 44.dp else 48.dp

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            modifier = Modifier
                .width(if (isCompact) 68.dp else 74.dp)
                .weight(1f)
                .shadow(
                    elevation = 6.dp,
                    shape = pillShape,
                    ambientColor = hw.keycapShadow,
                    spotColor = hw.keycapShadow,
                    clip = false,
                )
                .clip(pillShape)
                .drawWithCache {
                    val fill = Brush.verticalGradient(colors = listOf(hw.keycapTop, hw.keycapBottom))
                    onDrawBehind { drawRect(brush = fill) }
                }
                .border(
                    BorderStroke(
                        width = 1.dp,
                        brush = Brush.verticalGradient(colors = listOf(hw.keycapRimLight, outlineVariant)),
                    ),
                    shape = pillShape,
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                TactileHoldKey(
                    contentDescriptionText = "Next track",
                    shape = RoundedCornerShape(topStart = 999.dp, topEnd = 999.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
                    containerColor = Color.Transparent,
                    pressedColor = hw.keycapPressedTop.copy(alpha = 0.78f),
                    border = null,
                    hapticsEnabled = hapticsEnabled,
                    repeatable = false,
                    minTouchSize = 40.dp,
                    onDown = { onActionDown(RemoteAction.MEDIA_NEXT) },
                    onUp = { onActionUp(RemoteAction.MEDIA_NEXT) },
                    onTap = { onTapAction(RemoteAction.MEDIA_NEXT) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) { pressed ->
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = null,
                        modifier = Modifier.size(21.dp),
                        tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }

                // Raised Signal Vermilion circular Play / Pause button in the center of the rocker
                TactileHoldKey(
                    contentDescriptionText = "Play or pause",
                    shape = CircleShape,
                    hapticsEnabled = hapticsEnabled,
                    repeatable = false,
                    useBevel = true,
                    bevelTopColor = hw.vermilionTop,
                    bevelBottomColor = hw.vermilionBottom,
                    pressedTopColor = hw.vermilionPressedTop,
                    pressedBottomColor = hw.vermilionPressedBottom,
                    rimHighlightColor = hw.vermilionRim,
                    shadowElevation = 5.dp,
                    minTouchSize = playDomeSize,
                    onDown = { onActionDown(RemoteAction.PLAY_PAUSE) },
                    onUp = { onActionUp(RemoteAction.PLAY_PAUSE) },
                    onTap = { onTapAction(RemoteAction.PLAY_PAUSE) },
                    modifier = Modifier.size(playDomeSize),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_widget_play_pause),
                        contentDescription = null,
                        modifier = Modifier.size(if (isCompact) 20.dp else 22.dp),
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }

                TactileHoldKey(
                    contentDescriptionText = "Previous track",
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 999.dp, bottomEnd = 999.dp),
                    containerColor = Color.Transparent,
                    pressedColor = hw.keycapPressedTop.copy(alpha = 0.78f),
                    border = null,
                    hapticsEnabled = hapticsEnabled,
                    repeatable = false,
                    minTouchSize = 40.dp,
                    onDown = { onActionDown(RemoteAction.MEDIA_PREV) },
                    onUp = { onActionUp(RemoteAction.MEDIA_PREV) },
                    onTap = { onTapAction(RemoteAction.MEDIA_PREV) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) { pressed ->
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = null,
                        modifier = Modifier.size(21.dp),
                        tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        Text(
            text = "MEDIA",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                lineHeight = 11.sp,
                letterSpacing = 1.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun SlimNavigationFooter(
    activeProfile: HostProfile,
    hapticsEnabled: Boolean,
    onOpenKeyboard: () -> Unit,
    onActionDown: (RemoteAction) -> Unit,
    onActionUp: (RemoteAction) -> Unit,
    onTapAction: (RemoteAction) -> Unit,
) {
    val hw = TuTouchTokens.colors
    val homeLabel = if (activeProfile == HostProfile.DESKTOP) "Super" else "Home"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TactileHoldKey(
            contentDescriptionText = "Back",
            shape = RoundedCornerShape(999.dp),
            hapticsEnabled = hapticsEnabled,
            repeatable = false,
            useBevel = true,
            shadowElevation = 4.dp,
            onDown = { onActionDown(RemoteAction.BACK) },
            onUp = { onActionUp(RemoteAction.BACK) },
            onTap = { onTapAction(RemoteAction.BACK) },
            modifier = Modifier
                .weight(0.9f)
                .fillMaxHeight(),
        ) { pressed ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                    tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Back",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }

        SkeuoActionButton(
            contentDescriptionText = "Open Keyboard",
            shape = RoundedCornerShape(999.dp),
            topColor = MaterialTheme.colorScheme.secondaryContainer,
            bottomColor = if (hw.isLight) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                hw.keycapBottom
            },
            rimColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f),
            borderBottomColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
            shadowElevation = 4.dp,
            onClick = onOpenKeyboard,
            modifier = Modifier
                .weight(1.25f)
                .fillMaxHeight(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = "Keyboard",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                )
            }
        }

        TactileHoldKey(
            contentDescriptionText = homeLabel,
            shape = RoundedCornerShape(999.dp),
            hapticsEnabled = hapticsEnabled,
            repeatable = false,
            useBevel = true,
            shadowElevation = 4.dp,
            onDown = { onActionDown(RemoteAction.HOME) },
            onUp = { onActionUp(RemoteAction.HOME) },
            onTap = { onTapAction(RemoteAction.HOME) },
            modifier = Modifier
                .weight(0.9f)
                .fillMaxHeight(),
        ) { pressed ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                    tint = if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = homeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PresenterStage(
    activeProfile: HostProfile,
    hasGyroscope: Boolean,
    isAirMouseActive: Boolean,
    hapticsEnabled: Boolean,
    onOpenKeyboard: () -> Unit,
    onActionDown: (RemoteAction) -> Unit,
    onActionUp: (RemoteAction) -> Unit,
    onTapAction: (RemoteAction) -> Unit,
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
            hapticsEnabled = hapticsEnabled,
            repeatable = false,
            useBevel = true,
            shadowElevation = 5.dp,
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
        val hw = TuTouchTokens.colors
        TactileHoldKey(
            contentDescriptionText = "Next slide",
            shape = MaterialTheme.shapes.large,
            hapticsEnabled = hapticsEnabled,
            repeatable = false,
            useBevel = true,
            bevelTopColor = hw.vermilionTop,
            bevelBottomColor = hw.vermilionBottom,
            pressedTopColor = hw.vermilionPressedTop,
            pressedBottomColor = hw.vermilionPressedBottom,
            rimHighlightColor = hw.vermilionRim,
            shadowElevation = 7.dp,
            onDown = { onTapKey(HidConstants.KEY_RIGHT_ARROW, HidConstants.MOD_NONE) },
            onUp = {},
            onTap = { onTapKey(HidConstants.KEY_RIGHT_ARROW, HidConstants.MOD_NONE) },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.32f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Next Slide",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onPrimary,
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
                    shape = RoundedCornerShape(999.dp),
                    hapticsEnabled = hapticsEnabled,
                    highlighted = isAirMouseActive,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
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
                SkeuoRecessedContainer(
                    shape = RoundedCornerShape(999.dp),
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
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Aim Pointer (No Gyro)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            TactileMomentaryKey(
                contentDescriptionText = "Left click",
                shape = RoundedCornerShape(999.dp),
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

        SlimNavigationFooter(
            activeProfile = activeProfile,
            hapticsEnabled = hapticsEnabled,
            onOpenKeyboard = onOpenKeyboard,
            onActionDown = onActionDown,
            onActionUp = onActionUp,
            onTapAction = onTapAction,
        )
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
    SkeuoActionButton(
        contentDescriptionText = label,
        shape = MaterialTheme.shapes.medium,
        onClick = onClick,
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
private fun TrackpadStage(
    activeProfile: HostProfile,
    touchpadSensitivity: Float,
    scrollSensitivity: Float,
    horizontalScrollEnabled: Boolean,
    pointerAcceleration: Boolean,
    isDragLocked: Boolean,
    hasGyroscope: Boolean,
    isAirMouseActive: Boolean,
    hapticsEnabled: Boolean,
    onOpenKeyboard: () -> Unit,
    onActionDown: (RemoteAction) -> Unit,
    onActionUp: (RemoteAction) -> Unit,
    onTapAction: (RemoteAction) -> Unit,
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

    val hw = TuTouchTokens.colors
    val dotColor = hw.trackpadDot
    val touchGlowTint = MaterialTheme.colorScheme.primary
    val borderColor = when {
        isAirMouseActive -> MaterialTheme.colorScheme.primary
        isDragLocked -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val wellShape = MaterialTheme.shapes.large

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Giant full-height recessed skeuomorphic glass trackpad (~70% of controller height)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(wellShape)
                .border(
                    BorderStroke(
                        width = if (isAirMouseActive || isDragLocked) 1.5.dp else 1.dp,
                        brush = if (isAirMouseActive || isDragLocked) {
                            Brush.verticalGradient(colors = listOf(borderColor, borderColor.copy(alpha = 0.7f)))
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(
                                    borderColor,
                                    hw.keycapRimLight.copy(alpha = if (hw.isLight) 0.7f else 0.35f),
                                ),
                            )
                        },
                    ),
                    shape = wellShape,
                ),
        ) {
            // Layer 1 (bottom sibling): Dedicated touch-capture glass + cached micro-dot grid & glow
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val wellBrush = Brush.verticalGradient(
                            colors = listOf(hw.recessedWellTop, hw.recessedWellBottom),
                        )
                        val dotStepPx = 16.dp.toPx()
                        val dotInsetPx = 14.dp.toPx()
                        val dotStrokePx = 1.6.dp.toPx()
                        val maxX = size.width - dotInsetPx
                        val maxY = size.height - dotInsetPx
                        val dotPoints = buildList {
                            var y = dotInsetPx
                            while (y <= maxY) {
                                var x = dotInsetPx
                                while (x <= maxX) {
                                    add(Offset(x, y))
                                    x += dotStepPx
                                }
                                y += dotStepPx
                            }
                        }
                        val glowRadius = 60.dp.toPx()
                        val glowBrush = Brush.radialGradient(
                            colors = listOf(
                                touchGlowTint.copy(alpha = if (hw.isLight) 0.20f else 0.26f),
                                Color.Transparent,
                            ),
                            center = Offset.Zero,
                            radius = glowRadius,
                        )

                        onDrawBehind {
                            drawRect(brush = wellBrush)
                            if (dotPoints.isNotEmpty()) {
                                drawPoints(
                                    points = dotPoints,
                                    pointMode = PointMode.Points,
                                    color = dotColor,
                                    strokeWidth = dotStrokePx,
                                    cap = StrokeCap.Round,
                                )
                            }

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
                            // requireUnconsumed = true guarantees taps on floating overlay chips never leak here
                            val firstDown = awaitFirstDown(requireUnconsumed = true)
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
            )

            // Layer 2 (top sibling): Compact floating Air Mouse & Drag Lock chips inside top edge
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackpadFloatingChip(
                    label = when {
                        !hasGyroscope -> "No Gyro"
                        isAirMouseActive -> "Air Mouse · On"
                        else -> "Air Mouse"
                    },
                    icon = Icons.Rounded.ScreenRotation,
                    active = isAirMouseActive,
                    enabled = hasGyroscope,
                    useSecondaryAccent = false,
                    onClick = onToggleAirMouse,
                )
                TrackpadFloatingChip(
                    label = if (isDragLocked) "Drag Lock · On" else "Drag Lock",
                    icon = if (isDragLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    active = isDragLocked,
                    enabled = true,
                    useSecondaryAccent = true,
                    onClick = onToggleDragLock,
                )
            }

            // Quiet bottom gesture caption inside the glass
            val hintText = when {
                isAirMouseActive -> "Air Mouse live · tilt phone to aim"
                isDragLocked -> "Drag lock active · left click held"
                else -> "2-finger scroll · pinch zoom"
            }
            Text(
                text = hintText,
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    isAirMouseActive -> MaterialTheme.colorScheme.primary
                    isDragLocked -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
                    text = "Left",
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
                    shape = RoundedCornerShape(999.dp),
                    hapticsEnabled = hapticsEnabled,
                    highlighted = isAirMouseActive,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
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
                    shape = RoundedCornerShape(999.dp),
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
                    text = "Right",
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

        SlimNavigationFooter(
            activeProfile = activeProfile,
            hapticsEnabled = hapticsEnabled,
            onOpenKeyboard = onOpenKeyboard,
            onActionDown = onActionDown,
            onActionUp = onActionUp,
            onTapAction = onTapAction,
        )
    }
}

@Composable
private fun TrackpadFloatingChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    enabled: Boolean,
    useSecondaryAccent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hw = TuTouchTokens.colors
    val pillShape = RoundedCornerShape(999.dp)
    val topColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainerLow
        active && useSecondaryAccent -> MaterialTheme.colorScheme.secondaryContainer
        active -> MaterialTheme.colorScheme.primaryContainer
        else -> hw.keycapTop
    }
    val bottomColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainerLow
        active && useSecondaryAccent -> MaterialTheme.colorScheme.secondaryContainer
        active -> MaterialTheme.colorScheme.primaryContainer
        else -> hw.keycapBottom
    }
    val borderColor = when {
        !enabled -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        active && useSecondaryAccent -> MaterialTheme.colorScheme.secondary
        active -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary.copy(alpha = if (useSecondaryAccent) 0.35f else 0.55f)
    }
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        active && useSecondaryAccent -> MaterialTheme.colorScheme.onSecondaryContainer
        active -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = modifier
            .height(40.dp)
            .then(
                if (enabled) {
                    Modifier.shadow(
                        elevation = 4.dp,
                        shape = pillShape,
                        ambientColor = hw.keycapShadow,
                        spotColor = hw.keycapShadow,
                        clip = false,
                    )
                } else {
                    Modifier
                },
            )
            .clip(pillShape)
            .drawWithCache {
                val fill = Brush.verticalGradient(colors = listOf(topColor, bottomColor))
                onDrawBehind { drawRect(brush = fill) }
            }
            .border(BorderStroke(1.dp, borderColor), shape = pillShape)
            .semantics {
                role = Role.Switch
                selected = active
                contentDescription = label
            }
            .then(
                if (enabled) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    // Absorb accidental taps on disabled No-Gyro chip so they never trigger a trackpad click
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false).consume()
                        }
                    }
                },
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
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

private const val COMPACT_SCREEN_HEIGHT_DP = 740
private const val DPAD_REPEAT_INITIAL_DELAY_MS = 360L
private const val DPAD_REPEAT_INTERVAL_MS = 95L
private const val TAP_MAX_DURATION_MS = 280L
private const val POINTER_BASE_GAIN = TrackpadMotionMath.DEFAULT_POINTER_BASE_GAIN
private const val SCROLL_BASE_GAIN = 0.08f
private const val HORIZONTAL_SCROLL_BASE_GAIN = 0.09f
private const val PINCH_ZOOM_GAIN = 0.06f
