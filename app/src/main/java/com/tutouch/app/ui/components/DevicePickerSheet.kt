package com.tutouch.app.ui.components

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tutouch.app.bluetooth.BondedHost
import com.tutouch.app.bluetooth.ConnectionState
import com.tutouch.app.data.SettingsRepository
import com.tutouch.app.data.UserSettings
import com.tutouch.app.hid.HostProfile
import com.tutouch.app.ui.theme.TuTouchTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicePickerSheet(
    bondedHosts: List<BondedHost>,
    connectionState: ConnectionState,
    settings: UserSettings,
    onSelectHost: (BondedHost) -> Unit,
    onDisconnect: () -> Unit,
    onSendPower: () -> Unit,
    onSelectProfile: (String, HostProfile) -> Unit,
    onRenameHost: (String, String?) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val connectedAddress = (connectionState as? ConnectionState.Connected)?.host?.address
    var powerConfirmHost by remember { mutableStateOf<BondedHost?>(null) }
    var renamingHost by remember { mutableStateOf<BondedHost?>(null) }
    var showPairingHelp by remember { mutableStateOf(false) }
    var discoverableStatus by remember { mutableStateOf<String?>(null) }

    val discoverableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode > 0) {
            discoverableStatus =
                "Phone is visible for ${result.resultCode}s — add this phone from your PC or TV Bluetooth settings now, then tap Refresh."
            onRefresh()
        } else {
            discoverableStatus = "Visibility prompt was canceled."
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Paired devices",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Pick a host and tune its key-mapping profile",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { showPairingHelp = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = "Pairing help",
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh paired devices",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (bondedHosts.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = "No paired hosts yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Pair your TV, PC, Mac, or tablet in Android Bluetooth settings first, then return here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                ) {
                    items(
                        items = bondedHosts,
                        key = { it.address },
                        contentType = { "bonded_host" },
                    ) { host ->
                        val isConnected = host.address.equals(connectedAddress, ignoreCase = true)
                        val resolvedProfile = settings.resolveProfile(host)
                        val displayName = settings.resolveDisplayName(host)
                        HostListItem(
                            host = host,
                            displayName = displayName,
                            profile = resolvedProfile,
                            isConnected = isConnected,
                            onConnectClick = {
                                if (isConnected) onDisconnect() else onSelectHost(host)
                            },
                            onRenameClick = { renamingHost = host },
                            onPowerClick = { powerConfirmHost = host },
                            onProfileSelected = { profile ->
                                onSelectProfile(host.address, profile)
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            FilledTonalButton(
                onClick = {
                    val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                        putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, DISCOVERABLE_DURATION_SECONDS)
                    }
                    runCatching {
                        discoverableLauncher.launch(intent)
                    }.onFailure {
                        discoverableStatus = "Unable to request Bluetooth visibility on this device."
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.BluetoothSearching,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Make phone visible for pairing (2 min)")
            }

            discoverableStatus?.let { status ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SettingsBluetooth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Open Android Bluetooth settings")
            }

            Spacer(modifier = Modifier.height(4.dp))

            TextButton(
                onClick = { showPairingHelp = true },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Pairing help (TV & PC)",
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }

    powerConfirmHost?.let { host ->
        AlertDialog(
            onDismissRequest = { powerConfirmHost = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = {
                Text(text = "Send Power / Sleep?")
            },
            text = {
                Text(
                    text = "Send the Bluetooth Power signal to ${settings.resolveDisplayName(host)}? This may turn off or put the device to sleep.",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        powerConfirmHost = null
                        onSendPower()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(text = "Send Power")
                }
            },
            dismissButton = {
                TextButton(onClick = { powerConfirmHost = null }) {
                    Text(text = "Cancel")
                }
            },
        )
    }

    renamingHost?.let { host ->
        val existingNickname = settings.hostNicknames[host.address.uppercase()]
        RenameHostDialog(
            rawHostName = host.name,
            initialNickname = existingNickname ?: host.name,
            hasCustomNickname = !existingNickname.isNullOrBlank(),
            onSave = { updated ->
                val cleaned = updated.trim()
                val nicknameToStore = if (cleaned.isEmpty() || cleaned == host.name) null else cleaned
                onRenameHost(host.address, nicknameToStore)
                renamingHost = null
            },
            onReset = {
                onRenameHost(host.address, null)
                renamingHost = null
            },
            onDismiss = { renamingHost = null },
        )
    }

    if (showPairingHelp) {
        PairingHelpDialog(onDismiss = { showPairingHelp = false })
    }
}

@Composable
private fun PairingHelpDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        icon = {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.BluetoothSearching,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
            )
        },
        title = {
            Text(
                text = "Pairing help",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "First-time tip: Keep TuTouch open and tap \"Make phone visible for pairing (2 min)\" before pairing so your TV or PC detects the Bluetooth HID keyboard & mouse profile immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.secondary,
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                PairingGuideStep(
                    platform = "Samsung Tizen TV",
                    steps = "Settings → General → External Device Manager → Input Device Manager → Bluetooth Device List.",
                )
                PairingGuideStep(
                    platform = "LG webOS TV",
                    steps = "Settings → General → Devices → External Devices → Connect Bluetooth Controller / Keyboard & Mouse.",
                )
                PairingGuideStep(
                    platform = "Android TV / Google TV / Fire TV",
                    steps = "Settings → Remotes & Accessories → Pair accessory.",
                )
                PairingGuideStep(
                    platform = "Windows 10 / 11",
                    steps = "Settings → Bluetooth & devices → Add device → Bluetooth (or More devices and printer settings → Add a device). If previously paired before installing TuTouch, remove the phone on Windows and Forget the PC on Android first.",
                )
                PairingGuideStep(
                    platform = "macOS / Linux",
                    steps = "Open Bluetooth settings → Connect / Pair with this phone, then return to TuTouch and tap Refresh → Connect.",
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Got it")
            }
        },
    )
}

@Composable
private fun PairingGuideStep(
    platform: String,
    steps: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = platform,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = steps,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RenameHostDialog(
    rawHostName: String,
    initialNickname: String,
    hasCustomNickname: Boolean,
    onSave: (String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(rawHostName, initialNickname) { mutableStateOf(initialNickname) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text(
                text = "Rename device",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Set a friendly name shown in TuTouch, notifications, tile, and widgets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = draft,
                    onValueChange = { updated ->
                        if (updated.length <= SettingsRepository.MAX_NICKNAME_LENGTH) {
                            draft = updated
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(text = "Nickname") },
                    placeholder = { Text(text = rawHostName) },
                    supportingText = {
                        Text(
                            text = "Bluetooth name: $rawHostName",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSave(draft) }),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }) {
                Text(text = "Save")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hasCustomNickname) {
                    TextButton(onClick = onReset) {
                        Text(
                            text = "Reset",
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(text = "Cancel")
                }
            }
        },
    )
}

@Composable
private fun HostListItem(
    host: BondedHost,
    displayName: String,
    profile: HostProfile,
    isConnected: Boolean,
    onConnectClick: () -> Unit,
    onRenameClick: () -> Unit,
    onPowerClick: () -> Unit,
    onProfileSelected: (HostProfile) -> Unit,
) {
    val icon = when (profile) {
        HostProfile.SAMSUNG_TIZEN, HostProfile.LG_WEBOS -> Icons.Rounded.Tv
        HostProfile.DESKTOP -> Icons.Rounded.Computer
        HostProfile.UNIVERSAL -> Icons.Rounded.Devices
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onConnectClick),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isConnected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (isConnected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isConnected) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(TuTouchTokens.colors.statusConnected),
                        )
                    }
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = if (displayName != host.name) {
                        "${host.name} · ${host.address}"
                    } else {
                        host.address
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(onClick = onRenameClick) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Rename $displayName",
                    modifier = Modifier.size(19.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (isConnected) {
                IconButton(onClick = onPowerClick) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Send Power or Sleep to $displayName",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
                OutlinedButton(
                    onClick = onConnectClick,
                    modifier = Modifier.height(40.dp),
                ) {
                    Text(text = "Disconnect")
                }
            } else {
                Button(
                    onClick = onConnectClick,
                    modifier = Modifier.height(40.dp),
                ) {
                    Text(text = "Connect")
                }
            }
        }

        // Standard Row for bounded 4-item profile selector (avoids LazyRow virtualization overhead)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HostProfile.entries.forEach { option ->
                val selected = option == profile
                FilterChip(
                    selected = selected,
                    onClick = { onProfileSelected(option) },
                    label = { Text(text = option.shortLabel) },
                    leadingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

private const val DISCOVERABLE_DURATION_SECONDS = 120
