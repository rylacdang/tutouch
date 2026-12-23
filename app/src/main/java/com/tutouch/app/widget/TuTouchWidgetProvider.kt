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
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.tutouch.app.MainActivity
import com.tutouch.app.R
import com.tutouch.app.bluetooth.BluetoothHidService
import com.tutouch.app.bluetooth.ConnectionState
import com.tutouch.app.data.SettingsRepository
import com.tutouch.app.data.UserSettings
import com.tutouch.app.hid.RemoteAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Resizable, customizable home-screen couch widget adapting across:
 * - Compact (4x1): Status + Host + Connect + customizable Secondary & Primary quick keys
 * - Standard (4x2): Header + Horizontal VOL Rocker + Secondary quick key + Prev / Primary / Next
 * - Expanded (4x4): Mini Couch Remote with circular D-Pad + OK, vertical VOL Rocker, Back, Home, Secondary, Primary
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
                val settings = readSettingsSafe(appContext)
                val state = BluetoothHidService.liveConnectionState.value
                appWidgetIds.forEach { widgetId ->
                    updateSingleWidget(appContext, appWidgetManager, widgetId, state, settings)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        widgetScope.launch {
            try {
                val settings = readSettingsSafe(appContext)
                val state = BluetoothHidService.liveConnectionState.value
                updateSingleWidget(
                    context = appContext,
                    manager = appWidgetManager,
                    widgetId = appWidgetId,
                    state = state,
                    settings = settings,
                    optionsOverride = newOptions,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        widgetScope.launch {
            try {
                runCatching {
                    WidgetConfigStore(appContext).deleteConfigs(appWidgetIds)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE_CONNECT) {
            val targetHostAddress = intent.getStringExtra(BluetoothHidService.EXTRA_HOST_ADDRESS)
            handleToggleConnect(context.applicationContext, targetHostAddress)
            return
        }
        super.onReceive(context, intent)
    }

    private fun handleToggleConnect(appContext: Context, targetHostAddress: String?) {
        val currentState = BluetoothHidService.liveConnectionState.value
        val activeHostAddress = when (currentState) {
            is ConnectionState.Connected -> currentState.host.address
            is ConnectionState.Connecting -> currentState.host.address
            else -> null
        }

        val shouldDisconnect = if (!targetHostAddress.isNullOrBlank()) {
            activeHostAddress != null && activeHostAddress.equals(targetHostAddress, ignoreCase = true)
        } else {
            activeHostAddress != null
        }

        if (shouldDisconnect) {
            runCatching {
                appContext.startService(BluetoothHidService.disconnectIntent(appContext))
            }
            return
        }

        val pendingResult = goAsync()
        widgetScope.launch {
            try {
                val settings = readSettingsSafe(appContext)
                val resolvedAddress = targetHostAddress?.takeIf { it.isNotBlank() } ?: settings.lastHostAddress
                val canQuickConnect = hasBluetoothConnectPermission(appContext) &&
                    isBluetoothEnabled(appContext) &&
                    !resolvedAddress.isNullOrBlank()

                if (canQuickConnect) {
                    runCatching {
                        ContextCompat.startForegroundService(
                            appContext,
                            BluetoothHidService.connectHostIntent(appContext, resolvedAddress),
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

        private suspend fun readSettingsSafe(context: Context): UserSettings = runCatching {
            SettingsRepository(context).settingsFlow.first()
        }.getOrDefault(UserSettings())

        private suspend fun readConfigSafe(context: Context, widgetId: Int): WidgetConfig = runCatching {
            WidgetConfigStore(context).getConfig(widgetId)
        }.getOrDefault(WidgetConfig())

        fun requestWidgetUpdate(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, TuTouchWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            widgetScope.launch {
                val settings = readSettingsSafe(appContext)
                val state = BluetoothHidService.liveConnectionState.value
                ids.forEach { widgetId ->
                    updateSingleWidget(appContext, manager, widgetId, state, settings)
                }
            }
        }

        suspend fun updateWidgetNow(context: Context, widgetId: Int) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val settings = readSettingsSafe(appContext)
            val state = BluetoothHidService.liveConnectionState.value
            updateSingleWidget(appContext, manager, widgetId, state, settings)
        }

        private suspend fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            state: ConnectionState,
            settings: UserSettings,
            optionsOverride: Bundle? = null,
        ) {
            val config = readConfigSafe(context, widgetId)
            val remoteViews = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                RemoteViews(
                    mapOf(
                        SizeF(180f, 56f) to buildRemoteViewsForTier(
                            context = context,
                            widgetId = widgetId,
                            tier = WidgetSizeTier.COMPACT_4X1,
                            state = state,
                            settings = settings,
                            config = config,
                        ),
                        SizeF(250f, 108f) to buildRemoteViewsForTier(
                            context = context,
                            widgetId = widgetId,
                            tier = WidgetSizeTier.STANDARD_4X2,
                            state = state,
                            settings = settings,
                            config = config,
                        ),
                        SizeF(250f, 200f) to buildRemoteViewsForTier(
                            context = context,
                            widgetId = widgetId,
                            tier = WidgetSizeTier.EXPANDED_4X4,
                            state = state,
                            settings = settings,
                            config = config,
                        ),
                    ),
                )
            } else {
                val options = optionsOverride ?: manager.getAppWidgetOptions(widgetId)
                val minWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                val minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
                val tier = WidgetSizeTier.fromDimensions(minWidthDp, minHeightDp)
                buildRemoteViewsForTier(
                    context = context,
                    widgetId = widgetId,
                    tier = tier,
                    state = state,
                    settings = settings,
                    config = config,
                )
            }
            manager.updateAppWidget(widgetId, remoteViews)
        }

        private fun buildRemoteViewsForTier(
            context: Context,
            widgetId: Int,
            tier: WidgetSizeTier,
            state: ConnectionState,
            settings: UserSettings,
            config: WidgetConfig,
        ): RemoteViews {
            val layoutId = when (tier) {
                WidgetSizeTier.COMPACT_4X1 -> R.layout.widget_tutouch_compact
                WidgetSizeTier.STANDARD_4X2 -> R.layout.widget_tutouch_standard
                WidgetSizeTier.EXPANDED_4X4 -> R.layout.widget_tutouch_expanded
            }
            val palette = WidgetPalette.resolve(style = config.style, appThemeMode = settings.themeMode)
            val views = RemoteViews(context.packageName, layoutId)

            val pinnedAddress = config.pinnedHostAddress
            val isTargetConnected = when (state) {
                is ConnectionState.Connected ->
                    pinnedAddress == null || state.host.address.equals(pinnedAddress, ignoreCase = true)
                else -> false
            }
            val isTargetConnecting = when (state) {
                is ConnectionState.Connecting ->
                    pinnedAddress == null || state.host.address.equals(pinnedAddress, ignoreCase = true)
                else -> false
            }
            val isAnyConnected = state is ConnectionState.Connected

            val hostTitle = when {
                pinnedAddress != null ->
                    settings.resolveDisplayName(pinnedAddress, config.pinnedHostName) ?: pinnedAddress
                state is ConnectionState.Connected -> settings.resolveDisplayName(state.host)
                state is ConnectionState.Connecting -> settings.resolveDisplayName(state.host)
                else -> settings.resolveLastHostDisplayName() ?: context.getString(R.string.app_name)
            }
            val statusSubtitle = when {
                isTargetConnected -> context.getString(R.string.widget_status_connected)
                isTargetConnecting -> context.getString(R.string.widget_status_connecting)
                else -> context.getString(R.string.widget_status_disconnected)
            }
            val ledRes = when {
                isTargetConnected -> R.drawable.widget_led_connected
                isTargetConnecting -> R.drawable.widget_led_connecting
                else -> R.drawable.widget_led_disconnected
            }
            val connectLabel = if (isTargetConnected || isTargetConnecting) {
                context.getString(R.string.widget_action_disconnect)
            } else {
                context.getString(R.string.widget_action_connect)
            }
            val statusColor = when {
                isTargetConnected -> palette.statusConnectedColor
                isTargetConnecting -> palette.statusConnectingColor
                else -> palette.statusDisconnectedColor
            }
            val chipBgRes = if (isTargetConnected || isTargetConnecting) {
                palette.chipDisconnectBgRes
            } else {
                palette.chipConnectBgRes
            }
            val chipTextColor = if (isTargetConnected || isTargetConnecting) {
                palette.chipDisconnectTextColor
            } else {
                palette.chipConnectTextColor
            }

            // Apply dynamic skeuomorphic palette
            views.setInt(R.id.widget_root, "setBackgroundResource", palette.rootBgRes)
            views.setTextViewText(R.id.widget_host_name, hostTitle)
            views.setTextColor(R.id.widget_host_name, palette.hostNameColor)
            views.setImageViewResource(R.id.widget_status_led, ledRes)
            views.setTextViewText(R.id.widget_btn_connect, connectLabel)
            views.setTextColor(R.id.widget_btn_connect, chipTextColor)
            views.setInt(R.id.widget_btn_connect, "setBackgroundResource", chipBgRes)

            if (tier != WidgetSizeTier.COMPACT_4X1) {
                views.setTextViewText(R.id.widget_status_text, statusSubtitle)
                views.setTextColor(R.id.widget_status_text, statusColor)
            }

            val reqBase = (widgetId and 0x0FFF) * 32

            val openAppIntent = PendingIntent.getActivity(
                context,
                reqBase + 0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_header, openAppIntent)

            val toggleConnectIntent = PendingIntent.getBroadcast(
                context,
                reqBase + 1,
                Intent(context, TuTouchWidgetProvider::class.java).apply {
                    action = ACTION_TOGGLE_CONNECT
                    if (pinnedAddress != null) {
                        putExtra(BluetoothHidService.EXTRA_HOST_ADDRESS, pinnedAddress)
                    }
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_btn_connect, toggleConnectIntent)

            val actionsEnabled = isTargetConnected || (pinnedAddress == null && isAnyConnected)

            // Customizable Secondary & Primary quick buttons
            views.setImageViewResource(R.id.widget_btn_mute, config.secondaryAction.iconRes)
            views.setContentDescription(
                R.id.widget_btn_mute,
                context.getString(config.secondaryAction.contentDescriptionRes),
            )
            views.setInt(R.id.widget_btn_mute, "setBackgroundResource", palette.circleKeyBgRes)
            views.setInt(R.id.widget_btn_mute, "setColorFilter", palette.iconTint)

            views.setImageViewResource(R.id.widget_btn_play_pause, config.primaryAction.iconRes)
            views.setContentDescription(
                R.id.widget_btn_play_pause,
                context.getString(config.primaryAction.contentDescriptionRes),
            )
            views.setInt(R.id.widget_btn_play_pause, "setBackgroundResource", palette.primaryCircleBgRes)
            views.setInt(R.id.widget_btn_play_pause, "setColorFilter", palette.primaryIconTint)

            bindRemoteAction(views, context, R.id.widget_btn_mute, reqBase + 4, config.secondaryAction.remoteAction, actionsEnabled, openAppIntent)
            bindRemoteAction(views, context, R.id.widget_btn_play_pause, reqBase + 5, config.primaryAction.remoteAction, actionsEnabled, openAppIntent)

            if (tier == WidgetSizeTier.STANDARD_4X2 || tier == WidgetSizeTier.EXPANDED_4X4) {
                views.setInt(R.id.widget_vol_rocker, "setBackgroundResource", palette.rockerBgRes)
                views.setInt(R.id.widget_btn_vol_down, "setBackgroundResource", palette.rockerHalfBgRes)
                views.setInt(R.id.widget_btn_vol_up, "setBackgroundResource", palette.rockerHalfBgRes)
                views.setInt(R.id.widget_btn_vol_down, "setColorFilter", palette.iconTint)
                views.setInt(R.id.widget_btn_vol_up, "setColorFilter", palette.iconTint)
                views.setTextColor(R.id.widget_vol_label, palette.volLabelColor)
                bindRemoteAction(views, context, R.id.widget_btn_vol_down, reqBase + 2, RemoteAction.VOLUME_DOWN, actionsEnabled, openAppIntent)
                bindRemoteAction(views, context, R.id.widget_btn_vol_up, reqBase + 3, RemoteAction.VOLUME_UP, actionsEnabled, openAppIntent)
            }

            if (tier == WidgetSizeTier.STANDARD_4X2) {
                views.setInt(R.id.widget_divider, "setBackgroundColor", palette.dividerColor)
                views.setInt(R.id.widget_media_cluster, "setBackgroundResource", palette.rockerBgRes)
                views.setInt(R.id.widget_btn_prev, "setBackgroundResource", palette.rockerHalfBgRes)
                views.setInt(R.id.widget_btn_next, "setBackgroundResource", palette.rockerHalfBgRes)
                views.setInt(R.id.widget_btn_prev, "setColorFilter", palette.iconTint)
                views.setInt(R.id.widget_btn_next, "setColorFilter", palette.iconTint)
                bindRemoteAction(views, context, R.id.widget_btn_prev, reqBase + 6, RemoteAction.MEDIA_PREV, actionsEnabled, openAppIntent)
                bindRemoteAction(views, context, R.id.widget_btn_next, reqBase + 7, RemoteAction.MEDIA_NEXT, actionsEnabled, openAppIntent)
            }

            if (tier == WidgetSizeTier.EXPANDED_4X4) {
                views.setInt(R.id.widget_dpad_dish, "setBackgroundResource", palette.dpadDishBgRes)
                views.setInt(R.id.widget_dpad_up, "setBackgroundResource", palette.rockerHalfBgRes)
                views.setInt(R.id.widget_dpad_down, "setBackgroundResource", palette.rockerHalfBgRes)
                views.setInt(R.id.widget_dpad_left, "setBackgroundResource", palette.rockerHalfBgRes)
                views.setInt(R.id.widget_dpad_right, "setBackgroundResource", palette.rockerHalfBgRes)
                views.setInt(R.id.widget_dpad_up, "setColorFilter", palette.iconTint)
                views.setInt(R.id.widget_dpad_down, "setColorFilter", palette.iconTint)
                views.setInt(R.id.widget_dpad_left, "setColorFilter", palette.iconTint)
                views.setInt(R.id.widget_dpad_right, "setColorFilter", palette.iconTint)
                views.setInt(R.id.widget_dpad_ok, "setBackgroundResource", palette.primaryCircleBgRes)
                views.setTextColor(R.id.widget_dpad_ok, palette.primaryIconTint)

                views.setInt(R.id.widget_btn_back, "setBackgroundResource", palette.circleKeyBgRes)
                views.setInt(R.id.widget_btn_back, "setColorFilter", palette.iconTint)
                views.setInt(R.id.widget_btn_home, "setBackgroundResource", palette.sandCircleBgRes)
                views.setInt(R.id.widget_btn_home, "setColorFilter", palette.homeIconTint)

                bindRemoteAction(views, context, R.id.widget_dpad_up, reqBase + 10, RemoteAction.DPAD_UP, actionsEnabled, openAppIntent)
                bindRemoteAction(views, context, R.id.widget_dpad_down, reqBase + 11, RemoteAction.DPAD_DOWN, actionsEnabled, openAppIntent)
                bindRemoteAction(views, context, R.id.widget_dpad_left, reqBase + 12, RemoteAction.DPAD_LEFT, actionsEnabled, openAppIntent)
                bindRemoteAction(views, context, R.id.widget_dpad_right, reqBase + 13, RemoteAction.DPAD_RIGHT, actionsEnabled, openAppIntent)
                bindRemoteAction(views, context, R.id.widget_dpad_ok, reqBase + 14, RemoteAction.OK, actionsEnabled, openAppIntent)
                bindRemoteAction(views, context, R.id.widget_btn_back, reqBase + 15, RemoteAction.BACK, actionsEnabled, openAppIntent)
                bindRemoteAction(views, context, R.id.widget_btn_home, reqBase + 16, RemoteAction.HOME, actionsEnabled, openAppIntent)
            }

            return views
        }

        private fun bindRemoteAction(
            views: RemoteViews,
            context: Context,
            viewId: Int,
            requestCode: Int,
            action: RemoteAction,
            enabled: Boolean,
            fallbackIntent: PendingIntent,
        ) {
            val intent = if (enabled) {
                PendingIntent.getService(
                    context,
                    requestCode,
                    BluetoothHidService.remoteActionIntent(context, action),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            } else {
                fallbackIntent
            }
            views.setOnClickPendingIntent(viewId, intent)
        }
    }
}
