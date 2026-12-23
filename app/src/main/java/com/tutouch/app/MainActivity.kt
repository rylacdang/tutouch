package com.tutouch.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tutouch.app.bluetooth.ConnectionState
import com.tutouch.app.data.AppThemeMode
import com.tutouch.app.hid.RemoteAction
import com.tutouch.app.ui.RemoteUiState
import com.tutouch.app.ui.RemoteViewModel
import com.tutouch.app.ui.components.ConnectionBanner
import com.tutouch.app.ui.components.DevicePickerSheet
import com.tutouch.app.ui.components.KeyboardSheet
import com.tutouch.app.ui.components.PermissionGate
import com.tutouch.app.ui.components.UpdateAvailableDialog
import com.tutouch.app.ui.feedback.ProvideTactileFeedback
import com.tutouch.app.ui.screens.ControllerScreen
import com.tutouch.app.ui.screens.SettingsScreen
import com.tutouch.app.ui.theme.TuTouchTheme

class MainActivity : ComponentActivity() {
    private val viewModel: RemoteViewModel by viewModels()
    private var lastHardwareVolumeEventMs: Long = 0L
    private var consumedHardwareVolumeKeyCode: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applySystemBarTheme(isLight = false)
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val themeMode = uiState.settings.themeMode
            val isLight = themeMode == AppThemeMode.LIGHT
            val lastAppliedLight = remember { mutableStateOf<Boolean?>(null) }

            SideEffect {
                if (lastAppliedLight.value != isLight) {
                    lastAppliedLight.value = isLight
                    applySystemBarTheme(isLight)
                }
            }

