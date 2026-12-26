package `in`.sribstech.bluetoothhomeautomation.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import `in`.sribstech.bluetoothhomeautomation.bluetooth.BluetoothEvent
import `in`.sribstech.bluetoothhomeautomation.bluetooth.BluetoothManager
import `in`.sribstech.bluetoothhomeautomation.data.PreferencesManager
import `in`.sribstech.bluetoothhomeautomation.model.BluetoothConnectionState
import `in`.sribstech.bluetoothhomeautomation.model.BluetoothDeviceModel
import `in`.sribstech.bluetoothhomeautomation.model.CommandLogEntry
import `in`.sribstech.bluetoothhomeautomation.model.LogDirection
import `in`.sribstech.bluetoothhomeautomation.model.RelayChannel
import `in`.sribstech.bluetoothhomeautomation.model.RelayItemState
import `in`.sribstech.bluetoothhomeautomation.model.RelayStatus
import `in`.sribstech.bluetoothhomeautomation.model.createInitialRelayStates
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong

data class HomeUiState(
    val connectionState: BluetoothConnectionState = BluetoothConnectionState.Disconnected,
    val relayStates: Map<RelayChannel, RelayItemState> = createInitialRelayStates(),
    val pairedDevices: List<BluetoothDeviceModel> = emptyList(),
    val lastSelectedDevice: BluetoothDeviceModel? = null,
    val isBluetoothSupported: Boolean = true,
    val isLoadingPairedDevices: Boolean = false,
    val pairedDevicesError: String? = null,
    val showDeviceScreen: Boolean = false,
    val showDisconnectDialog: Boolean = false,
    val showMachineConfirmDialog: Boolean = false,
    val showActivityLogSheet: Boolean = false,
    val showSafetyDialog: Boolean = false,
    val commandLogs: List<CommandLogEntry> = emptyList(),
    val commandsSentCount: Int = 0
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val bluetoothManager = BluetoothManager(application)
    private val preferencesManager = PreferencesManager(application)
    private val logIdCounter = AtomicLong(1L)

    private val _uiState = MutableStateFlow(
        HomeUiState(isBluetoothSupported = bluetoothManager.isBluetoothSupported())
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private var previousConnectionState: BluetoothConnectionState =
        BluetoothConnectionState.Disconnected

    init {
        observePreferences()
        observeConnectionState()
        observeBluetoothEvents()

        if (!bluetoothManager.isBluetoothSupported()) {
            appendLog(LogDirection.ERROR, "Bluetooth hardware is unavailable on this device.")
        } else {
            appendLog(LogDirection.STATUS, "System ready. Relay states default to UNKNOWN.")
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesManager.lastSelectedDevice.collect { savedDevice ->
                _uiState.update { it.copy(lastSelectedDevice = savedDevice) }
            }
        }
    }

    private fun observeConnectionState() {
        viewModelScope.launch {
            bluetoothManager.connectionState.collect { newState ->
                val wasConnected = previousConnectionState is BluetoothConnectionState.Connected
                previousConnectionState = newState

                when (newState) {
                    is BluetoothConnectionState.Connected -> {
                        // Safety rule: always start every new session with UNKNOWN relay states.
                        _uiState.update {
                            it.copy(
                                connectionState = newState,
                                relayStates = createInitialRelayStates()
                            )
                        }
                        appendLog(
                            LogDirection.STATUS,
                            "Connected to ${newState.device.displayName} (${newState.device.address}). Relays set to UNKNOWN."
                        )
                        _snackbarMessages.tryEmit(
                            "Connected to ${newState.device.displayName}. Relay states are UNKNOWN until sent."
                        )
                    }

                    is BluetoothConnectionState.Connecting -> {
                        _uiState.update { it.copy(connectionState = newState) }
                        appendLog(
                            LogDirection.STATUS,
                            "Connecting via SPP to ${newState.device.displayName}..."
                        )
                    }

                    is BluetoothConnectionState.Failed -> {
                        _uiState.update {
                            it.copy(
                                connectionState = newState,
                                relayStates = createInitialRelayStates()
                            )
                        }
                        appendLog(LogDirection.ERROR, newState.message)
                        _snackbarMessages.tryEmit(newState.message)
                    }

                    BluetoothConnectionState.Disconnected -> {
                        _uiState.update {
                            it.copy(
                                connectionState = newState,
                                relayStates = createInitialRelayStates()
                            )
                        }
                        if (wasConnected) {
                            appendLog(
                                LogDirection.STATUS,
                                "Disconnected. Relay controls disabled and states reset to UNKNOWN."
                            )
                        }
                    }
                }
            }
        }
    }

    private fun observeBluetoothEvents() {
        viewModelScope.launch {
            bluetoothManager.events.collect { event ->
                when (event) {
                    is BluetoothEvent.UnexpectedDisconnect -> {
                        appendLog(LogDirection.ERROR, event.message)
                        _snackbarMessages.tryEmit(event.message)
                    }

                    BluetoothEvent.BluetoothTurnedOff -> {
                        val msg = "Bluetooth was turned off. Socket closed and relay controls disabled."
                        appendLog(LogDirection.ERROR, msg)
                        _snackbarMessages.tryEmit(msg)
                    }

                    is BluetoothEvent.LineReceived -> {
                        appendLog(LogDirection.RX, event.line)
                        val ack = bluetoothManager.commandManager.parseHardwareAcknowledgement(event.line)
                        if (ack != null) {
                            val (channel, confirmedStatus) = ack
                            _uiState.update { state ->
                                val updated = state.relayStates.toMutableMap()
                                val current = updated[channel] ?: RelayItemState(channel)
                                updated[channel] = current.copy(
                                    status = confirmedStatus,
                                    isSending = false,
                                    lastCommandTimestampMillis = System.currentTimeMillis()
                                )
                                state.copy(relayStates = updated)
                            }
                            _snackbarMessages.tryEmit(
                                "${channel.deviceName} confirmed: ${confirmedStatus.shortBadge}"
                            )
                        }
                    }
                }
            }
        }
    }

    fun isBluetoothSupported(): Boolean = bluetoothManager.isBluetoothSupported()

    fun isBluetoothEnabled(): Boolean = bluetoothManager.isBluetoothEnabled()

    fun hasConnectPermission(): Boolean = bluetoothManager.hasConnectPermission()

    fun onPermissionDenied() {
        val message = "Bluetooth permission is required to view paired HC-05 devices and connect."
        appendLog(LogDirection.ERROR, message)
        _snackbarMessages.tryEmit(message)
    }

    fun onBluetoothEnableDeclined() {
        val message = "Bluetooth must be enabled to connect to your HC-05 module."
        appendLog(LogDirection.STATUS, message)
        _snackbarMessages.tryEmit(message)
    }

    fun openDeviceSelection() {
        _uiState.update { it.copy(showDeviceScreen = true) }
        refreshPairedDevices()
    }

    fun closeDeviceSelection() {
        _uiState.update { it.copy(showDeviceScreen = false) }
    }

    fun refreshPairedDevices() {
        _uiState.update { it.copy(isLoadingPairedDevices = true, pairedDevicesError = null) }
        val lastMac = _uiState.value.lastSelectedDevice?.address
        val result = bluetoothManager.getPairedDevices(lastUsedMac = lastMac)
        result
            .onSuccess { devices ->
                _uiState.update {
                    it.copy(
                        pairedDevices = devices,
                        isLoadingPairedDevices = false,
                        pairedDevicesError = null
                    )
                }
            }
            .onFailure { error ->
                val msg = error.message ?: "Unable to load paired Bluetooth devices."
                _uiState.update {
                    it.copy(
                        pairedDevices = emptyList(),
                        isLoadingPairedDevices = false,
                        pairedDevicesError = msg
                    )
                }
                appendLog(LogDirection.ERROR, msg)
            }
    }

    fun selectAndConnectDevice(device: BluetoothDeviceModel) {
        viewModelScope.launch {
            preferencesManager.saveLastDevice(device)
        }
        _uiState.update {
            it.copy(
                showDeviceScreen = false,
                lastSelectedDevice = device.copy(isLastUsed = true),
                relayStates = createInitialRelayStates()
            )
        }
        bluetoothManager.connect(device)
    }

    fun retryConnection() {
        val targetDevice = _uiState.value.connectionState.activeDevice
            ?: _uiState.value.lastSelectedDevice
        if (targetDevice != null) {
            selectAndConnectDevice(targetDevice)
        } else {
            openDeviceSelection()
        }
    }

    fun requestDisconnect() {
        if (_uiState.value.connectionState.isConnected || _uiState.value.connectionState.isConnecting) {
            _uiState.update { it.copy(showDisconnectDialog = true) }
        }
    }

    fun dismissDisconnectDialog() {
        _uiState.update { it.copy(showDisconnectDialog = false) }
    }

    fun confirmDisconnect() {
        _uiState.update { it.copy(showDisconnectDialog = false) }
        bluetoothManager.disconnect()
        appendLog(LogDirection.STATUS, "Bluetooth socket closed by user.")
        _snackbarMessages.tryEmit("Disconnected from Bluetooth device.")
    }

    fun requestRelayCommand(channel: RelayChannel, turnOn: Boolean) {
        if (!_uiState.value.connectionState.isConnected) {
            _snackbarMessages.tryEmit("Connect to your HC-05 module before controlling relays.")
            return
        }

        val currentItem = _uiState.value.relayStates[channel]
        if (currentItem?.isSending == true) {
            return
        }

        // Safety rule: require explicit confirmation before turning ON the Machine channel.
        if (channel.requiresOnConfirmation && turnOn) {
            _uiState.update { it.copy(showMachineConfirmDialog = true) }
            return
        }

        executeRelayCommand(channel, turnOn)
    }

    fun dismissMachineConfirmDialog() {
        _uiState.update { it.copy(showMachineConfirmDialog = false) }
    }

    fun confirmMachineActivation() {
        _uiState.update { it.copy(showMachineConfirmDialog = false) }
        executeRelayCommand(RelayChannel.MACHINE, turnOn = true)
    }

    private fun executeRelayCommand(channel: RelayChannel, turnOn: Boolean) {
        val command = if (turnOn) channel.onCommand else channel.offCommand
        setChannelSending(channel, true)

        viewModelScope.launch {
            val result = bluetoothManager.commandManager.sendCommand(command)
            result
                .onSuccess { writeResult ->
                    val sentStatus = if (turnOn) {
                        RelayStatus.ON_COMMAND_SENT
                    } else {
                        RelayStatus.OFF_COMMAND_SENT
                    }
                    _uiState.update { state ->
                        val updated = state.relayStates.toMutableMap()
                        updated[channel] = RelayItemState(
                            channel = channel,
                            status = sentStatus,
                            isSending = false,
                            lastCommandTimestampMillis = writeResult.timestampMillis
                        )
                        state.copy(
                            relayStates = updated,
                            commandsSentCount = state.commandsSentCount + 1
                        )
                    }
                    appendLog(
                        LogDirection.TX,
                        "${writeResult.command}\\n (${writeResult.bytesWritten} B)"
                    )
                    _snackbarMessages.tryEmit(
                        "${channel.deviceName}: ${writeResult.command} sent (awaiting hardware state)"
                    )
                }
                .onFailure { error ->
                    setChannelSending(channel, false)
                    val msg = error.message ?: "Failed to send $command."
                    appendLog(LogDirection.ERROR, msg)
                    _snackbarMessages.tryEmit(msg)
                }
        }
    }

    private fun setChannelSending(channel: RelayChannel, sending: Boolean) {
        _uiState.update { state ->
            val updated = state.relayStates.toMutableMap()
            val current = updated[channel] ?: RelayItemState(channel)
            updated[channel] = current.copy(isSending = sending)
            state.copy(relayStates = updated)
        }
    }

    fun showActivityLog() {
        _uiState.update { it.copy(showActivityLogSheet = true) }
    }

    fun hideActivityLog() {
        _uiState.update { it.copy(showActivityLogSheet = false) }
    }

    fun clearActivityLog() {
        _uiState.update { it.copy(commandLogs = emptyList()) }
    }

    fun showSafetyDialog() {
        _uiState.update { it.copy(showSafetyDialog = true) }
    }

    fun hideSafetyDialog() {
        _uiState.update { it.copy(showSafetyDialog = false) }
    }

    private fun appendLog(direction: LogDirection, message: String) {
        val entry = CommandLogEntry(
            id = logIdCounter.getAndIncrement(),
            timestampMillis = System.currentTimeMillis(),
            direction = direction,
            message = message
        )
        _uiState.update { state ->
            state.copy(
                commandLogs = (listOf(entry) + state.commandLogs).take(MAX_LOG_ENTRIES)
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        bluetoothManager.release()
    }

    companion object {
        private const val MAX_LOG_ENTRIES = 60
    }
}
