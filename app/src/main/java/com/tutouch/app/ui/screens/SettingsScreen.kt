package com.tutouch.app.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tutouch.app.data.AppThemeMode
import com.tutouch.app.data.UserSettings
import com.tutouch.app.data.VibrationStrength
import com.tutouch.app.hid.HostProfile
import com.tutouch.app.hid.QuickShortcut
import com.tutouch.app.ui.components.SkeuoActionButton
import com.tutouch.app.ui.components.SkeuoRecessedContainer
import com.tutouch.app.ui.feedback.LocalTactileFeedback
import com.tutouch.app.ui.theme.TuTouchTokens
import com.tutouch.app.update.SemVerComparator
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    hasGyroscope: Boolean,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onTouchpadSensitivityChange: (Float) -> Unit,
    onScrollSensitivityChange: (Float) -> Unit,
    onReverseScrollChange: (Boolean) -> Unit,
    onHorizontalScrollChange: (Boolean) -> Unit,
    onPointerAccelerationChange: (Boolean) -> Unit,
    onGyroSensitivityChange: (Float) -> Unit,
    onDefaultProfileChange: (HostProfile) -> Unit,
    onAutoReconnectChange: (Boolean) -> Unit,
    onHardwareVolumeKeysChange: (Boolean) -> Unit,
    onKeepScreenAwakeChange: (Boolean) -> Unit,
    onNotificationMediaControlsChange: (Boolean) -> Unit,
    onShowPresenterModeChange: (Boolean) -> Unit,
    onAutoOpenSoftKeyboardChange: (Boolean) -> Unit,
    onQuickShortcutSlotChange: (Int, QuickShortcut) -> Unit,
    onResetQuickShortcuts: () -> Unit,
    onVibrationStrengthChange: (VibrationStrength) -> Unit,
    onButtonClickSoundChange: (Boolean) -> Unit,
    isCheckingUpdates: Boolean,
    availableUpdateTag: String?,
    updateStatusMessage: String?,
    onAutoCheckUpdatesChange: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val tactile = LocalTactileFeedback.current
    val appVersionName = remember(context) { readAppVersionName(context) }
    var editingShortcutSlot by remember { mutableStateOf<Int?>(null) }

    // Honor native Android Back button and predictive back gesture
    BackHandler(onBack = onBack)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to controller",
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Appearance card — clean 2-way Obsidian Dark / Ceramic White rocker
            SettingsHardwareCard(
                title = "Appearance",
                subtitle = "Switch between Obsidian Dark for dim TV rooms and Ceramic White.",
            ) {
                ThemeModeRocker(
                    selectedMode = settings.themeMode,
                    onSelect = { next ->
                        tactile.trigger()
                        onThemeModeChange(next)
                    },
                )
            }

            // 2. Pointer & motion card
            SettingsHardwareCard(title = "Pointer & motion") {
                SensitivityRow(
                    label = "Touchpad speed",
                    value = settings.touchpadSensitivity,
                    valueRange = 0.5f..4.0f,
                    onValueChange = onTouchpadSensitivityChange,
                )
                CardRowDivider()
                SensitivityRow(
                    label = "Two-finger scroll speed",
                    value = settings.scrollSensitivity,
                    valueRange = 0.5f..3.0f,
                    onValueChange = onScrollSensitivityChange,
                )
                CardRowDivider()
                SensitivityRow(
                    label = "Air Mouse (gyro) speed",
                    subtitle = if (hasGyroscope) {
                        "Physical gyroscope active"
                    } else {
                        "No physical gyroscope on this phone"
                    },
                    value = settings.gyroSensitivity,
                    valueRange = 0.5f..4.0f,
                    enabled = hasGyroscope,
                    onValueChange = onGyroSensitivityChange,
                )
                CardRowDivider()
                ToggleRow(
                    title = "Reverse two-finger scroll",
                    subtitle = "Flip scroll direction to match your TV, Windows, or macOS preference.",
                    checked = settings.reverseScroll,
                    onCheckedChange = onReverseScrollChange,
                )
                CardRowDivider()
                ToggleRow(
                    title = "Horizontal two-finger scroll",
                    subtitle = "Swipe left or right with two fingers to pan wide pages and spreadsheets (Shift + Wheel).",
                    checked = settings.horizontalScroll,
                    onCheckedChange = onHorizontalScrollChange,
                )
                CardRowDivider()
                ToggleRow(
                    title = "Pointer acceleration",
                    subtitle = "Keep small movements steady while boosting fast swipes across wide screens.",
                    checked = settings.pointerAcceleration,
                    onCheckedChange = onPointerAccelerationChange,
                )
            }

            // 3. Default host profile card
            SettingsHardwareCard(
                title = "Default host profile",
                subtitle = "Applied when a paired device has no saved brand override.",
            ) {
                HostProfile.entries.forEachIndexed { index, profile ->
                    if (index > 0) CardRowDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onDefaultProfileChange(profile) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = settings.defaultProfile == profile,
                            onClick = { onDefaultProfileChange(profile) },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = profile.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 4. Behavior card
            SettingsHardwareCard(title = "Behavior") {
                ToggleRow(
                    title = "Auto-reconnect last host",
                    subtitle = "Reconnect automatically when opening TuTouch.",
                    checked = settings.autoReconnect,
                    onCheckedChange = onAutoReconnectChange,
                )
                CardRowDivider()
                ToggleRow(
                    title = "Use phone volume buttons for TV/PC",
                    subtitle = "Adjust connected host volume with the side buttons. Controls phone audio when disconnected.",
                    checked = settings.hardwareVolumeKeys,
                    onCheckedChange = onHardwareVolumeKeysChange,
                )
                CardRowDivider()
                ToggleRow(
                    title = "Keep screen awake while connected",
                    subtitle = "Prevents the screen from dimming or locking during active remote sessions.",
                    checked = settings.keepScreenAwake,
                    onCheckedChange = onKeepScreenAwakeChange,
                )
                CardRowDivider()
                ToggleRow(
                    title = "Notification remote controls",
                    subtitle = "Show Play/Pause and Mute buttons on the active connection notification.",
                    checked = settings.notificationMediaControls,
                    onCheckedChange = onNotificationMediaControlsChange,
                )
                CardRowDivider()
                ToggleRow(
                    title = "Show Presenter mode on all devices",
                    subtitle = "Always show the Slides clicker tab, not just for Desktop hosts.",
                    checked = settings.showPresenterMode,
                    onCheckedChange = onShowPresenterModeChange,
                )
                CardRowDivider()
                ToggleRow(
                    title = "Auto-open phone keyboard",
                    subtitle = "Pop up Android's keyboard automatically when opening Keyboard & Numpad. Keep off for instant sheet opening.",
                    checked = settings.autoOpenSoftKeyboard,
                    onCheckedChange = onAutoOpenSoftKeyboardChange,
                )
                CardRowDivider()
                VibrationStrengthRow(
                    selectedStrength = settings.vibrationStrength,
                    onSelect = { next ->
                        tactile.trigger(strengthOverride = next)
                        onVibrationStrengthChange(next)
                    },
                )
                CardRowDivider()
                ToggleRow(
                    title = "Button click sound",
                    subtitle = "Play a soft click sound when pressing remote keys.",
                    checked = settings.buttonClickSound,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            tactile.playClickSound()
                        }
                        onButtonClickSoundChange(enabled)
                    },
                )
            }

            // 5. Keyboard shortcuts card
            SettingsHardwareCard(
                title = "Keyboard shortcuts",
                subtitle = "Customize the 4 quick shortcut keys in the Keyboard sheet.",
                headerAction = if (settings.quickShortcuts != QuickShortcut.DEFAULT_SLOTS) {
                    {
                        TextButton(onClick = onResetQuickShortcuts) {
                            Text(text = "Reset")
                        }
                    }
                } else {
                    null
                },
            ) {
                settings.quickShortcuts.take(QuickShortcut.SLOT_COUNT).forEachIndexed { index, shortcut ->
                    if (index > 0) CardRowDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clip(MaterialTheme.shapes.small)
                            .clickable { editingShortcutSlot = index }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Slot ${index + 1} · ${shortcut.label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = shortcut.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Change shortcut slot ${index + 1}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 6. Background reliability card
            SettingsHardwareCard(
                title = "Background reliability",
                subtitle = "On HiOS, MIUI/HyperOS, OneUI, ColorOS, or FunTouchOS, set TuTouch battery usage to Unrestricted so Bluetooth HID stays connected when the screen dims.",
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SkeuoActionButton(
                        contentDescriptionText = "Open battery optimization settings",
                        shape = RoundedCornerShape(999.dp),
                        onClick = { openBatteryOptimizationSettings(context) },
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatterySaver,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Battery",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    SkeuoActionButton(
                        contentDescriptionText = "Open Android Bluetooth settings",
                        shape = RoundedCornerShape(999.dp),
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                        },
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bluetooth,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Bluetooth",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // 7. About & Updates card
            SettingsHardwareCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TuTouch",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Native Bluetooth HID remote · Ad-free",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "v$appVersionName",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                CardRowDivider()

                ToggleRow(
                    title = "Auto-check for updates",
                    subtitle = "Check GitHub Releases once a day for newer versions.",
                    checked = settings.autoCheckUpdates,
                    onCheckedChange = onAutoCheckUpdatesChange,
                )

                val hw = TuTouchTokens.colors
                val hasUpdate = !availableUpdateTag.isNullOrBlank()
                SkeuoActionButton(
                    contentDescriptionText = if (hasUpdate) {
                        "View available update"
                    } else {
                        "Check for updates on GitHub"
                    },
                    shape = RoundedCornerShape(999.dp),
                    topColor = if (hasUpdate) hw.vermilionTop else hw.keycapTop,
                    bottomColor = if (hasUpdate) hw.vermilionBottom else hw.keycapBottom,
                    rimColor = if (hasUpdate) hw.vermilionRim else hw.keycapRimLight,
                    borderBottomColor = if (hasUpdate) hw.vermilionBottom else MaterialTheme.colorScheme.outlineVariant,
                    shadowElevation = 3.dp,
                    enabled = !isCheckingUpdates,
                    onClick = onCheckForUpdates,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .height(48.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        if (isCheckingUpdates) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (hasUpdate) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                isCheckingUpdates -> "Checking for updates…"
                                hasUpdate -> "Update available (${SemVerComparator.formatTag(availableUpdateTag!!)})"
                                else -> "Check for updates"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hasUpdate) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }

                if (!updateStatusMessage.isNullOrBlank()) {
                    Text(
                        text = updateStatusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (hasUpdate) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "Open @rylacdang on GitHub",
                            onClick = { openExternalUrl(context, AUTHOR_GITHUB_URL) },
                        )
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = "Built by",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "@rylacdang",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }

    editingShortcutSlot?.let { slotIndex ->
        val currentSelection = settings.quickShortcuts.getOrNull(slotIndex)
            ?: QuickShortcut.DEFAULT_SLOTS[slotIndex]
        AlertDialog(
            onDismissRequest = { editingShortcutSlot = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = {
                Text(text = "Choose shortcut · Slot ${slotIndex + 1}")
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    QuickShortcut.entries.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onQuickShortcutSlotChange(slotIndex, option)
                                    editingShortcutSlot = null
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = option == currentSelection,
                                onClick = {
                                    onQuickShortcutSlotChange(slotIndex, option)
                                    editingShortcutSlot = null
                                },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingShortcutSlot = null }) {
                    Text(text = "Close")
                }
            },
        )
    }
}

@Composable
private fun SettingsHardwareCard(
    title: String? = null,
    subtitle: String? = null,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val hw = TuTouchTokens.colors
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val cardShape = RoundedCornerShape(18.dp)
    val topColor = if (hw.isLight) hw.keycapTop else MaterialTheme.colorScheme.surfaceContainer
    val bottomColor = if (hw.isLight) hw.keycapBottom else MaterialTheme.colorScheme.surfaceContainerLow

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (hw.isLight) 4.dp else 3.dp,
                shape = cardShape,
                ambientColor = hw.keycapShadow,
                spotColor = hw.keycapShadow,
                clip = false,
            )
            .clip(cardShape)
            .drawWithCache {
                val fill = Brush.verticalGradient(colors = listOf(topColor, bottomColor))
                onDrawBehind { drawRect(brush = fill) }
            }
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            hw.keycapRimLight.copy(alpha = if (hw.isLight) 0.9f else 0.55f),
                            outlineVariant,
                        ),
                    ),
                ),
                shape = cardShape,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        if (title != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                headerAction?.invoke()
            }
        }

        content()
    }
}

