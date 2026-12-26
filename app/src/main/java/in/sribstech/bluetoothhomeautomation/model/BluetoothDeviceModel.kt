package `in`.sribstech.bluetoothhomeautomation.model

/**
 * Lightweight UI model for a paired Bluetooth Classic device.
 */
data class BluetoothDeviceModel(
    val name: String,
    val address: String,
    val isLastUsed: Boolean = false
) {
    val displayName: String
        get() = name.ifBlank { "Unnamed Device" }

    val isLikelyHc05Module: Boolean
        get() {
            val normalized = name.uppercase()
            return normalized.contains("HC-05") ||
                normalized.contains("HC05") ||
                normalized.contains("HC-06") ||
                normalized.contains("HC06") ||
                normalized.contains("BT") ||
                normalized.contains("SPP") ||
                normalized.contains("ARDUINO")
        }
}
