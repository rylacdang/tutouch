package com.tutouch.app.bluetooth

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.tutouch.app.MainActivity
import com.tutouch.app.R
import com.tutouch.app.TuTouchApp
import com.tutouch.app.hid.HidCommand
import com.tutouch.app.hid.HidConstants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class BluetoothHidService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): BluetoothHidService = this@BluetoothHidService
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var hidManager: BluetoothHidManager
    private var isForegroundStarted = false

    val connectionState: StateFlow<ConnectionState>
        get() = hidManager.connectionState

    override fun onCreate() {
        super.onCreate()
        hidManager = BluetoothHidManager(applicationContext)
        serviceScope.launch {
            hidManager.connectionState.collect { state ->
                if (isForegroundStarted) {
                    updateNotification(state)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                Log.i(TAG, "Quick-disconnect requested from notification")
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
                "Connected to ${state.host.name}",
                "TuTouch Bluetooth HID active",
                true,
            )

            is ConnectionState.Connecting -> Triple(
                "Connecting to ${state.host.name}",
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
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)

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

    companion object {
        private const val TAG = "BluetoothHidService"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_DISCONNECT = "com.tutouch.app.action.DISCONNECT"
        const val ACTION_STOP = "com.tutouch.app.action.STOP"

        fun startIntent(context: Context): Intent =
            Intent(context, BluetoothHidService::class.java)
    }
}