            TuTouchTheme(themeMode = themeMode) {
                ProvideTactileFeedback(
                    strength = uiState.settings.vibrationStrength,
                    clickSoundEnabled = uiState.settings.buttonClickSound,
                ) {
                    TuTouchAppShell(
                        uiState = uiState,
                        viewModel = viewModel,
                        onKeepScreenAwakeChange = ::setKeepScreenAwake,
                    )
                }
            }
        }
    }

    private fun applySystemBarTheme(isLight: Boolean) {
        if (isLight) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(
                    AndroidColor.TRANSPARENT,
                    AndroidColor.TRANSPARENT,
                ),
                navigationBarStyle = SystemBarStyle.light(
                    AndroidColor.TRANSPARENT,
                    AndroidColor.TRANSPARENT,
                ),
            )
        } else {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            )
        }
    }

    override fun onResume() {
        super.onResume()
        val state = viewModel.uiState.value
        setKeepScreenAwake(state.isConnected && state.settings.keepScreenAwake)
    }

    override fun onPause() {
        consumedHardwareVolumeKeyCode = null
        setKeepScreenAwake(false)
        super.onPause()
    }

    private fun setKeepScreenAwake(enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val volumeAction = volumeActionForKeyCode(keyCode)
        if (volumeAction != null) {
            val state = viewModel.uiState.value
            if (state.isConnected && state.settings.hardwareVolumeKeys) {
                consumedHardwareVolumeKeyCode = keyCode
                val now = event?.eventTime ?: SystemClock.uptimeMillis()
                val repeatCount = event?.repeatCount ?: 0
                if (repeatCount == 0 ||
                    now - lastHardwareVolumeEventMs >= HARDWARE_VOLUME_REPEAT_INTERVAL_MS
                ) {
                    lastHardwareVolumeEventMs = now
                    viewModel.tapRemoteAction(volumeAction)
                }
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (volumeActionForKeyCode(keyCode) != null && consumedHardwareVolumeKeyCode == keyCode) {
            consumedHardwareVolumeKeyCode = null
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun volumeActionForKeyCode(keyCode: Int): RemoteAction? = when (keyCode) {
        KeyEvent.KEYCODE_VOLUME_UP -> RemoteAction.VOLUME_UP
        KeyEvent.KEYCODE_VOLUME_DOWN -> RemoteAction.VOLUME_DOWN
        else -> null
    }

    companion object {
        private const val HARDWARE_VOLUME_REPEAT_INTERVAL_MS = 95L
    }
}

@Composable
private fun TuTouchAppShell(
    uiState: RemoteUiState,
    viewModel: RemoteViewModel,
    onKeepScreenAwakeChange: (Boolean) -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current

    var isKeyboardOpen by rememberSaveable { mutableStateOf(false) }
    var isSettingsOpen by rememberSaveable { mutableStateOf(false) }

    val unsupportedMessage = (uiState.connectionState as? ConnectionState.Unsupported)?.reason
    val keepScreenAwakeActive = uiState.isConnected && uiState.settings.keepScreenAwake

    DisposableEffect(keepScreenAwakeActive) {
        onKeepScreenAwakeChange(keepScreenAwakeActive)
        onDispose {
            onKeepScreenAwakeChange(false)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.maybeCheckForUpdatesOnLaunch()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.refreshBondedHosts()
                Lifecycle.Event.ON_PAUSE -> viewModel.releaseAllInputs()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        PermissionGate(
            hidUnsupportedMessage = unsupportedMessage,
            onRetryHid = viewModel::retryHidRegistration,
            onReady = viewModel::startAndBindService,
        ) {
            DisposableEffect(lifecycleOwner, viewModel) {
                viewModel.startAndBindService()
                onDispose {
                    viewModel.releaseAllInputs()
                }
            }

            AnimatedContent(
                targetState = isSettingsOpen,
                transitionSpec = {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                },
                label = "SettingsTransition",
            ) { showingSettings ->
                if (showingSettings) {
                    SettingsScreen(
                        settings = uiState.settings,
                        hasGyroscope = uiState.hasGyroscope,
                        onThemeModeChange = viewModel::setThemeMode,
                        onTouchpadSensitivityChange = viewModel::setTouchpadSensitivity,
                        onScrollSensitivityChange = viewModel::setScrollSensitivity,
                        onReverseScrollChange = viewModel::setReverseScroll,
                        onHorizontalScrollChange = viewModel::setHorizontalScroll,
                        onPointerAccelerationChange = viewModel::setPointerAcceleration,
                        onGyroSensitivityChange = viewModel::setGyroSensitivity,
                        onDefaultProfileChange = viewModel::setDefaultProfile,
                        onAutoReconnectChange = viewModel::setAutoReconnect,
                        onHardwareVolumeKeysChange = viewModel::setHardwareVolumeKeys,
                        onKeepScreenAwakeChange = viewModel::setKeepScreenAwake,
                        onNotificationMediaControlsChange = viewModel::setNotificationMediaControls,
                        onShowPresenterModeChange = viewModel::setShowPresenterMode,
                        onAutoOpenSoftKeyboardChange = viewModel::setAutoOpenSoftKeyboard,
                        onQuickShortcutSlotChange = viewModel::setQuickShortcutSlot,
                        onResetQuickShortcuts = viewModel::resetQuickShortcuts,
                        onVibrationStrengthChange = viewModel::setVibrationStrength,
                        onButtonClickSoundChange = viewModel::setButtonClickSound,
                        isCheckingUpdates = uiState.isCheckingUpdates,
                        availableUpdateTag = uiState.availableUpdate?.tagName,
                        updateStatusMessage = uiState.updateStatusMessage,
                        onAutoCheckUpdatesChange = viewModel::setAutoCheckUpdates,
                        onCheckForUpdates = {
                            if (uiState.availableUpdate != null) {
                                viewModel.openAvailableUpdateDialog()
                            } else {
                                viewModel.checkForUpdatesManually()
                            }
                        },
                        onBack = { isSettingsOpen = false },
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    ) {
                        val activeHostName = uiState.activeHost?.let {
                            uiState.settings.resolveDisplayName(it)
                        }
                        ConnectionBanner(
                            connectionState = uiState.connectionState,
                            activeProfile = uiState.activeProfile,
                            activeHostDisplayName = activeHostName,
                            lastHostName = uiState.settings.resolveLastHostDisplayName(),
                            onOpenDevicePicker = viewModel::openDevicePicker,
                            onReconnect = viewModel::reconnectLastHost,
                            onDisconnect = viewModel::disconnect,
                            onOpenSettings = {
                                viewModel.releaseAllInputs()
                                isSettingsOpen = true
                            },
                        )

                        val connectedHost = (uiState.connectionState as? ConnectionState.Connected)?.host
                        ControllerScreen(
                            mode = uiState.controllerMode,
                            activeProfile = uiState.activeProfile,
                            isConnected = uiState.isConnected,
                            connectedHostName = connectedHost?.let {
                                uiState.settings.resolveDisplayName(it)
                            },
                            showPresenterMode = uiState.settings.showPresenterMode,
                            touchpadSensitivity = uiState.settings.touchpadSensitivity,
                            scrollSensitivity = uiState.settings.scrollSensitivity,
                            horizontalScrollEnabled = uiState.settings.horizontalScroll,
                            pointerAcceleration = uiState.settings.pointerAcceleration,
                            isDragLocked = uiState.isDragLocked,
                            hasGyroscope = uiState.hasGyroscope,
                            isAirMouseActive = uiState.isAirMouseActive,
                            onModeChange = viewModel::selectControllerMode,
                            onOpenKeyboard = {
                                viewModel.releaseAllInputs()
                                isKeyboardOpen = true
                            },
                            onTriggerHostPower = { viewModel.tapRemoteAction(RemoteAction.POWER) },
                            onActionDown = viewModel::sendRemoteActionDown,
                            onActionUp = viewModel::sendRemoteActionUp,
                            onTapAction = viewModel::tapRemoteAction,
                            onTapKey = viewModel::tapKeyCode,
                            onMouseMove = viewModel::sendMouseMove,
                            onMouseScroll = viewModel::sendMouseScroll,
                            onMouseHorizontalScroll = viewModel::sendMouseHorizontalScroll,
                            onPinchZoom = viewModel::sendPinchZoom,
                            onEndModifiedScroll = viewModel::endModifiedScrollGesture,
                            onMouseClick = viewModel::clickMouseButton,
                            onMouseButtonChange = viewModel::setMouseButtonPressed,
                            onToggleDragLock = viewModel::toggleDragLock,
                            onSetAirMouseActive = viewModel::setAirMouseActive,
                            onToggleAirMouse = viewModel::toggleAirMouse,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (isKeyboardOpen) {
                KeyboardSheet(
                    initialMode = uiState.settings.lastKeyboardMode,
                    autoOpenSoftKeyboard = uiState.settings.autoOpenSoftKeyboard,
                    quickShortcuts = uiState.settings.quickShortcuts,
                    onModeChanged = viewModel::setLastKeyboardMode,
                    onTapKey = viewModel::tapKeyCode,
                    onTapRemoteAction = viewModel::tapRemoteAction,
                    onSendTextBatch = viewModel::sendTextBatch,
                    onDismiss = { isKeyboardOpen = false },
                )
            }

            if (uiState.isDevicePickerOpen) {
                DevicePickerSheet(
                    bondedHosts = uiState.bondedHosts,
                    connectionState = uiState.connectionState,
                    settings = uiState.settings,
                    onSelectHost = viewModel::connectToHost,
                    onDisconnect = viewModel::disconnect,
                    onSendPower = { viewModel.tapRemoteAction(RemoteAction.POWER) },
                    onSelectProfile = viewModel::setProfileForHost,
                    onRenameHost = viewModel::setNicknameForHost,
                    onRefresh = viewModel::refreshBondedHosts,
                    onDismiss = viewModel::closeDevicePicker,
                )
            }

            val availableUpdate = uiState.availableUpdate
            if (uiState.showUpdateDialog && availableUpdate != null) {
                UpdateAvailableDialog(
                    currentVersion = uiState.installedVersionName,
                    release = availableUpdate,
                    downloadState = uiState.updateDownloadState,
                    onStartDownload = viewModel::startApkDownload,
                    onCancelDownload = viewModel::cancelApkDownload,
                    onLater = viewModel::dismissUpdateDialog,
                    onSkipVersion = viewModel::skipAvailableUpdate,
                )
            }
        }
    }
}