@Composable
private fun ThemeModeRocker(
    selectedMode: AppThemeMode,
    onSelect: (AppThemeMode) -> Unit,
) {
    SkeuoRecessedContainer(
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ThemeOptionSegment(
                mode = AppThemeMode.DARK,
                icon = Icons.Rounded.DarkMode,
                isSelected = selectedMode == AppThemeMode.DARK,
                onClick = { onSelect(AppThemeMode.DARK) },
                modifier = Modifier.weight(1f),
            )
            ThemeOptionSegment(
                mode = AppThemeMode.LIGHT,
                icon = Icons.Rounded.LightMode,
                isSelected = selectedMode == AppThemeMode.LIGHT,
                onClick = { onSelect(AppThemeMode.LIGHT) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ThemeOptionSegment(
    mode: AppThemeMode,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hw = TuTouchTokens.colors
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant
    val pillShape = RoundedCornerShape(999.dp)
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val activeModifier = if (isSelected) {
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
            .then(activeModifier)
            .semantics {
                role = Role.Tab
                selected = isSelected
                contentDescription = "${mode.label} theme"
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = if (isSelected) MaterialTheme.colorScheme.primary else contentColor,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = mode.label,
            style = MaterialTheme.typography.titleSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun VibrationStrengthRow(
    selectedStrength: VibrationStrength,
    onSelect: (VibrationStrength) -> Unit,
) {
    val hw = TuTouchTokens.colors
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Button vibration",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Vibrate the phone when pressing buttons. Tap a level to test.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SkeuoRecessedContainer(
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                VibrationStrength.entries.forEach { option ->
                    val isSelected = selectedStrength == option
                    val pillShape = RoundedCornerShape(999.dp)
                    val activeModifier = if (isSelected) {
                        Modifier
                            .shadow(
                                elevation = 2.dp,
                                shape = pillShape,
                                ambientColor = hw.keycapShadow,
                                spotColor = hw.keycapShadow,
                                clip = false,
                            )
                            .clip(pillShape)
                            .drawWithCache {
                                val fill = Brush.verticalGradient(
                                    colors = listOf(hw.keycapTop, hw.keycapBottom),
                                )
                                onDrawBehind { drawRect(brush = fill) }
                            }
                            .border(
                                BorderStroke(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(hw.keycapRimLight, outlineVariant),
                                    ),
                                ),
                                shape = pillShape,
                            )
                    } else {
                        Modifier.clip(pillShape)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(activeModifier)
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                                contentDescription = "Button vibration ${option.label}"
                            }
                            .clickable { onSelect(option) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) {
                                if (option == VibrationStrength.OFF) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardRowDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
    )
}

@Composable
private fun SensitivityRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = String.format(Locale.US, "%.1f×", value),
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

private const val AUTHOR_GITHUB_URL = "https://github.com/rylacdang"

private fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(intent)
    }
}

private fun readAppVersionName(context: Context): String = runCatching {
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.PackageInfoFlags.of(0),
        )
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0)
    }
    info.versionName?.takeIf { it.isNotBlank() } ?: "2.1.0"
}.getOrDefault("2.1.0")

private fun openBatteryOptimizationSettings(context: Context) {
    val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(batteryIntent)
    }.onFailure {
        val fallback = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(fallback)
    }
}
