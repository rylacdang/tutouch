package com.tutouch.app.ui.components

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

object BluetoothPermissions {
    fun requiredRuntimePermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE,
            )
        } else {
            emptyArray()
        }

    fun allRequestedPermissions(): Array<String> = buildList {
        addAll(requiredRuntimePermissions())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    fun hasRequiredBluetoothPermissions(context: Context): Boolean =
        requiredRuntimePermissions().all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
}

@Composable
fun PermissionGate(
    hidUnsupportedMessage: String? = null,
    onRetryHid: (() -> Unit)? = null,
    onReady: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val bluetoothAdapter = remember(context) {
        context.getSystemService(BluetoothManager::class.java)?.adapter
    }

    var hasPermissions by remember {
        mutableStateOf(BluetoothPermissions.hasRequiredBluetoothPermissions(context))
    }
    var isBluetoothEnabled by remember {
        mutableStateOf(bluetoothAdapter?.isEnabled == true)
    }
    var hasRequestedOnce by remember { mutableStateOf(false) }

    val refreshState = remember(context, bluetoothAdapter) {
        {
            hasPermissions = BluetoothPermissions.hasRequiredBluetoothPermissions(context)
            isBluetoothEnabled = bluetoothAdapter?.isEnabled == true
            if (hasPermissions && isBluetoothEnabled && hidUnsupportedMessage == null) {
                onReady()
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        hasRequestedOnce = true
        refreshState()
    }

    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        refreshState()
    }

    DisposableEffect(lifecycleOwner, refreshState) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    when {
        bluetoothAdapter == null -> {
            GateDiagnosticScreen(
                icon = Icons.Rounded.BluetoothDisabled,
                title = "Bluetooth Hardware Unavailable",
                message = "TuTouch requires a device with Bluetooth hardware to act as a wireless mouse, keyboard, and remote.",
                primaryLabel = null,
                onPrimaryClick = null,
                secondaryLabel = null,
                onSecondaryClick = null,
            )
        }

        !hasPermissions -> {
            GateDiagnosticScreen(
                icon = Icons.Rounded.Bluetooth,
                title = "Bluetooth Access Needed",
                message = "TuTouch uses Android's native Bluetooth HID profile so your TV or PC recognizes your phone as a standard wireless remote, mouse, and keyboard—no companion app required.",
                primaryLabel = "Grant Permissions",
                onPrimaryClick = {
                    permissionLauncher.launch(BluetoothPermissions.allRequestedPermissions())
                },
                secondaryLabel = if (hasRequestedOnce) "Open App Settings" else null,
                onSecondaryClick = {
                    openAppSettings(context)
                },
            )
        }

        !isBluetoothEnabled -> {
            GateDiagnosticScreen(
                icon = Icons.Rounded.BluetoothDisabled,
                title = "Bluetooth Is Off",
                message = "Turn on Bluetooth to connect to your paired Smart TV, PC, Mac, or tablet.",
                primaryLabel = "Enable Bluetooth",
                onPrimaryClick = {
                    val intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                    runCatching { enableBluetoothLauncher.launch(intent) }
                        .onFailure {
                            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                        }
                },
                secondaryLabel = "Bluetooth Settings",
                onSecondaryClick = {
                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                },
            )
        }

        hidUnsupportedMessage != null -> {
            GateDiagnosticScreen(
                icon = Icons.Rounded.WarningAmber,
                title = "Bluetooth HID Unavailable",
                message = hidUnsupportedMessage,
                primaryLabel = if (onRetryHid != null) "Retry Registration" else "Open Bluetooth Settings",
                onPrimaryClick = onRetryHid ?: {
                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                },
                secondaryLabel = if (onRetryHid != null) "Open Bluetooth Settings" else null,
                onSecondaryClick = if (onRetryHid != null) {
                    { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                } else {
                    null
                },
            )
        }

        else -> {
            content()
        }
    }
}

@Composable
private fun GateDiagnosticScreen(
    icon: ImageVector,
    title: String,
    message: String,
    primaryLabel: String?,
    onPrimaryClick: (() -> Unit)?,
    secondaryLabel: String?,
    onSecondaryClick: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (primaryLabel != null && onPrimaryClick != null) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = onPrimaryClick,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = primaryLabel)
                    }
                }
                if (secondaryLabel != null && onSecondaryClick != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onSecondaryClick,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = secondaryLabel)
                    }
                }
            }
        }
    }
}

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}
