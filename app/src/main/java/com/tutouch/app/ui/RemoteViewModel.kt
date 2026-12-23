package com.tutouch.app.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tutouch.app.bluetooth.BluetoothHidService
import com.tutouch.app.bluetooth.BondedHost
import com.tutouch.app.bluetooth.ConnectionState
import com.tutouch.app.data.AppThemeMode
import com.tutouch.app.data.ControllerMode
import com.tutouch.app.data.KeyboardEntryMode
import com.tutouch.app.data.SettingsRepository
import com.tutouch.app.data.UserSettings
import com.tutouch.app.data.VibrationStrength
import com.tutouch.app.hid.HidConstants
import com.tutouch.app.hid.HostProfile
import com.tutouch.app.hid.KeyCodeMapper
import com.tutouch.app.hid.QuickShortcut
import com.tutouch.app.hid.RemoteAction
import com.tutouch.app.sensor.GyroAirMouseEngine
import com.tutouch.app.update.ApkUpdater
import com.tutouch.app.update.GitHubReleaseChecker
import com.tutouch.app.update.ReleaseCheckResult
import com.tutouch.app.update.ReleaseInfo
import com.tutouch.app.update.SemVerComparator
import com.tutouch.app.update.UpdateDownloadState
import com.tutouch.app.widget.TuTouchWidgetProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class RemoteUiState(
    val connectionState: ConnectionState = ConnectionState.Initializing,
    val bondedHosts: List<BondedHost> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val activeProfile: HostProfile = HostProfile.UNIVERSAL,
    val controllerMode: ControllerMode = ControllerMode.DPAD,
    val isDevicePickerOpen: Boolean = false,
    val isDragLocked: Boolean = false,
    val isAirMouseActive: Boolean = false,
    val hasGyroscope: Boolean = false,
    val installedVersionName: String = "2.1.0",
    val isCheckingUpdates: Boolean = false,
    val availableUpdate: ReleaseInfo? = null,
    val showUpdateDialog: Boolean = false,
    val updateStatusMessage: String? = null,
    val updateDownloadState: UpdateDownloadState = UpdateDownloadState.Idle,
) {
    val activeHost: BondedHost?
        get() = when (val state = connectionState) {
            is ConnectionState.Connected -> state.host
            is ConnectionState.Connecting -> state.host
            else -> null
        }

    val isConnected: Boolean
        get() = connectionState is ConnectionState.Connected
}

class RemoteViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val gyroAirMouseEngine = GyroAirMouseEngine(application)

    private val _uiState = MutableStateFlow(
        RemoteUiState(
            hasGyroscope = gyroAirMouseEngine.isGyroscopeAvailable,
            installedVersionName = readInstalledVersionName(application),
        ),
    )
    val uiState: StateFlow<RemoteUiState> = _uiState.asStateFlow()

    private var hidService: BluetoothHidService? = null
    private var isServiceBound = false
    private var isBindRequested = false
    private var serviceStateJob: Job? = null
    private var hasAttemptedAutoReconnect = false
    private var hasTriggeredLaunchUpdateCheck = false
    private var updateCheckJob: Job? = null
    private var updateDownloadJob: Job? = null
    private var userInitiatedDisconnect = false
    private var activeMouseButtons: Int = HidConstants.MOUSE_BUTTON_NONE
    private var syncedModeHostAddress: String? = null
    private var hasManualModeSelection: Boolean = false
    private val keyboardBatchMutex = Mutex()
    private val activeBatchJobs = mutableSetOf<Job>()
    private val pinchZoomMutex = Mutex()
    private val activeZoomJobs = mutableSetOf<Job>()
    private var heldScrollModifier: Int = HidConstants.MOD_NONE

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? BluetoothHidService.LocalBinder ?: return
            val boundService = binder.getService()
            hidService = boundService
            isServiceBound = true
            boundService.ensureStarted()
            refreshBondedHosts()

            serviceStateJob?.cancel()
            serviceStateJob = viewModelScope.launch {
                boundService.connectionState.collect { state ->
                    handleConnectionStateChange(state)
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            serviceStateJob?.cancel()
            hidService = null
            isServiceBound = false
            isBindRequested = false
        }
    }

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                _uiState.update { current ->
                    val host = current.activeHost
                    val resolvedProfile = settings.resolveProfile(host)
                    val nextMode = if (host != null) {
                        val hostMac = host.address.uppercase()
                        if (!hasManualModeSelection || syncedModeHostAddress != hostMac) {
                            syncedModeHostAddress = hostMac
                            settings.resolvePreferredMode(host, resolvedProfile)
                        } else {
                            current.controllerMode
                        }
                    } else {
                        current.controllerMode
                    }
                    current.copy(
                        settings = settings,
                        activeProfile = resolvedProfile,
                        controllerMode = nextMode,
                    )
                }
            }
        }
    }

    fun startAndBindService() {
        val context = getApplication<Application>()
        if (isServiceBound || isBindRequested) {
            hidService?.ensureStarted()
            refreshBondedHosts()
            return
        }

        isBindRequested = true
        val intent = BluetoothHidService.startIntent(context)
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }
        context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    fun retryHidRegistration() {
        if (isServiceBound) {
            hidService?.retryRegistration()
        } else {
            startAndBindService()
        }
    }

    fun refreshBondedHosts() {
        val hosts = hidService?.getBondedHosts().orEmpty()
        _uiState.update { it.copy(bondedHosts = hosts) }
    }

    fun openDevicePicker() {
        refreshBondedHosts()
        _uiState.update { it.copy(isDevicePickerOpen = true) }
    }

    fun closeDevicePicker() {
        _uiState.update { it.copy(isDevicePickerOpen = false) }
    }

    fun connectToHost(host: BondedHost) {
        userInitiatedDisconnect = false
        hasAttemptedAutoReconnect = true
        val hostMac = host.address.uppercase()
        if (syncedModeHostAddress != hostMac) {
            syncedModeHostAddress = hostMac
            hasManualModeSelection = false
        }
        viewModelScope.launch {
            settingsRepository.setLastHost(host)
        }
        _uiState.update { current ->
            val resolvedProfile = current.settings.resolveProfile(host)
            current.copy(
                activeProfile = resolvedProfile,
                controllerMode = current.settings.resolvePreferredMode(host, resolvedProfile),
                isDevicePickerOpen = false,
            )
        }
        hidService?.connect(host.address)
    }

    fun reconnectLastHost() {
        val address = _uiState.value.settings.lastHostAddress ?: return
        userInitiatedDisconnect = false
        hasAttemptedAutoReconnect = true
        val matchingHost = _uiState.value.bondedHosts.firstOrNull {
            it.address.equals(address, ignoreCase = true)
        }
        if (matchingHost != null) {
            connectToHost(matchingHost)
        } else {
            hidService?.connect(address)
        }
    }

    fun disconnect() {
        userInitiatedDisconnect = true
        cancelActiveTextBatches()
        cancelActiveZoomJobs()
        gyroAirMouseEngine.stop()
        activeMouseButtons = HidConstants.MOUSE_BUTTON_NONE
        _uiState.update { it.copy(isDragLocked = false, isAirMouseActive = false) }
        hidService?.disconnect()
    }

    fun setProfileForHost(address: String, profile: HostProfile) {
        viewModelScope.launch {
            settingsRepository.setHostProfile(address, profile)
        }
    }

    fun setNicknameForHost(address: String, nickname: String?) {
        viewModelScope.launch {
            settingsRepository.setHostNickname(address, nickname)
            TuTouchWidgetProvider.requestWidgetUpdate(getApplication())
        }
    }

    fun setDefaultProfile(profile: HostProfile) {
        viewModelScope.launch {
            settingsRepository.setDefaultProfile(profile)
        }
    }

    fun setTouchpadSensitivity(value: Float) {
        viewModelScope.launch {
            settingsRepository.setTouchpadSensitivity(value)
        }
    }

    fun setScrollSensitivity(value: Float) {
        viewModelScope.launch {
            settingsRepository.setScrollSensitivity(value)
        }
    }

    fun setGyroSensitivity(value: Float) {
        viewModelScope.launch {
            settingsRepository.setGyroSensitivity(value)
        }
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoReconnect(enabled)
        }
    }

    fun setVibrationStrength(strength: VibrationStrength) {
        viewModelScope.launch {
            settingsRepository.setVibrationStrength(strength)
        }
    }

    fun setButtonClickSound(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setButtonClickSound(enabled)
        }
    }

    fun setHardwareVolumeKeys(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setHardwareVolumeKeys(enabled)
        }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setKeepScreenAwake(enabled)
        }
    }

    fun setReverseScroll(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setReverseScroll(enabled)
        }
    }

    fun setHorizontalScroll(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setHorizontalScroll(enabled)
        }
    }

    fun setPointerAcceleration(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPointerAcceleration(enabled)
        }
    }

    fun setNotificationMediaControls(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNotificationMediaControls(enabled)
        }
    }

    fun setShowPresenterMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setShowPresenterMode(enabled)
        }
    }

    fun setAutoOpenSoftKeyboard(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoOpenSoftKeyboard(enabled)
        }
    }

    fun setLastKeyboardMode(mode: KeyboardEntryMode) {
        viewModelScope.launch {
            settingsRepository.setLastKeyboardMode(mode)
        }
    }

    fun setQuickShortcutSlot(slotIndex: Int, shortcut: QuickShortcut) {
        viewModelScope.launch {
            settingsRepository.setQuickShortcutSlot(slotIndex, shortcut)
        }
    }

    fun resetQuickShortcuts() {
        viewModelScope.launch {
            settingsRepository.resetQuickShortcuts()
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
            TuTouchWidgetProvider.requestWidgetUpdate(getApplication())
        }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoCheckUpdates(enabled)
        }
    }

    fun maybeCheckForUpdatesOnLaunch() {
        if (hasTriggeredLaunchUpdateCheck) return
        hasTriggeredLaunchUpdateCheck = true
        viewModelScope.launch {
            val settings = runCatching {
                settingsRepository.settingsFlow.first()
            }.getOrDefault(_uiState.value.settings)
            if (!settings.autoCheckUpdates) return@launch

            val now = System.currentTimeMillis()
            if (now - settings.lastUpdateCheckEpochMs < AUTO_UPDATE_CHECK_INTERVAL_MS) {
                return@launch
            }
            performUpdateCheck(manual = false, skippedTag = settings.skippedUpdateTag)
        }
    }

    fun checkForUpdatesManually() {
        if (_uiState.value.isCheckingUpdates) return
        performUpdateCheck(manual = true, skippedTag = null)
    }

    fun openAvailableUpdateDialog() {
        if (_uiState.value.availableUpdate != null) {
            _uiState.update { it.copy(showUpdateDialog = true) }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    fun skipAvailableUpdate() {
        val tag = _uiState.value.availableUpdate?.tagName ?: return
        cancelApkDownload()
        _uiState.update {
            it.copy(
                showUpdateDialog = false,
                updateDownloadState = UpdateDownloadState.Idle,
            )
        }
        viewModelScope.launch {
            settingsRepository.setSkippedUpdateTag(tag)
        }
    }

    fun startApkDownload() {
        val release = _uiState.value.availableUpdate ?: return
        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            ApkUpdater.downloadAndVerify(
                context = getApplication(),
                release = release,
                onState = { state ->
                    _uiState.update { it.copy(updateDownloadState = state) }
                },
            )
        }
    }

    fun cancelApkDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _uiState.update { it.copy(updateDownloadState = UpdateDownloadState.Idle) }
    }

    private fun performUpdateCheck(manual: Boolean, skippedTag: String?) {
        updateCheckJob?.cancel()
        val currentVersion = _uiState.value.installedVersionName
        updateCheckJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingUpdates = true,
                    updateStatusMessage = if (manual) "Checking GitHub Releases…" else it.updateStatusMessage,
                )
            }

            val result = GitHubReleaseChecker.checkLatestRelease(currentVersion)
            when (result) {
                is ReleaseCheckResult.UpdateAvailable -> {
                    settingsRepository.setLastUpdateCheckEpochMs(System.currentTimeMillis())
                    val isSkipped = !manual &&
                        skippedTag != null &&
                        result.release.tagName.equals(skippedTag, ignoreCase = true)
                    val tagLabel = SemVerComparator.formatTag(result.release.tagName)
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            availableUpdate = result.release,
                            showUpdateDialog = manual || !isSkipped,
                            updateDownloadState = UpdateDownloadState.Idle,
                            updateStatusMessage = "Update available: $tagLabel",
                        )
                    }
                }

                is ReleaseCheckResult.UpToDate -> {
                    settingsRepository.setLastUpdateCheckEpochMs(System.currentTimeMillis())
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            availableUpdate = null,
                            showUpdateDialog = false,
                            updateStatusMessage = if (manual) {
                                "You're up to date (${SemVerComparator.formatTag(currentVersion)})."
                            } else {
                                it.updateStatusMessage
                            },
                        )
                    }
                }

                is ReleaseCheckResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdates = false,
                            updateStatusMessage = if (manual) result.message else it.updateStatusMessage,
                        )
                    }
                }
            }
        }
    }

    fun setHostMode(address: String, mode: ControllerMode) {
        viewModelScope.launch {
            settingsRepository.setHostMode(address, mode)
        }
    }

    fun selectControllerMode(mode: ControllerMode) {
        val current = _uiState.value
        if (current.controllerMode == mode) return

        releaseAllInputs()
        val host = current.activeHost
        hasManualModeSelection = true
        syncedModeHostAddress = host?.address?.uppercase()
        _uiState.update { it.copy(controllerMode = mode) }
        if (host != null) {
            setHostMode(host.address, mode)
        }
    }

    fun sendRemoteActionDown(action: RemoteAction) {
        val command = _uiState.value.activeProfile.mapAction(action)
        hidService?.sendHidCommandDown(command)
    }

    fun sendRemoteActionUp(action: RemoteAction) {
        val command = _uiState.value.activeProfile.mapAction(action)
        hidService?.sendHidCommandUp(command)
    }

    fun tapRemoteAction(action: RemoteAction) {
        viewModelScope.launch {
            val command = _uiState.value.activeProfile.mapAction(action)
            hidService?.sendHidCommandDown(command)
            delay(KEY_TAP_HOLD_MS)
            hidService?.sendHidCommandUp(command)
        }
    }

    fun sendMouseMove(dx: Int, dy: Int) {
        if (dx == 0 && dy == 0) return
        val buttons = effectiveMouseButtons()
        hidService?.sendMouseReport(buttons = buttons, dx = dx, dy = dy, wheel = 0)
    }

    fun sendMouseScroll(wheel: Int) {
        if (wheel == 0) return
        val adjustedWheel = _uiState.value.settings.applyScrollDirection(wheel)
        val buttons = effectiveMouseButtons()
        hidService?.sendMouseReport(buttons = buttons, dx = 0, dy = 0, wheel = adjustedWheel)
    }

    fun sendMouseHorizontalScroll(wheel: Int) {
        val adjustedWheel = _uiState.value.settings.applyScrollDirection(wheel).coerceIn(-6, 6)
        if (adjustedWheel == 0) return
        sendModifiedMouseWheel(
            modifiers = HidConstants.MOD_LEFT_SHIFT,
            wheel = adjustedWheel,
        )
    }

    fun sendPinchZoom(step: Int) {
        val clampedStep = step.coerceIn(-4, 4)
        if (clampedStep == 0) return
        sendModifiedMouseWheel(
            modifiers = HidConstants.MOD_LEFT_CTRL,
            wheel = clampedStep,
        )
    }

    fun endModifiedScrollGesture() {
        lateinit var job: Job
        job = viewModelScope.launch {
            pinchZoomMutex.withLock {
                if (heldScrollModifier != HidConstants.MOD_NONE) {
                    delay(ZOOM_MODIFIER_HOLD_MS)
                    heldScrollModifier = HidConstants.MOD_NONE
                    hidService?.sendKeyboardRelease()
                }
            }
        }
        activeZoomJobs.add(job)
        job.invokeOnCompletion { activeZoomJobs.remove(job) }
    }

    private fun sendModifiedMouseWheel(modifiers: Int, wheel: Int) {
        lateinit var job: Job
        job = viewModelScope.launch {
            pinchZoomMutex.withLock {
                if (heldScrollModifier != modifiers) {
                    heldScrollModifier = modifiers
                    hidService?.sendKeyboardPress(
                        keyCode = HidConstants.KEY_NONE,
                        modifiers = modifiers,
                    )
                    delay(ZOOM_MODIFIER_SETTLE_MS)
                }
                hidService?.sendMouseReport(
                    buttons = effectiveMouseButtons(),
                    dx = 0,
                    dy = 0,
                    wheel = wheel,
                )
            }
        }
        activeZoomJobs.add(job)
        job.invokeOnCompletion { activeZoomJobs.remove(job) }
    }

    fun setMouseButtonPressed(buttonMask: Int, pressed: Boolean) {
        activeMouseButtons = if (pressed) {
            activeMouseButtons or buttonMask
        } else {
            activeMouseButtons and buttonMask.inv()
        }
        hidService?.sendMouseReport(buttons = effectiveMouseButtons())
    }

    fun clickMouseButton(buttonMask: Int) {
        viewModelScope.launch {
            val pressedMask = effectiveMouseButtons() or buttonMask
            hidService?.sendMouseReport(buttons = pressedMask)
            delay(MOUSE_CLICK_HOLD_MS)
            hidService?.sendMouseReport(buttons = effectiveMouseButtons())
        }
    }

    fun toggleDragLock() {
        val nextLocked = !_uiState.value.isDragLocked
        _uiState.update { it.copy(isDragLocked = nextLocked) }
        hidService?.sendMouseReport(buttons = effectiveMouseButtons())
    }

    fun setAirMouseActive(active: Boolean) {
        if (!gyroAirMouseEngine.isGyroscopeAvailable) {
            _uiState.update { it.copy(isAirMouseActive = false) }
            return
        }
        if (active) {
            val started = gyroAirMouseEngine.start(
                sensitivityProvider = { _uiState.value.settings.gyroSensitivity },
                onDelta = { dx, dy -> sendMouseMove(dx, dy) },
            )
            _uiState.update { it.copy(isAirMouseActive = started) }
        } else {
            gyroAirMouseEngine.stop()
            _uiState.update { it.copy(isAirMouseActive = false) }
        }
    }

    fun toggleAirMouse() {
        setAirMouseActive(!_uiState.value.isAirMouseActive)
    }

    fun tapKeyCode(keyCode: Int, modifiers: Int = HidConstants.MOD_NONE) {
        viewModelScope.launch {
            hidService?.sendKeyboardPress(keyCode = keyCode, modifiers = modifiers)
            delay(KEY_TAP_HOLD_MS)
            hidService?.sendKeyboardRelease()
        }
    }

    fun sendCharacter(char: Char) {
        val stroke = KeyCodeMapper.mapChar(char) ?: return
        tapKeyCode(stroke.keyCode, stroke.modifiers)
    }

    fun sendTextBatch(text: String) {
        val normalized = text.replace("\r\n", "\n")
        val strokes = KeyCodeMapper.mapText(normalized)
        if (strokes.isEmpty()) return

        val isLongBatch = strokes.size > LONG_BATCH_THRESHOLD
        val holdMs = if (isLongBatch) LONG_BATCH_KEY_HOLD_MS else BATCH_KEY_HOLD_MS
        val gapMs = if (isLongBatch) LONG_BATCH_KEY_GAP_MS else BATCH_KEY_GAP_MS

        lateinit var job: Job
        job = viewModelScope.launch {
            keyboardBatchMutex.withLock {
                try {
                    strokes.forEach { stroke ->
                        hidService?.sendKeyboardPress(stroke.keyCode, stroke.modifiers)
                        delay(holdMs)
                        hidService?.sendKeyboardRelease()
                        delay(gapMs)
                    }
                } finally {
                    hidService?.sendKeyboardRelease()
                }
            }
        }
        activeBatchJobs.add(job)
        job.invokeOnCompletion { activeBatchJobs.remove(job) }
    }

    fun releaseAllInputs() {
        cancelActiveTextBatches()
        cancelActiveZoomJobs()
        gyroAirMouseEngine.stop()
        activeMouseButtons = HidConstants.MOUSE_BUTTON_NONE
        _uiState.update { it.copy(isDragLocked = false, isAirMouseActive = false) }
        hidService?.releaseAllInputs()
    }

    private fun cancelActiveTextBatches() {
        activeBatchJobs.toList().forEach { it.cancel() }
        activeBatchJobs.clear()
    }

    private fun cancelActiveZoomJobs() {
        activeZoomJobs.toList().forEach { it.cancel() }
        activeZoomJobs.clear()
        if (heldScrollModifier != HidConstants.MOD_NONE) {
            heldScrollModifier = HidConstants.MOD_NONE
            hidService?.sendKeyboardRelease()
        }
    }

    private fun effectiveMouseButtons(): Int =
        if (_uiState.value.isDragLocked) {
            activeMouseButtons or HidConstants.MOUSE_BUTTON_LEFT
        } else {
            activeMouseButtons
        }

    private fun handleConnectionStateChange(state: ConnectionState) {
        if (state is ConnectionState.Connected) {
            viewModelScope.launch {
                settingsRepository.setLastHost(state.host)
            }
        }
        if (state !is ConnectionState.Connected) {
            gyroAirMouseEngine.stop()
        }
        if (state is ConnectionState.Disconnected) {
            activeMouseButtons = HidConstants.MOUSE_BUTTON_NONE
        }

        _uiState.update { current ->
            val host = when (state) {
                is ConnectionState.Connected -> state.host
                is ConnectionState.Connecting -> state.host
                else -> null
            }
            val resolvedProfile = current.settings.resolveProfile(host)
            val nextMode = if (host != null) {
                val hostMac = host.address.uppercase()
                if (syncedModeHostAddress != hostMac) {
                    syncedModeHostAddress = hostMac
                    hasManualModeSelection = false
                    current.settings.resolvePreferredMode(host, resolvedProfile)
                } else {
                    current.controllerMode
                }
            } else {
                syncedModeHostAddress = null
                hasManualModeSelection = false
                current.controllerMode
            }
            current.copy(
                connectionState = state,
                activeProfile = resolvedProfile,
                controllerMode = nextMode,
                isDragLocked = if (state is ConnectionState.Connected) current.isDragLocked else false,
                isAirMouseActive = if (state is ConnectionState.Connected) current.isAirMouseActive else false,
            )
        }

        val current = _uiState.value
        if (state is ConnectionState.Disconnected &&
            current.settings.autoReconnect &&
            !hasAttemptedAutoReconnect &&
            !userInitiatedDisconnect
        ) {
            val lastMac = current.settings.lastHostAddress
            val knownHost = current.bondedHosts.firstOrNull {
                it.address.equals(lastMac, ignoreCase = true)
            }
            if (knownHost != null) {
                hasAttemptedAutoReconnect = true
                hidService?.connect(knownHost.address)
            }
        }
    }

    override fun onCleared() {
        updateCheckJob?.cancel()
        updateDownloadJob?.cancel()
        cancelActiveTextBatches()
        cancelActiveZoomJobs()
        gyroAirMouseEngine.stop()
        hidService?.releaseAllInputs()
        serviceStateJob?.cancel()
        if (isServiceBound || isBindRequested) {
            runCatching {
                getApplication<Application>().unbindService(serviceConnection)
            }
            isServiceBound = false
            isBindRequested = false
        }
        hidService = null
        super.onCleared()
    }

    private fun readInstalledVersionName(context: Context): String = runCatching {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        info.versionName?.takeIf { it.isNotBlank() } ?: "2.1.0"
    }.getOrDefault("2.1.0")

    companion object {
        private const val AUTO_UPDATE_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
        private const val KEY_TAP_HOLD_MS = 28L
        private const val MOUSE_CLICK_HOLD_MS = 32L
        private const val BATCH_KEY_HOLD_MS = 18L
        private const val BATCH_KEY_GAP_MS = 16L
        private const val LONG_BATCH_THRESHOLD = 20
        private const val LONG_BATCH_KEY_HOLD_MS = 22L
        private const val LONG_BATCH_KEY_GAP_MS = 24L
        private const val ZOOM_MODIFIER_SETTLE_MS = 45L
        private const val ZOOM_MODIFIER_HOLD_MS = 25L
    }
}
