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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tutouch.app.ui.theme.TuTouchTokens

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
    val latestOnReady by rememberUpdatedState(onReady)
    val latestUnsupported by rememberUpdatedState(hidUnsupportedMessage)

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
            if (hasPermissions && isBluetoothEnabled && latestUnsupported == null) {
                latestOnReady()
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
                title = "Bluetooth hardware unavailable",
                message = "TuTouch requires Bluetooth hardware to act as a wireless mouse, keyboard, and TV remote.",
                primaryLabel = null,
                onPrimaryClick = null,
                secondaryLabel = null,
                onSecondaryClick = null,
            )
        }

        !hasPermissions -> {
            GateDiagnosticScreen(
                icon = Icons.Rounded.Bluetooth,
                title = "Allow Bluetooth access",
                message = "TuTouch registers your phone as a standard Bluetooth remote, trackpad, and keyboard—no companion TV app required.",
                primaryLabel = "Grant permissions",
                onPrimaryClick = {
                    permissionLauncher.launch(BluetoothPermissions.allRequestedPermissions())
                },
                secondaryLabel = if (hasRequestedOnce) "Open app settings" else null,
                onSecondaryClick = {
                    openAppSettings(context)
                },
            )
        }

        !isBluetoothEnabled -> {
            GateDiagnosticScreen(
                icon = Icons.Rounded.BluetoothDisabled,
                title = "Bluetooth is off",
                message = "Turn on Bluetooth to connect to your paired Smart TV, PC, Mac, or tablet.",
                primaryLabel = "Turn on Bluetooth",
                onPrimaryClick = {
                    val intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                    runCatching { enableBluetoothLauncher.launch(intent) }
                        .onFailure {
                            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                        }
                },
                secondaryLabel = "Bluetooth settings",
                onSecondaryClick = {
                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                },
            )
        }

        hidUnsupportedMessage != null -> {
            GateDiagnosticScreen(
                icon = Icons.Rounded.WarningAmber,
                title = "Bluetooth HID unavailable",
                message = hidUnsupportedMessage,
                primaryLabel = if (onRetryHid != null) "Retry registration" else "Open Bluetooth settings",
                onPrimaryClick = onRetryHid ?: {
                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                },
                secondaryLabel = if (onRetryHid != null) "Open Bluetooth settings" else null,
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
    val hw = TuTouchTokens.colors
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    ambientColor = hw.keycapShadow,
                    spotColor = hw.keycapShadow,
                    clip = false,
                )
                .clip(CircleShape)
                .drawWithCache {
                    val fill = Brush.verticalGradient(colors = listOf(hw.keycapTop, hw.keycapBottom))
                    onDrawBehind { drawRect(brush = fill) }
                }
                .border(
                    BorderStroke(
                        width = 1.dp,
                        brush = Brush.verticalGradient(colors = listOf(hw.keycapRimLight, outlineVariant)),
                    ),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        if (primaryLabel != null && onPrimaryClick != null) {
            Spacer(modifier = Modifier.height(28.dp))
            SkeuoActionButton(
                contentDescriptionText = primaryLabel,
                shape = RoundedCornerShape(999.dp),
                topColor = hw.vermilionTop,
                bottomColor = hw.vermilionBottom,
                rimColor = hw.vermilionRim,
                borderBottomColor = hw.vermilionBottom,
                shadowElevation = 6.dp,
                onClick = onPrimaryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }

        if (secondaryLabel != null && onSecondaryClick != null) {
            Spacer(modifier = Modifier.height(10.dp))
            SkeuoActionButton(
                contentDescriptionText = secondaryLabel,
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 3.dp,
                onClick = onSecondaryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(
                    text = secondaryLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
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
