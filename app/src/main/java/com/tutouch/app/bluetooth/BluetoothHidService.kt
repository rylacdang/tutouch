package com.tutouch.app.bluetooth

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.service.quicksettings.TileService
import android.util.Log
import androidx.core.app.NotificationCompat
import com.tutouch.app.MainActivity
import com.tutouch.app.R
import com.tutouch.app.TuTouchApp
import com.tutouch.app.data.SettingsRepository
import com.tutouch.app.data.UserSettings
import com.tutouch.app.hid.HidCommand
import com.tutouch.app.hid.HidConstants
import com.tutouch.app.hid.HostProfile
import com.tutouch.app.hid.RemoteAction
import com.tutouch.app.widget.TuTouchWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BluetoothHidService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): BluetoothHidService = this@BluetoothHidService
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var hidManager: BluetoothHidManager
    private lateinit var settingsRepository: SettingsRepository
    private var latestSettings: UserSettings = UserSettings()
    private var isForegroundStarted = false

    val connectionState: StateFlow<ConnectionState>
        get() = hidManager.connectionState

    override fun onCreate() {
        super.onCreate()
        hidManager = BluetoothHidManager(applicationContext)
        settingsRepository = SettingsRepository(applicationContext)

        serviceScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                val controlsChanged =
                    latestSettings.notificationMediaControls != settings.notificationMediaControls
                val lastHostChanged = latestSettings.lastHostName != settings.lastHostName
                val themeChanged = latestSettings.themeMode != settings.themeMode
                val nicknamesChanged = latestSettings.hostNicknames != settings.hostNicknames
                latestSettings = settings
                if (isForegroundStarted && (controlsChanged || nicknamesChanged)) {
                    updateNotification(hidManager.connectionState.value)
                }
                if (nicknamesChanged) {
                    requestTileRefresh()
                }
                if (lastHostChanged || themeChanged || nicknamesChanged) {
                    TuTouchWidgetProvider.requestWidgetUpdate(applicationContext)
                }
            }
        }

        serviceScope.launch {
            hidManager.connectionState.collect { state ->
                _liveConnectionState.value = state
                requestTileRefresh()
                TuTouchWidgetProvider.requestWidgetUpdate(applicationContext)
                if (isForegroundStarted) {
                    updateNotification(state)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE,
            ACTION_MUTE,
            ACTION_VOLUME_DOWN,
            ACTION_VOLUME_UP,
            -> {
                val action = intent.action ?: return START_STICKY
                dispatchNotificationAction(action)
            }

            ACTION_REMOTE_ACTION -> {
                val actionName = intent.getStringExtra(EXTRA_REMOTE_ACTION)
                dispatchRemoteAction(actionName)
            }

            ACTION_CONNECT_HOST -> {
                val requestedAddress = intent.getStringExtra(EXTRA_HOST_ADDRESS)
                connectToTargetOrLastHost(requestedAddress)
            }

            ACTION_CONNECT_LAST -> {
                connectToTargetOrLastHost(null)
            }

            ACTION_DISCONNECT -> {
                Log.i(TAG, "Quick-disconnect requested from notification or tile")
                hidManager.disconnect()
            }

            ACTION_STOP -> {
                Log.i(TAG, "Stop requested from notification")
                hidManager.stop()
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }

            else -> {
                ensureForeground()
                hidManager.start()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder {
        ensureForeground()
        hidManager.start()
        return binder
    }

    override fun onDestroy() {
        serviceScope.cancel()
        hidManager.stop()
        _liveConnectionState.value = ConnectionState.Disconnected
        requestTileRefresh()
        TuTouchWidgetProvider.requestWidgetUpdate(applicationContext)
        stopForegroundCompat()
        super.onDestroy()
    }

    fun ensureStarted() {
        ensureForeground()
        hidManager.start()
    }

    fun retryRegistration() {
        ensureForeground()
        hidManager.retryRegistration()
    }

    fun getBondedHosts(): List<BondedHost> = hidManager.getBondedHosts()

    fun connect(address: String): Boolean {
        ensureForeground()
        return hidManager.connect(address)
    }

    fun disconnect() {
        hidManager.disconnect()
    }

    fun sendMouseReport(
        buttons: Int = HidConstants.MOUSE_BUTTON_NONE,
        dx: Int = 0,
        dy: Int = 0,
        wheel: Int = 0,
    ): Boolean = hidManager.sendMouseReport(buttons = buttons, dx = dx, dy = dy, wheel = wheel)

    fun sendKeyboardPress(keyCode: Int, modifiers: Int = HidConstants.MOD_NONE): Boolean =
        hidManager.sendKeyboardPress(keyCode = keyCode, modifiers = modifiers)

    fun sendKeyboardRelease(): Boolean = hidManager.sendKeyboardRelease()

    fun sendConsumerPress(usageId: Int): Boolean = hidManager.sendConsumerPress(usageId)

    fun sendConsumerRelease(): Boolean = hidManager.sendConsumerRelease()

    fun sendHidCommandDown(command: HidCommand): Boolean = hidManager.sendHidCommandDown(command)

    fun sendHidCommandUp(command: HidCommand): Boolean = hidManager.sendHidCommandUp(command)

    fun releaseAllInputs() {
        hidManager.releaseAllInputs()
    }

    private fun ensureForeground() {
        if (isForegroundStarted) return
        val notification = buildNotification(hidManager.connectionState.value)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isForegroundStarted = true
        }.onFailure { error ->
            Log.w(TAG, "Unable to promote BluetoothHidService to foreground", error)
        }
    }

    private fun stopForegroundCompat() {
        if (!isForegroundStarted) return
        stopForeground(STOP_FOREGROUND_REMOVE)
        isForegroundStarted = false
    }

    private fun updateNotification(state: ConnectionState) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildNotification(state))
    }

    private fun buildNotification(state: ConnectionState): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val (title, contentText, showDisconnect) = when (state) {
            is ConnectionState.Connected -> Triple(
                "Connected to ${latestSettings.resolveDisplayName(state.host)}",
                "TuTouch Bluetooth HID active",
                true,
            )

            is ConnectionState.Connecting -> Triple(
                "Connecting to ${latestSettings.resolveDisplayName(state.host)}",
                "Establishing Bluetooth HID link…",
                true,
            )

            is ConnectionState.Unsupported -> Triple(
                "Bluetooth HID Unavailable",
                state.reason,
                false,
            )

            is ConnectionState.Error -> Triple(
                "TuTouch Ready",
                state.message,
                false,
            )

            ConnectionState.Initializing -> Triple(
                "TuTouch Starting",
                "Registering Bluetooth HID peripheral…",
                false,
            )

            ConnectionState.Disconnected -> Triple(
                "TuTouch Ready",
                "Tap to pick a paired TV or PC",
                false,
            )
        }

        val builder = NotificationCompat.Builder(this, TuTouchApp.CHANNEL_HID_CONNECTION)
            .setSmallIcon(R.drawable.ic_stat_tutouch)
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)

        if (state is ConnectionState.Connected && latestSettings.notificationMediaControls) {
            val playPauseIntent = PendingIntent.getService(
                this,
                3,
                Intent(this, BluetoothHidService::class.java).setAction(ACTION_PLAY_PAUSE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val muteIntent = PendingIntent.getService(
                this,
                4,
                Intent(this, BluetoothHidService::class.java).setAction(ACTION_MUTE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "Play/Pause", playPauseIntent)
            builder.addAction(0, "Mute", muteIntent)
        }

        if (showDisconnect) {
            val disconnectIntent = PendingIntent.getService(
                this,
                1,
                Intent(this, BluetoothHidService::class.java).setAction(ACTION_DISCONNECT),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "Disconnect", disconnectIntent)
        } else {
            val stopIntent = PendingIntent.getService(
                this,
                2,
                Intent(this, BluetoothHidService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(0, "Stop", stopIntent)
        }

        return builder.build()
    }

    private fun connectToTargetOrLastHost(requestedAddress: String?) {
        ensureForeground()
        hidManager.start()
        serviceScope.launch {
            val settings = runCatching {
                settingsRepository.settingsFlow.first()
            }.getOrDefault(latestSettings)
            latestSettings = settings
            val address = requestedAddress?.takeIf { it.isNotBlank() } ?: settings.lastHostAddress
            if (!address.isNullOrBlank()) {
                hidManager.connect(address)
            }
        }
    }

    private fun dispatchNotificationAction(action: String) {
        val connected = hidManager.connectionState.value as? ConnectionState.Connected ?: return
        val profile = latestSettings.resolveProfile(connected.host)
        val command = resolveNotificationActionCommand(action, profile) ?: return
        dispatchSingleCommand(command)
    }

    private fun dispatchRemoteAction(actionName: String?) {
        val connected = hidManager.connectionState.value as? ConnectionState.Connected ?: return
        val profile = latestSettings.resolveProfile(connected.host)
        val command = resolveRemoteActionCommand(actionName, profile) ?: return
        dispatchSingleCommand(command)
    }

    private fun dispatchSingleCommand(command: HidCommand) {
        serviceScope.launch {
            hidManager.sendHidCommandDown(command)
            delay(NOTIFICATION_KEY_HOLD_MS)
            hidManager.sendHidCommandUp(command)
        }
    }

    private fun requestTileRefresh() {
        runCatching {
            TileService.requestListeningState(
                applicationContext,
                ComponentName(applicationContext, TuTouchTileService::class.java),
            )
        }
    }

    companion object {
        private const val TAG = "BluetoothHidService"
        private const val NOTIFICATION_ID = 1001
        private const val NOTIFICATION_KEY_HOLD_MS = 28L

        const val ACTION_DISCONNECT = "com.tutouch.app.action.DISCONNECT"
        const val ACTION_STOP = "com.tutouch.app.action.STOP"
        const val ACTION_PLAY_PAUSE = "com.tutouch.app.action.PLAY_PAUSE"
        const val ACTION_MUTE = "com.tutouch.app.action.MUTE"
        const val ACTION_VOLUME_DOWN = "com.tutouch.app.action.VOLUME_DOWN"
        const val ACTION_VOLUME_UP = "com.tutouch.app.action.VOLUME_UP"
        const val ACTION_CONNECT_LAST = "com.tutouch.app.action.CONNECT_LAST"
        const val ACTION_CONNECT_HOST = "com.tutouch.app.action.CONNECT_HOST"
        const val ACTION_REMOTE_ACTION = "com.tutouch.app.action.REMOTE_ACTION"
        const val EXTRA_REMOTE_ACTION = "com.tutouch.app.extra.REMOTE_ACTION"
        const val EXTRA_HOST_ADDRESS = "com.tutouch.app.extra.HOST_ADDRESS"

        private val _liveConnectionState =
            MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
        val liveConnectionState: StateFlow<ConnectionState> = _liveConnectionState.asStateFlow()

        fun resolveNotificationActionCommand(
            action: String,
            profile: HostProfile,
        ): HidCommand? = when (action) {
            ACTION_PLAY_PAUSE -> profile.mapAction(RemoteAction.PLAY_PAUSE)
            ACTION_MUTE -> profile.mapAction(RemoteAction.MUTE)
            ACTION_VOLUME_DOWN -> profile.mapAction(RemoteAction.VOLUME_DOWN)
            ACTION_VOLUME_UP -> profile.mapAction(RemoteAction.VOLUME_UP)
            else -> null
        }

        fun resolveRemoteActionCommand(
            actionName: String?,
            profile: HostProfile,
        ): HidCommand? {
            if (actionName.isNullOrBlank()) return null
            val remoteAction = RemoteAction.entries.firstOrNull { it.name == actionName } ?: return null
            return profile.mapAction(remoteAction)
        }

        fun startIntent(context: Context): Intent =
            Intent(context, BluetoothHidService::class.java)

        fun connectLastIntent(context: Context): Intent =
            Intent(context, BluetoothHidService::class.java).setAction(ACTION_CONNECT_LAST)

        fun connectHostIntent(context: Context, address: String?): Intent =
            Intent(context, BluetoothHidService::class.java).apply {
                if (address.isNullOrBlank()) {
                    action = ACTION_CONNECT_LAST
                } else {
                    action = ACTION_CONNECT_HOST
                    putExtra(EXTRA_HOST_ADDRESS, address)
                }
            }

        fun remoteActionIntent(context: Context, remoteAction: RemoteAction): Intent =
            Intent(context, BluetoothHidService::class.java).apply {
                action = ACTION_REMOTE_ACTION
                putExtra(EXTRA_REMOTE_ACTION, remoteAction.name)
            }

        fun disconnectIntent(context: Context): Intent =
            Intent(context, BluetoothHidService::class.java).setAction(ACTION_DISCONNECT)
    }
}
