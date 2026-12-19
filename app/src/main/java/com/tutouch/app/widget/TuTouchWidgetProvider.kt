package com.tutouch.app.widget

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.tutouch.app.MainActivity
import com.tutouch.app.R
import com.tutouch.app.bluetooth.BluetoothHidService
import com.tutouch.app.bluetooth.ConnectionState
import com.tutouch.app.data.SettingsRepository
import com.tutouch.app.data.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Compact home-screen couch widget exposing live connection status and 1-tap
 * Connect/Disconnect, Volume, Mute, and Play/Pause actions routed through BluetoothHidService.
 */
class TuTouchWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        widgetScope.launch {
            try {
                val settings = runCatching {
                    SettingsRepository(appContext).settingsFlow.first()
                }.getOrDefault(UserSettings())
                val state = BluetoothHidService.liveConnectionState.value
                appWidgetIds.forEach { widgetId ->
                    appWidgetManager.updateAppWidget(
                        widgetId,
                        buildRemoteViews(appContext, state, settings),
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE_CONNECT) {
            handleToggleConnect(context.applicationContext)
            return
        }
        super.onReceive(context, intent)
    }

    private fun handleToggleConnect(appContext: Context) {
        val currentState = BluetoothHidService.liveConnectionState.value
        if (currentState is ConnectionState.Connected || currentState is ConnectionState.Connecting) {
            runCatching {
                appContext.startService(BluetoothHidService.disconnectIntent(appContext))
            }
            return
        }

        val pendingResult = goAsync()
        widgetScope.launch {
            try {
                val settings = runCatching {
                    SettingsRepository(appContext).settingsFlow.first()
                }.getOrDefault(UserSettings())
                val canQuickConnect = hasBluetoothConnectPermission(appContext) &&
                    isBluetoothEnabled(appContext) &&
                    !settings.lastHostAddress.isNullOrBlank()

                if (canQuickConnect) {
                    runCatching {
                        ContextCompat.startForegroundService(
                            appContext,
                            BluetoothHidService.connectLastIntent(appContext),
                        )
                    }.onFailure {
                        openMainActivity(appContext)
                    }
                } else {
                    openMainActivity(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun hasBluetoothConnectPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED

    private fun isBluetoothEnabled(context: Context): Boolean {
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        return adapter?.isEnabled == true
    }

    private fun openMainActivity(context: Context) {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        runCatching { context.startActivity(launchIntent) }
    }

    companion object {
        const val ACTION_TOGGLE_CONNECT = "com.tutouch.app.widget.ACTION_TOGGLE_CONNECT"

        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun requestWidgetUpdate(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, TuTouchWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            widgetScope.launch {
                val settings = runCatching {
                    SettingsRepository(appContext).settingsFlow.first()
                }.getOrDefault(UserSettings())
                val state = BluetoothHidService.liveConnectionState.value
                ids.forEach { widgetId ->
                    manager.updateAppWidget(
                        widgetId,
                        buildRemoteViews(appContext, state, settings),
                    )
                }
            }
        }

        private fun buildRemoteViews(
            context: Context,
            state: ConnectionState,
            settings: UserSettings,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_tutouch)
            val isConnected = state is ConnectionState.Connected
            val isConnecting = state is ConnectionState.Connecting

            val hostTitle = when (state) {
                is ConnectionState.Connected -> state.host.name
                is ConnectionState.Connecting -> state.host.name
                else -> settings.lastHostName ?: context.getString(R.string.app_name)
            }
            val statusSubtitle = when (state) {
                is ConnectionState.Connected -> context.getString(R.string.widget_status_connected)
                is ConnectionState.Connecting -> context.getString(R.string.widget_status_connecting)
                else -> context.getString(R.string.widget_status_disconnected)
            }
            val ledRes = when (state) {
                is ConnectionState.Connected -> R.drawable.widget_led_connected
                is ConnectionState.Connecting -> R.drawable.widget_led_connecting
                else -> R.drawable.widget_led_disconnected
            }
            val connectLabel = if (isConnected || isConnecting) {
                context.getString(R.string.widget_action_disconnect)
            } else {
                context.getString(R.string.widget_action_connect)
            }
            val statusColor = when (state) {
                is ConnectionState.Connected -> 0xFF34C769.toInt()
                is ConnectionState.Connecting -> 0xFFEAB308.toInt()
                else -> 0xFF8C867D.toInt()
            }
            val chipBgRes = if (isConnected || isConnecting) {
                R.drawable.widget_chip_disconnect_bg
            } else {
                R.drawable.widget_chip_connect_bg
            }
            val chipTextColor = if (isConnected || isConnecting) {
                0xFFA49E94.toInt()
            } else {
                0xFFF0E8DA.toInt()
            }

            views.setTextViewText(R.id.widget_host_name, hostTitle)
            views.setTextViewText(R.id.widget_status_text, statusSubtitle)
            views.setTextColor(R.id.widget_status_text, statusColor)
            views.setImageViewResource(R.id.widget_status_led, ledRes)
            views.setTextViewText(R.id.widget_btn_connect, connectLabel)
            views.setTextColor(R.id.widget_btn_connect, chipTextColor)
            views.setInt(R.id.widget_btn_connect, "setBackgroundResource", chipBgRes)

            val openAppIntent = PendingIntent.getActivity(
                context,
                3000,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_header, openAppIntent)

            val toggleConnectIntent = PendingIntent.getBroadcast(
                context,
                3001,
                Intent(context, TuTouchWidgetProvider::class.java).setAction(ACTION_TOGGLE_CONNECT),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_btn_connect, toggleConnectIntent)

            if (isConnected) {
                views.setOnClickPendingIntent(
                    R.id.widget_btn_vol_down,
                    serviceActionPendingIntent(context, 3002, BluetoothHidService.ACTION_VOLUME_DOWN),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_btn_vol_up,
                    serviceActionPendingIntent(context, 3003, BluetoothHidService.ACTION_VOLUME_UP),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_btn_mute,
                    serviceActionPendingIntent(context, 3004, BluetoothHidService.ACTION_MUTE),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_btn_play_pause,
                    serviceActionPendingIntent(context, 3005, BluetoothHidService.ACTION_PLAY_PAUSE),
                )
            } else {
                views.setOnClickPendingIntent(R.id.widget_btn_vol_down, openAppIntent)
                views.setOnClickPendingIntent(R.id.widget_btn_vol_up, openAppIntent)
                views.setOnClickPendingIntent(R.id.widget_btn_mute, openAppIntent)
                views.setOnClickPendingIntent(R.id.widget_btn_play_pause, openAppIntent)
            }

            return views
        }

        private fun serviceActionPendingIntent(
            context: Context,
            requestCode: Int,
            action: String,
        ): PendingIntent = PendingIntent.getService(
            context,
            requestCode,
            Intent(context, BluetoothHidService::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
