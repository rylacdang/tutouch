package com.tutouch.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tutouch.app.bluetooth.ConnectionState
import com.tutouch.app.hid.HostProfile

@Composable
fun ConnectionBanner(
    connectionState: ConnectionState,
    activeProfile: HostProfile,
    lastHostName: String?,
    onOpenDevicePicker: () -> Unit,
    onReconnect: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dotColor = when (connectionState) {
        is ConnectionState.Connected -> Color(0xFF22C55E)
        is ConnectionState.Connecting, ConnectionState.Initializing -> Color(0xFFF59E0B)
        is ConnectionState.Error, is ConnectionState.Unsupported -> Color(0xFFEF4444)
        ConnectionState.Disconnected -> Color(0xFF64748B)
    }

    val title = when (connectionState) {
        is ConnectionState.Connected -> connectionState.host.name
        is ConnectionState.Connecting -> "Connecting to ${connectionState.host.name}"
        ConnectionState.Initializing -> "Initializing Bluetooth HID…"
        is ConnectionState.Error -> "Connection failed"
        is ConnectionState.Unsupported -> "Bluetooth HID unsupported"
        ConnectionState.Disconnected -> "Not connected"
    }

    val subtitle = when (connectionState) {
        is ConnectionState.Connected -> "Connected · ${activeProfile.shortLabel}"
        is ConnectionState.Connecting -> "Using ${activeProfile.shortLabel} profile"
        is ConnectionState.Error -> connectionState.message
        is ConnectionState.Unsupported -> connectionState.reason
        ConnectionState.Initializing -> "Registering wireless peripheral"
        ConnectionState.Disconnected -> if (lastHostName != null) {
            "Last: $lastHostName · Tap to switch"
        } else {
            "Tap to pick a paired TV or PC"
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenDevicePicker)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (connectionState is ConnectionState.Connected) {
                        ProfilePill(label = activeProfile.shortLabel)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            when (connectionState) {
                is ConnectionState.Connecting, ConnectionState.Initializing -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.2.dp,
                    )
                }

                is ConnectionState.Connected -> {
                    FilledTonalIconButton(
                        onClick = onDisconnect,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LinkOff,
                            contentDescription = "Disconnect",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                else -> {
                    if (lastHostName != null) {
                        FilledTonalIconButton(
                            onClick = onReconnect,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reconnect to $lastHostName",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Select device",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfilePill(label: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.BluetoothConnected,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}
