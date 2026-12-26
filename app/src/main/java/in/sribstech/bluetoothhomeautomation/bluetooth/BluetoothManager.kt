package `in`.sribstech.bluetoothhomeautomation.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager as AndroidBluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import `in`.sribstech.bluetoothhomeautomation.model.BluetoothConnectionState
import `in`.sribstech.bluetoothhomeautomation.model.BluetoothDeviceModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

sealed class BluetoothEvent {
    data class UnexpectedDisconnect(val message: String) : BluetoothEvent()
    data class LineReceived(val line: String) : BluetoothEvent()
    data object BluetoothTurnedOff : BluetoothEvent()
}

/**
 * Manages Android Bluetooth Classic (SPP) lifecycle for communicating with an HC-05 module.
 *
 * Uses the standard Serial Port Profile UUID: `00001101-0000-1000-8000-00805F9B34FB`.
 * Only retrieves already-paired devices (no discovery scanning or location permission required).
 */
class BluetoothManager(context: Context) {

    private val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val bluetoothAdapter: BluetoothAdapter? =
        appContext.getSystemService(AndroidBluetoothManager::class.java)?.adapter

    private val _connectionState =
        MutableStateFlow<BluetoothConnectionState>(BluetoothConnectionState.Disconnected)
    val connectionState: StateFlow<BluetoothConnectionState> = _connectionState.asStateFlow()

    private val _events = MutableSharedFlow<BluetoothEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<BluetoothEvent> = _events.asSharedFlow()

    @Volatile
    private var activeSocket: BluetoothSocket? = null

    @Volatile
    private var pendingSocket: BluetoothSocket? = null

    @Volatile
    private var outputStream: OutputStream? = null

    @Volatile
    private var inputStream: InputStream? = null

    @Volatile
    private var connectedDeviceAddress: String? = null

    private var connectJob: Job? = null
    private var readerJob: Job? = null
    private var receiverRegistered = false

    val commandManager = BluetoothCommandManager(
        outputStreamProvider = { outputStream },
        isConnectedProvider = { isSocketConnected() },
        onConnectionLost = { reason ->
            scope.launch {
                handleUnexpectedDisconnect(reason)
            }
        }
    )

