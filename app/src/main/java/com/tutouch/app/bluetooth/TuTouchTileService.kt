package com.tutouch.app.bluetooth

import android.Manifest
import android.app.PendingIntent
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import com.tutouch.app.MainActivity
import com.tutouch.app.R
import com.tutouch.app.data.SettingsRepository
import com.tutouch.app.data.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Android Quick Settings tile enabling 1-tap connect/disconnect to the last paired
 * Bluetooth HID host directly from the notification shade.
 */
class TuTouchTileService : TileService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var listeningJob: Job? = null

    override fun onStartListening() {
        super.onStartListening()
        listeningJob?.cancel()
        val settingsRepo = SettingsRepository(applicationContext)
        listeningJob = serviceScope.launch {
            combine(
                BluetoothHidService.liveConnectionState,
                settingsRepo.settingsFlow,
            ) { connectionState, settings ->
                connectionState to settings
            }.collect { (state, settings) ->
                applyTileState(state, settings)
            }
        }
    }

    override fun onStopListening() {
        listeningJob?.cancel()
        listeningJob = null
        super.onStopListening()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onClick() {
        super.onClick()
        val currentState = BluetoothHidService.liveConnectionState.value
        if (currentState is ConnectionState.Connected || currentState is ConnectionState.Connecting) {
            runCatching {
                startService(BluetoothHidService.disconnectIntent(applicationContext))
            }
            return
        }

        serviceScope.launch {
            val settings = runCatching {
                SettingsRepository(applicationContext).settingsFlow.first()
            }.getOrDefault(UserSettings())

            val canQuickConnect = hasBluetoothConnectPermission() &&
                isBluetoothEnabled() &&
                !settings.lastHostAddress.isNullOrBlank()

            if (canQuickConnect) {
                runCatching {
                    ContextCompat.startForegroundService(
                        applicationContext,
                        BluetoothHidService.connectLastIntent(applicationContext),
                    )
                }.onFailure {
                    openMainActivityCollapsed()
                }
            } else {
                openMainActivityCollapsed()
            }
        }
    }

    private fun applyTileState(state: ConnectionState, settings: UserSettings) {
        val tile = qsTile ?: return
        tile.label = getString(R.string.tile_tutouch_label)

        when (state) {
            is ConnectionState.Connected -> {
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = state.host.name
                }
            }

            is ConnectionState.Connecting -> {
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = "Connecting…"
                }
            }

            else -> {
                tile.state = Tile.STATE_INACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = settings.lastHostName ?: "Tap to open"
                }
            }
        }
        tile.updateTile()
    }

    private fun hasBluetoothConnectPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED

    private fun isBluetoothEnabled(): Boolean {
        val adapter = getSystemService(BluetoothManager::class.java)?.adapter
        return adapter?.isEnabled == true
    }

    private fun openMainActivityCollapsed() {
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                applicationContext,
                TILE_OPEN_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    companion object {
        private const val TILE_OPEN_REQUEST_CODE = 2001
    }
}
