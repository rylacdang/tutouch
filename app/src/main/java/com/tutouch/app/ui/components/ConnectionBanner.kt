package com.tutouch.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tutouch.app.bluetooth.ConnectionState
import com.tutouch.app.hid.HostProfile
import com.tutouch.app.ui.theme.TuTouchTokens

@Composable
fun ConnectionBanner(
    connectionState: ConnectionState,
    activeProfile: HostProfile,
    lastHostName: String?,
    onOpenDevicePicker: () -> Unit,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hwColors = TuTouchTokens.colors
    val ledColor = when (connectionState) {
        is ConnectionState.Connected -> hwColors.statusConnected
        is ConnectionState.Connecting, ConnectionState.Initializing -> hwColors.statusConnecting
        is ConnectionState.Error, is ConnectionState.Unsupported -> MaterialTheme.colorScheme.error
        ConnectionState.Disconnected -> hwColors.statusDisconnected
    }

    val hostTitle = when (connectionState) {
        is ConnectionState.Connected -> connectionState.host.name
        is ConnectionState.Connecting -> connectionState.host.name
        ConnectionState.Initializing -> "Starting HID"
        is ConnectionState.Error -> "Connection failed"
        is ConnectionState.Unsupported -> "HID unavailable"
        ConnectionState.Disconnected -> lastHostName ?: "Select device"
    }

    val statusLine = when (connectionState) {
        is ConnectionState.Connected -> "Connected · ${activeProfile.shortLabel}"
        is ConnectionState.Connecting -> "Connecting…"
        ConnectionState.Initializing -> "Registering…"
        is ConnectionState.Error -> "Tap to retry or switch"
        is ConnectionState.Unsupported -> "Check Bluetooth"
        ConnectionState.Disconnected -> if (lastHostName != null) "Disconnected · Tap to connect" else "Tap to connect"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Spacious host selector pill (tap to pick/switch TV or PC)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDevicePicker)
                        .padding(start = 14.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (connectionState is ConnectionState.Connecting ||
                        connectionState is ConnectionState.Initializing
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.8.dp,
                            color = ledColor,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(ledColor),
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = hostTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = statusLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (connectionState is ConnectionState.Connected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.UnfoldMore,
                        contentDescription = "Switch host device",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            when (connectionState) {
                is ConnectionState.Connected -> {
                    IconButton(onClick = onDisconnect) {
                        Icon(
                            imageVector = Icons.Rounded.LinkOff,
                            contentDescription = "Disconnect from ${connectionState.host.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                is ConnectionState.Disconnected, is ConnectionState.Error -> {
                    if (lastHostName != null) {
                        IconButton(onClick = onReconnect) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reconnect to $lastHostName",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                else -> Unit
            }

            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Open settings",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}
