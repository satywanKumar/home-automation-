package `in`.sribstech.bluetoothhomeautomation.model

/**
 * Represents the actual Bluetooth Classic (RFCOMM SPP) socket connection lifecycle.
 */
sealed class BluetoothConnectionState {
    data object Disconnected : BluetoothConnectionState()

    data class Connecting(
        val device: BluetoothDeviceModel
    ) : BluetoothConnectionState()

    data class Connected(
        val device: BluetoothDeviceModel
    ) : BluetoothConnectionState()

    data class Failed(
        val message: String,
        val device: BluetoothDeviceModel? = null
    ) : BluetoothConnectionState()

    val isConnected: Boolean
        get() = this is Connected

    val isConnecting: Boolean
        get() = this is Connecting

    val activeDevice: BluetoothDeviceModel?
        get() = when (this) {
            is Disconnected -> null
            is Connecting -> device
            is Connected -> device
            is Failed -> device
        }
}
