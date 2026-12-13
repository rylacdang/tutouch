package com.tutouch.app.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.tutouch.app.hid.HidCommand
import com.tutouch.app.hid.HidConstants
import com.tutouch.app.hid.HidDescriptor
import com.tutouch.app.hid.HidReportBuilder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class BluetoothHidManager(
    private val context: Context,
) {
    private val bluetoothAdapter: BluetoothAdapter? =
        context.getSystemService(BluetoothManager::class.java)?.adapter

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Initializing)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val stateLock = Any()

    @Volatile
    private var hidDevice: BluetoothHidDevice? = null

    @Volatile
    private var connectedDevice: BluetoothDevice? = null

    @Volatile
    private var isAppRegistered: Boolean = false

    @Volatile
    private var isProxyRequested: Boolean = false

    @Volatile
    private var isRegistrationPending: Boolean = false

    @Volatile
    private var isStarted: Boolean = false

    @Volatile
    private var pendingConnectAddress: String? = null

    @Volatile
    private var lastMouseLogTimeMs: Long = 0L

    private var callbackExecutor: ExecutorService? = null

    private val profileListener = object : BluetoothProfile.ServiceListener {
        @SuppressLint("MissingPermission")
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            val deviceProxy = proxy as? BluetoothHidDevice
            synchronized(stateLock) {
                isProxyRequested = false
                if (deviceProxy == null) {
                    Log.e(TAG, "HID_DEVICE profile proxy was null or incompatible")
                    isStarted = false
                    _connectionState.value = ConnectionState.Unsupported(
                        "This phone's firmware did not return a valid Bluetooth HID Device proxy.",
                    )
                    return
                }
                if (!isStarted) {
                    runCatching {
                        bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, deviceProxy)
                    }
                    return
                }
                if (hidDevice != null && (isAppRegistered || isRegistrationPending)) {
                    Log.d(TAG, "Ignoring duplicate HID_DEVICE proxy callback while already active")
                    return
                }

                hidDevice = deviceProxy
                registerHidAppLocked(deviceProxy)
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile != BluetoothProfile.HID_DEVICE) return
            Log.w(TAG, "HID_DEVICE profile service disconnected")
            synchronized(stateLock) {
                isProxyRequested = false
                isRegistrationPending = false
                isAppRegistered = false
                connectedDevice = null
                hidDevice = null
                if (isStarted) {
                    _connectionState.value = ConnectionState.Disconnected
                }
            }
        }
    }

    private val hidCallback = object : BluetoothHidDevice.Callback() {
        @SuppressLint("MissingPermission")
        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            Log.i(TAG, "onAppStatusChanged: registered=$registered plugged=${pluggedDevice?.address}")
            val pendingToConnect: String?
            val alreadyConnectedHost: BondedHost?

            synchronized(stateLock) {
                isRegistrationPending = false
                isAppRegistered = registered

                if (!registered) {
                    connectedDevice = null
                    if (isStarted && _connectionState.value !is ConnectionState.Unsupported) {
                        _connectionState.value = ConnectionState.Disconnected
                    }
                    return
                }

                val proxy = hidDevice
                if (pluggedDevice != null && proxy != null && hasConnectPermission()) {
                    val state = runCatching { proxy.getConnectionState(pluggedDevice) }.getOrDefault(
                        BluetoothProfile.STATE_DISCONNECTED,
                    )
                    if (state == BluetoothProfile.STATE_CONNECTED) {
                        connectedDevice = pluggedDevice
                        pendingConnectAddress = null
                        alreadyConnectedHost = pluggedDevice.toBondedHost()
                        pendingToConnect = null
                    } else {
                        alreadyConnectedHost = null
                        pendingToConnect = pendingConnectAddress
                        pendingConnectAddress = null
                    }
                } else {
                    alreadyConnectedHost = null
                    pendingToConnect = pendingConnectAddress
                    pendingConnectAddress = null
                }
            }

            if (alreadyConnectedHost != null) {
                _connectionState.value = ConnectionState.Connected(alreadyConnectedHost)
            } else if (pendingToConnect != null) {
                connect(pendingToConnect)
            } else {
                _connectionState.value = ConnectionState.Disconnected
            }
        }

        @SuppressLint("MissingPermission")
        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            val host = device?.toBondedHost()
            Log.i(TAG, "onConnectionStateChanged: host=${host?.name} (${host?.address}) state=$state")
            when (state) {
                BluetoothProfile.STATE_CONNECTING -> {
                    if (host != null) {
                        _connectionState.value = ConnectionState.Connecting(host)
                    }
                }

                BluetoothProfile.STATE_CONNECTED -> {
                    connectedDevice = device
                    pendingConnectAddress = null
                    if (host != null) {
                        _connectionState.value = ConnectionState.Connected(host)
                    }
                }

                BluetoothProfile.STATE_DISCONNECTED -> {
                    if (device == null || connectedDevice?.address == device.address) {
                        connectedDevice = null
                    }
                    if (_connectionState.value !is ConnectionState.Unsupported) {
                        _connectionState.value = ConnectionState.Disconnected
                    }
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onGetReport(
            device: BluetoothDevice?,
            type: Byte,
            id: Byte,
            bufferSize: Int,
        ) {
            val proxy = hidDevice ?: return
            if (device == null || !hasConnectPermission()) return
            val emptyPayload = when (id.toInt()) {
                HidConstants.REPORT_ID_MOUSE -> HidReportBuilder.mouseReleaseReport()
                HidConstants.REPORT_ID_KEYBOARD -> HidReportBuilder.keyboardReleaseReport()
                HidConstants.REPORT_ID_CONSUMER -> HidReportBuilder.consumerReleaseReport()
                else -> ByteArray(0)
            }
            runCatching {
                proxy.replyReport(device, type, id, emptyPayload)
            }.onFailure { error ->
                Log.w(TAG, "replyReport failed for reportId=$id", error)
            }
        }

        @SuppressLint("MissingPermission")
        override fun onSetReport(
            device: BluetoothDevice?,
            type: Byte,
            id: Byte,
            data: ByteArray?,
        ) {
            val proxy = hidDevice ?: return
            if (device == null || !hasConnectPermission()) return
            runCatching {
                proxy.reportError(device, BluetoothHidDevice.ERROR_RSP_SUCCESS)
            }
        }

        @SuppressLint("MissingPermission")
        override fun onSetProtocol(device: BluetoothDevice?, protocol: Byte) {
            Log.d(TAG, "onSetProtocol: protocol=$protocol")
        }
    }

    fun start() {
        synchronized(stateLock) {
            if (isAppRegistered || isRegistrationPending || isProxyRequested) {
                return
            }

            val adapter = bluetoothAdapter
            if (adapter == null) {
                _connectionState.value = ConnectionState.Unsupported(
                    "Bluetooth hardware is not available on this device.",
                )
                return
            }
            if (!hasConnectPermission()) {
                _connectionState.value = ConnectionState.Error(
                    "Bluetooth connect permission is required before starting HID service.",
                )
                return
            }
            if (!adapter.isEnabled) {
                _connectionState.value = ConnectionState.Error(
                    "Bluetooth is turned off. Turn on Bluetooth and try again.",
                )
                return
            }

            isStarted = true
            if (callbackExecutor == null || callbackExecutor?.isShutdown == true) {
                callbackExecutor = Executors.newSingleThreadExecutor { runnable ->
                    Thread(runnable, "TuTouch-HID").apply { isDaemon = true }
                }
            }

            val existingProxy = hidDevice
            if (existingProxy != null) {
                registerHidAppLocked(existingProxy)
                return
            }

            isProxyRequested = true
            _connectionState.value = ConnectionState.Initializing
            val supported = runCatching {
                adapter.getProfileProxy(context, profileListener, BluetoothProfile.HID_DEVICE)
            }.getOrElse { error ->
                Log.e(TAG, "getProfileProxy threw an exception", error)
                false
            }

            if (!supported) {
                isProxyRequested = false
                isStarted = false
                _connectionState.value = ConnectionState.Unsupported(
                    "This phone's Android ROM does not support Bluetooth HID Device (peripheral) mode.",
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun retryRegistration() {
        synchronized(stateLock) {
            val proxy = hidDevice
            if (proxy != null && hasConnectPermission()) {
                runCatching { proxy.unregisterApp() }
            }
            isAppRegistered = false
            isRegistrationPending = false
            isProxyRequested = false
            connectedDevice = null
        }
        start()
    }

    @SuppressLint("MissingPermission")
    private fun registerHidAppLocked(proxy: BluetoothHidDevice) {
        if (isAppRegistered || isRegistrationPending) return

        if (!hasConnectPermission()) {
            _connectionState.value = ConnectionState.Error("Missing Bluetooth connect permission.")
            return
        }
        val executor = callbackExecutor ?: return
        val sdpSettings = BluetoothHidDeviceAppSdpSettings(
            HID_DEVICE_NAME,
            HID_DEVICE_DESCRIPTION,
            HID_DEVICE_PROVIDER,
            BluetoothHidDevice.SUBCLASS1_COMBO,
            HidDescriptor.REPORT_DESCRIPTOR,
        )

        isRegistrationPending = true
        val registered = runCatching {
            // Passing null QoS improves compatibility across OEM Bluetooth stacks.
            proxy.registerApp(sdpSettings, null, null, executor, hidCallback)
        }.getOrElse { error ->
            Log.e(TAG, "registerApp failed with exception", error)
            false
        }

        if (!registered) {
            isRegistrationPending = false
            Log.e(TAG, "registerApp returned false")
            _connectionState.value = ConnectionState.Unsupported(
                "Bluetooth HID registration was rejected by this device's firmware (or another HID peripheral app is currently active). Close/force-stop any other Air Mouse app, toggle Bluetooth off & on, then tap Retry.",
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun getBondedHosts(): List<BondedHost> {
        val adapter = bluetoothAdapter ?: return emptyList()
        if (!hasConnectPermission() || !adapter.isEnabled) return emptyList()
        return runCatching {
            adapter.bondedDevices
                .orEmpty()
                .map { it.toBondedHost() }
                .sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    fun connect(address: String): Boolean {
        val adapter = bluetoothAdapter ?: return false
        if (!hasConnectPermission()) {
            _connectionState.value = ConnectionState.Error("Bluetooth permission missing.")
            return false
        }
        if (!adapter.isEnabled) {
            _connectionState.value = ConnectionState.Error("Turn on Bluetooth first.")
            return false
        }

        val proxy = hidDevice
        if (proxy == null || !isAppRegistered) {
            pendingConnectAddress = address
            start()
            return true
        }

        val target = runCatching {
            adapter.bondedDevices.orEmpty().firstOrNull { it.address.equals(address, ignoreCase = true) }
                ?: adapter.getRemoteDevice(address)
        }.getOrNull() ?: return false

        val host = target.toBondedHost()
        if (connectedDevice?.address.equals(target.address, ignoreCase = true)) {
            _connectionState.value = ConnectionState.Connected(host)
            return true
        }

        if (connectedDevice != null) {
            disconnect()
        }

        _connectionState.value = ConnectionState.Connecting(host)
        val initiated = runCatching {
            proxy.connect(target)
        }.getOrElse { error ->
            Log.e(TAG, "Failed to initiate HID connection to ${host.address}", error)
            false
        }

        if (!initiated) {
            _connectionState.value = ConnectionState.Error(
                message = "Could not connect to ${host.name}. Wake the device and confirm it is paired.",
                lastHost = host,
            )
        }
        return initiated
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        val proxy = hidDevice
        val device = connectedDevice
        if (proxy != null && device != null && hasConnectPermission()) {
            releaseAllInputs()
            runCatching { proxy.disconnect(device) }
                .onFailure { error -> Log.w(TAG, "disconnect failed", error) }
        }
        connectedDevice = null
        pendingConnectAddress = null
        if (_connectionState.value !is ConnectionState.Unsupported) {
            _connectionState.value = ConnectionState.Disconnected
        }
    }

    fun sendMouseReport(
        buttons: Int = HidConstants.MOUSE_BUTTON_NONE,
        dx: Int = 0,
        dy: Int = 0,
        wheel: Int = 0,
    ): Boolean = sendReport(
        reportId = HidConstants.REPORT_ID_MOUSE,
        data = HidReportBuilder.mouseReport(buttons = buttons, dx = dx, dy = dy, wheel = wheel),
    )

    fun sendKeyboardPress(
        keyCode: Int,
        modifiers: Int = HidConstants.MOD_NONE,
    ): Boolean = sendReport(
        reportId = HidConstants.REPORT_ID_KEYBOARD,
        data = HidReportBuilder.keyboardSingleKeyReport(keyCode = keyCode, modifiers = modifiers),
    )

    fun sendKeyboardRelease(): Boolean = sendReport(
        reportId = HidConstants.REPORT_ID_KEYBOARD,
        data = HidReportBuilder.keyboardReleaseReport(),
    )

    fun sendConsumerPress(usageId: Int): Boolean = sendReport(
        reportId = HidConstants.REPORT_ID_CONSUMER,
        data = HidReportBuilder.consumerReport(usageId),
    )

    fun sendConsumerRelease(): Boolean = sendReport(
        reportId = HidConstants.REPORT_ID_CONSUMER,
        data = HidReportBuilder.consumerReleaseReport(),
    )

    fun sendHidCommandDown(command: HidCommand): Boolean = when (command) {
        is HidCommand.KeyboardKey -> sendKeyboardPress(command.keyCode, command.modifiers)
        is HidCommand.ConsumerKey -> sendConsumerPress(command.usageId)
    }

    fun sendHidCommandUp(command: HidCommand): Boolean = when (command) {
        is HidCommand.KeyboardKey -> sendKeyboardRelease()
        is HidCommand.ConsumerKey -> sendConsumerRelease()
    }

    fun releaseAllInputs() {
        if (connectedDevice == null || !isAppRegistered) return
        sendReport(HidConstants.REPORT_ID_MOUSE, HidReportBuilder.mouseReleaseReport())
        sendReport(HidConstants.REPORT_ID_KEYBOARD, HidReportBuilder.keyboardReleaseReport())
        sendReport(HidConstants.REPORT_ID_CONSUMER, HidReportBuilder.consumerReleaseReport())
    }

    @SuppressLint("MissingPermission")
    fun sendReport(reportId: Int, data: ByteArray): Boolean {
        val proxy = hidDevice
        val device = connectedDevice
        if (proxy == null || device == null || !isAppRegistered || !hasConnectPermission()) {
            Log.w(
                TAG,
                "sendReport(id=$reportId) skipped: proxy=${proxy != null} device=${device?.address} registered=$isAppRegistered",
            )
            return false
        }
        val sent = runCatching {
            proxy.sendReport(device, reportId, data)
        }.getOrElse { error ->
            Log.w(TAG, "sendReport failed for id=$reportId", error)
            false
        }
        if (!sent || reportId != HidConstants.REPORT_ID_MOUSE) {
            Log.i(
                TAG,
                "sendReport(id=$reportId, bytes=${data.joinToString(" ") { "%02X".format(it) }}) -> $sent",
            )
        } else {
            val now = android.os.SystemClock.uptimeMillis()
            if (now - lastMouseLogTimeMs >= 1000L) {
                lastMouseLogTimeMs = now
                Log.i(
                    TAG,
                    "sendReport(mouse, bytes=${data.joinToString(" ") { "%02X".format(it) }}) -> $sent",
                )
            }
        }
        return sent
    }

    @SuppressLint("MissingPermission")
    fun stop() {
        val proxy: BluetoothHidDevice?
        val device: BluetoothDevice?
        val wasRegistered: Boolean

        synchronized(stateLock) {
            isStarted = false
            isProxyRequested = false
            isRegistrationPending = false
            pendingConnectAddress = null
            proxy = hidDevice
            device = connectedDevice
            wasRegistered = isAppRegistered
            isAppRegistered = false
            connectedDevice = null
            hidDevice = null
        }

        if (proxy != null && hasConnectPermission()) {
            if (device != null && wasRegistered) {
                runCatching {
                    proxy.sendReport(device, HidConstants.REPORT_ID_MOUSE, HidReportBuilder.mouseReleaseReport())
                    proxy.sendReport(device, HidConstants.REPORT_ID_KEYBOARD, HidReportBuilder.keyboardReleaseReport())
                    proxy.sendReport(device, HidConstants.REPORT_ID_CONSUMER, HidReportBuilder.consumerReleaseReport())
                    proxy.disconnect(device)
                }
            }
            if (wasRegistered) {
                runCatching { proxy.unregisterApp() }
            }
            runCatching {
                bluetoothAdapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, proxy)
            }
        }

        callbackExecutor?.shutdownNow()
        callbackExecutor = null
        _connectionState.value = ConnectionState.Disconnected
    }

    private fun hasConnectPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private fun BluetoothDevice.toBondedHost(): BondedHost {
        val safeName = if (hasConnectPermission()) {
            runCatching { name }.getOrNull()
        } else {
            null
        }
        return BondedHost(
            address = address,
            name = safeName?.takeIf { it.isNotBlank() } ?: address,
        )
    }

    companion object {
        private const val TAG = "BluetoothHidManager"
        private const val HID_DEVICE_NAME = "TuTouch Remote"
        private const val HID_DEVICE_DESCRIPTION = "Universal Bluetooth Air Mouse & Remote"
        private const val HID_DEVICE_PROVIDER = "TuTouch"
    }
}
