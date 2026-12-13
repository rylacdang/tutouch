package com.tutouch.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tutouch.app.bluetooth.ConnectionState
import com.tutouch.app.ui.RemoteViewModel
import com.tutouch.app.ui.components.ConnectionBanner
import com.tutouch.app.ui.components.DevicePickerSheet
import com.tutouch.app.ui.components.PermissionGate
import com.tutouch.app.ui.screens.KeyboardScreen
import com.tutouch.app.ui.screens.RemoteScreen
import com.tutouch.app.ui.screens.SettingsScreen
import com.tutouch.app.ui.screens.TouchpadScreen
import com.tutouch.app.ui.theme.TuTouchTheme

private enum class TuTouchTab(
    val label: String,
    val icon: ImageVector,
) {
    REMOTE("Remote", Icons.Rounded.SettingsRemote),
    TOUCHPAD("Touchpad", Icons.Rounded.TouchApp),
    KEYBOARD("Keyboard", Icons.Rounded.Keyboard),
    SETTINGS("Settings", Icons.Rounded.Settings),
}

class MainActivity : ComponentActivity() {
    private val viewModel: RemoteViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            TuTouchTheme {
                TuTouchAppShell(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun TuTouchAppShell(
    viewModel: RemoteViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var selectedTab by rememberSaveable { mutableStateOf(TuTouchTab.REMOTE) }

    val unsupportedMessage = (uiState.connectionState as? ConnectionState.Unsupported)?.reason

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshBondedHosts()
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.releaseAllInputs()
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
            onReady = { viewModel.startAndBindService() },
        ) {
            LaunchedEffect(Unit) {
                viewModel.startAndBindService()
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Column(modifier = Modifier.statusBarsPadding()) {
                        ConnectionBanner(
                            connectionState = uiState.connectionState,
                            activeProfile = uiState.activeProfile,
                            lastHostName = uiState.settings.lastHostName,
                            onOpenDevicePicker = viewModel::openDevicePicker,
                            onReconnect = viewModel::reconnectLastHost,
                            onDisconnect = viewModel::disconnect,
                        )
                    }
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 0.dp,
                    ) {
                        TuTouchTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (selectedTab != tab) {
                                        viewModel.releaseAllInputs()
                                        selectedTab = tab
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(text = tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    when (selectedTab) {
                        TuTouchTab.REMOTE -> RemoteScreen(
                            activeProfile = uiState.activeProfile,
                            hapticsEnabled = uiState.settings.hapticFeedback,
                            onActionDown = viewModel::sendRemoteActionDown,
                            onActionUp = viewModel::sendRemoteActionUp,
                            onTapAction = viewModel::tapRemoteAction,
                        )
                        TuTouchTab.TOUCHPAD -> TouchpadScreen(
                            touchpadSensitivity = uiState.settings.touchpadSensitivity,
                            scrollSensitivity = uiState.settings.scrollSensitivity,
                            isDragLocked = uiState.isDragLocked,
                            hasGyroscope = uiState.hasGyroscope,
                            isAirMouseActive = uiState.isAirMouseActive,
                            hapticsEnabled = uiState.settings.hapticFeedback,
                            onMouseMove = viewModel::sendMouseMove,
                            onMouseScroll = viewModel::sendMouseScroll,
                            onMouseClick = viewModel::clickMouseButton,
                            onMouseButtonChange = viewModel::setMouseButtonPressed,
                            onToggleDragLock = viewModel::toggleDragLock,
                            onSetAirMouseActive = viewModel::setAirMouseActive,
                            onToggleAirMouse = viewModel::toggleAirMouse,
                        )
                        TuTouchTab.KEYBOARD -> KeyboardScreen(
                            hapticsEnabled = uiState.settings.hapticFeedback,
                            onTapKey = viewModel::tapKeyCode,
                            onSendTextBatch = viewModel::sendTextBatch,
                        )
                        TuTouchTab.SETTINGS -> SettingsScreen(
                            settings = uiState.settings,
                            hasGyroscope = uiState.hasGyroscope,
                            onTouchpadSensitivityChange = viewModel::setTouchpadSensitivity,
                            onScrollSensitivityChange = viewModel::setScrollSensitivity,
                            onGyroSensitivityChange = viewModel::setGyroSensitivity,
                            onDefaultProfileChange = viewModel::setDefaultProfile,
                            onAutoReconnectChange = viewModel::setAutoReconnect,
                            onHapticFeedbackChange = viewModel::setHapticFeedback,
                        )
                    }
                }
            }

            if (uiState.isDevicePickerOpen) {
                DevicePickerSheet(
                    bondedHosts = uiState.bondedHosts,
                    connectionState = uiState.connectionState,
                    settings = uiState.settings,
                    onSelectHost = viewModel::connectToHost,
                    onDisconnect = viewModel::disconnect,
                    onSelectProfile = viewModel::setProfileForHost,
                    onRefresh = viewModel::refreshBondedHosts,
                    onDismiss = viewModel::closeDevicePicker,
                )
            }
        }
    }
}