    private val systemBluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(
                        BluetoothAdapter.EXTRA_STATE,
                        BluetoothAdapter.ERROR
                    )
                    if (state == BluetoothAdapter.STATE_TURNING_OFF ||
                        state == BluetoothAdapter.STATE_OFF
                    ) {
                        val wasConnectedOrConnecting =
                            _connectionState.value is BluetoothConnectionState.Connected ||
                                _connectionState.value is BluetoothConnectionState.Connecting
                        closeResources()
                        _connectionState.value = BluetoothConnectionState.Disconnected
                        if (wasConnectedOrConnecting) {
                            _events.tryEmit(BluetoothEvent.BluetoothTurnedOff)
                        }
                    }
                }

                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val disconnectedDevice: BluetoothDevice? =
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(
                                BluetoothDevice.EXTRA_DEVICE,
                                BluetoothDevice::class.java
                            )
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }
                    val activeMac = connectedDeviceAddress
                    if (activeMac != null && disconnectedDevice?.address.equals(activeMac, ignoreCase = true)) {
                        scope.launch {
                            handleUnexpectedDisconnect("HC-05 device disconnected unexpectedly.")
                        }
                    }
                }
            }
        }
    }

    init {
        registerBluetoothReceiver()
    }

    fun isBluetoothSupported(): Boolean = bluetoothAdapter != null

    fun isBluetoothEnabled(): Boolean = try {
        bluetoothAdapter?.isEnabled == true
    } catch (_: SecurityException) {
        false
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Returns already-paired Bluetooth Classic devices only.
     * Never initiates device discovery or requests location permissions.
     */
    @SuppressLint("MissingPermission")
    fun getPairedDevices(lastUsedMac: String? = null): Result<List<BluetoothDeviceModel>> {
        val adapter = bluetoothAdapter
            ?: return Result.failure(IllegalStateException("Bluetooth hardware is not available on this device."))

        if (!hasConnectPermission()) {
            return Result.failure(SecurityException("Bluetooth permission is required to view paired devices."))
        }

        if (!isBluetoothEnabled()) {
            return Result.failure(IllegalStateException("Bluetooth is turned off. Please enable Bluetooth to continue."))
        }

        return try {
            val bonded: Set<BluetoothDevice> = adapter.bondedDevices ?: emptySet()
            val mapped = bonded.map { device ->
                val safeName = try {
                    device.name.orEmpty()
                } catch (_: SecurityException) {
                    ""
                }
                val address = device.address.orEmpty()
                BluetoothDeviceModel(
                    name = safeName,
                    address = address,
                    isLastUsed = !lastUsedMac.isNullOrBlank() &&
                        address.equals(lastUsedMac, ignoreCase = true)
                )
            }.sortedWith(
                compareByDescending<BluetoothDeviceModel> { it.isLastUsed }
                    .thenByDescending { it.isLikelyHc05Module }
                    .thenBy { it.displayName.lowercase() }
            )
            Result.success(mapped)
        } catch (e: SecurityException) {
            Result.failure(SecurityException("Permission denied while reading paired Bluetooth devices.", e))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Unable to read paired devices: ${e.message ?: "unknown error"}", e))
        }
    }

    /**
     * Establishes an RFCOMM SPP socket connection to the chosen paired device on Dispatchers.IO.
     */
    @SuppressLint("MissingPermission")
    fun connect(deviceModel: BluetoothDeviceModel) {
        val adapter = bluetoothAdapter
        if (adapter == null) {
            _connectionState.value = BluetoothConnectionState.Failed(
                message = "Bluetooth is not supported on this device.",
                device = deviceModel
            )
            return
        }

        if (!hasConnectPermission()) {
            _connectionState.value = BluetoothConnectionState.Failed(
                message = "Bluetooth permission denied. Allow Nearby devices permission and try again.",
                device = deviceModel
            )
            return
        }

        if (!isBluetoothEnabled()) {
            _connectionState.value = BluetoothConnectionState.Failed(
                message = "Bluetooth is disabled. Turn on Bluetooth and try again.",
                device = deviceModel
            )
            return
        }

        if (!BluetoothAdapter.checkBluetoothAddress(deviceModel.address)) {
            _connectionState.value = BluetoothConnectionState.Failed(
                message = "Invalid Bluetooth MAC address: ${deviceModel.address}",
                device = deviceModel
            )
            return
        }

        // Cancel any previous connection attempt and cleanly close old sockets first.
        connectJob?.cancel()
        readerJob?.cancel()
        closeResources()

        _connectionState.value = BluetoothConnectionState.Connecting(deviceModel)

        connectJob = scope.launch {
            try {
                val remoteDevice = adapter.getRemoteDevice(deviceModel.address)

                val connectedSocket = withTimeout(CONNECT_TIMEOUT_MS) {
                    openRfcommSocketWithFallback(remoteDevice)
                }

                val outStream = connectedSocket.outputStream
                val inStream = connectedSocket.inputStream

                activeSocket = connectedSocket
                pendingSocket = null
                outputStream = outStream
                inputStream = inStream
                connectedDeviceAddress = deviceModel.address

                _connectionState.value = BluetoothConnectionState.Connected(deviceModel)
                startReaderLoop(deviceModel, inStream)
            } catch (_: TimeoutCancellationException) {
                closePendingSocket()
                closeResources()
                _connectionState.value = BluetoothConnectionState.Failed(
                    message = "Connection timed out after ${CONNECT_TIMEOUT_MS / 1000}s. Make sure ${deviceModel.displayName} is powered on and in range.",
                    device = deviceModel
                )
            } catch (e: CancellationException) {
                closePendingSocket()
                throw e
            } catch (e: SecurityException) {
                closePendingSocket()
                closeResources()
                _connectionState.value = BluetoothConnectionState.Failed(
                    message = "Bluetooth permission denied while connecting to ${deviceModel.displayName}.",
                    device = deviceModel
                )
            } catch (e: IOException) {
                closePendingSocket()
                closeResources()
                _connectionState.value = BluetoothConnectionState.Failed(
                    message = "Could not connect to ${deviceModel.displayName}. Verify the HC-05 module is powered on, paired, and not connected to another phone.",
                    device = deviceModel
                )
            } catch (e: Exception) {
                closePendingSocket()
                closeResources()
                _connectionState.value = BluetoothConnectionState.Failed(
                    message = "Connection failed: ${e.message ?: "unexpected Bluetooth error."}",
                    device = deviceModel
                )
            }
        }
    }

    /**
     * Attempts secure SPP RFCOMM first, falling back to insecure RFCOMM for older HC-05 modules.
     */
    @SuppressLint("MissingPermission")
    private suspend fun openRfcommSocketWithFallback(device: BluetoothDevice): BluetoothSocket =
        withContext(Dispatchers.IO) {
            var lastIoException: IOException? = null

            // Attempt 1: Standard secure SPP RFCOMM socket
            val secureSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            pendingSocket = secureSocket
            try {
                secureSocket.connect()
                return@withContext secureSocket
            } catch (e: IOException) {
                lastIoException = e
                safeClose(secureSocket)
                pendingSocket = null
            }

            // Attempt 2: Insecure SPP RFCOMM fallback (widely needed for HC-05 clones)
            val insecureSocket = device.createInsecureRfcommSocketToServiceRecord(SPP_UUID)
            pendingSocket = insecureSocket
            try {
                insecureSocket.connect()
                return@withContext insecureSocket
            } catch (e: IOException) {
                lastIoException = e
                safeClose(insecureSocket)
                pendingSocket = null
            }

            throw lastIoException ?: IOException("Unable to open RFCOMM socket to HC-05 module.")
        }

    /**
     * Reads incoming UTF-8 serial lines from the Arduino/HC-05.
     * Detects remote socket closure immediately and forwards lines for future ACK parsing.
     */
    private fun startReaderLoop(deviceModel: BluetoothDeviceModel, stream: InputStream) {
        readerJob?.cancel()
        readerJob = scope.launch(Dispatchers.IO) {
            val buffer = ByteArray(512)
            val lineBuilder = StringBuilder()

            try {
                while (isActive && isSocketConnected()) {
                    val bytesRead = stream.read(buffer)
                    if (bytesRead == -1) {
                        handleUnexpectedDisconnect("Connection closed by ${deviceModel.displayName}.")
                        break
                    }
                    if (bytesRead > 0) {
                        val chunk = String(buffer, 0, bytesRead, Charsets.UTF_8)
                        for (ch in chunk) {
                            when (ch) {
                                '\n' -> {
                                    val line = lineBuilder.toString().trim()
                                    lineBuilder.clear()
                                    if (line.isNotEmpty()) {
                                        _events.tryEmit(BluetoothEvent.LineReceived(line))
                                    }
                                }
                                '\r' -> Unit
                                else -> {
                                    if (lineBuilder.length < MAX_LINE_LENGTH) {
                                        lineBuilder.append(ch)
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (_: CancellationException) {
                // Normal disconnect cancellation.
            } catch (e: IOException) {
                if (isActive && _connectionState.value is BluetoothConnectionState.Connected) {
                    handleUnexpectedDisconnect(
                        "Lost connection to ${deviceModel.displayName}: ${e.message ?: "socket closed."}"
                    )
                }
            }
        }
    }

    /**
     * Gracefully closes the active Bluetooth socket and cancels ongoing jobs.
     */
    fun disconnect() {
        connectJob?.cancel()
        readerJob?.cancel()
        closePendingSocket()
        closeResources()
        _connectionState.value = BluetoothConnectionState.Disconnected
    }

    private fun handleUnexpectedDisconnect(message: String) {
        val wasConnected = _connectionState.value is BluetoothConnectionState.Connected
        readerJob?.cancel()
        closePendingSocket()
        closeResources()
        _connectionState.value = BluetoothConnectionState.Disconnected
        if (wasConnected) {
            _events.tryEmit(BluetoothEvent.UnexpectedDisconnect(message))
        }
    }

    private fun isSocketConnected(): Boolean {
        val socket = activeSocket ?: return false
        return try {
            socket.isConnected && outputStream != null
        } catch (_: Exception) {
            false
        }
    }

    private fun closePendingSocket() {
        pendingSocket?.let { safeClose(it) }
        pendingSocket = null
    }

    private fun closeResources() {
        connectedDeviceAddress = null
        try {
            inputStream?.close()
        } catch (_: IOException) {
        }
        inputStream = null

        try {
            outputStream?.close()
        } catch (_: IOException) {
        }
        outputStream = null

        activeSocket?.let { safeClose(it) }
        activeSocket = null
    }

    private fun safeClose(socket: BluetoothSocket) {
        try {
            socket.close()
        } catch (_: IOException) {
        }
    }

    private fun registerBluetoothReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        try {
            ContextCompat.registerReceiver(
                appContext,
                systemBluetoothReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            receiverRegistered = true
        } catch (_: Exception) {
            receiverRegistered = false
        }
    }

    fun release() {
        disconnect()
        if (receiverRegistered) {
            try {
                appContext.unregisterReceiver(systemBluetoothReceiver)
            } catch (_: IllegalArgumentException) {
            }
            receiverRegistered = false
        }
        scope.cancel()
    }

    companion object {
        /** Standard Bluetooth Serial Port Profile (SPP) UUID used by HC-05 / HC-06 modules. */
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        const val CONNECT_TIMEOUT_MS = 12_000L
        private const val MAX_LINE_LENGTH = 256
    }
}
