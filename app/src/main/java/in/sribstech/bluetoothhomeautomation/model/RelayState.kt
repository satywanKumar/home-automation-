package `in`.sribstech.bluetoothhomeautomation.model

/**
 * Centralized definitions for the four relay channels and their Arduino SPP commands.
 */
enum class RelayChannel(
    val channelNumber: Int,
    val deviceName: String,
    val subtitle: String,
    val onCommand: String,
    val offCommand: String,
    val requiresOnConfirmation: Boolean = false
) {
    LED_BULB(
        channelNumber = 1,
        deviceName = "LED Bulb",
        subtitle = "Primary lighting load",
        onCommand = RelayCommands.LED_ON,
        offCommand = RelayCommands.LED_OFF
    ),
    FAN(
        channelNumber = 2,
        deviceName = "Fan",
        subtitle = "Ventilation & cooling",
        onCommand = RelayCommands.FAN_ON,
        offCommand = RelayCommands.FAN_OFF
    ),
    TUBE_LIGHT(
        channelNumber = 3,
        deviceName = "Tube Light",
        subtitle = "Overhead room lamp",
        onCommand = RelayCommands.TUBE_ON,
        offCommand = RelayCommands.TUBE_OFF
    ),
    MACHINE(
        channelNumber = 4,
        deviceName = "Machine",
        subtitle = "High-power equipment · Safety check",
        onCommand = RelayCommands.MACHINE_ON,
        offCommand = RelayCommands.MACHINE_OFF,
        requiresOnConfirmation = true
    );

    companion object {
        fun fromCommand(command: String): RelayChannel? {
            val trimmed = command.trim().uppercase()
            return entries.firstOrNull {
                it.onCommand.equals(trimmed, ignoreCase = true) ||
                    it.offCommand.equals(trimmed, ignoreCase = true)
            }
        }
    }
}

/**
 * Single source of truth for all Arduino serial Bluetooth command strings.
 * Modify command names here if your Arduino sketch uses a different protocol.
 */
object RelayCommands {
    const val LED_ON = "LED_ON"
    const val LED_OFF = "LED_OFF"
    const val FAN_ON = "FAN_ON"
    const val FAN_OFF = "FAN_OFF"
    const val TUBE_ON = "TUBE_ON"
    const val TUBE_OFF = "TUBE_OFF"
    const val MACHINE_ON = "MACHINE_ON"
    const val MACHINE_OFF = "MACHINE_OFF"

    fun allPairs(): List<Triple<String, String, String>> = listOf(
        Triple("LED Bulb", LED_ON, LED_OFF),
        Triple("Fan", FAN_ON, FAN_OFF),
        Triple("Tube Light", TUBE_ON, TUBE_OFF),
        Triple("Machine", MACHINE_ON, MACHINE_OFF)
    )
}

/**
 * Clearly separates unknown state, local command writes, and future hardware-confirmed states.
 */
enum class RelayStatus(
    val displayLabel: String,
    val shortBadge: String,
    val isActiveVisual: Boolean,
    val isHardwareConfirmed: Boolean
) {
    UNKNOWN(
        displayLabel = "Unknown (Unconfirmed)",
        shortBadge = "UNKNOWN",
        isActiveVisual = false,
        isHardwareConfirmed = false
    ),
    ON_COMMAND_SENT(
        displayLabel = "ON (Command Sent)",
        shortBadge = "ON · SENT",
        isActiveVisual = true,
        isHardwareConfirmed = false
    ),
    OFF_COMMAND_SENT(
        displayLabel = "OFF (Command Sent)",
        shortBadge = "OFF · SENT",
        isActiveVisual = false,
        isHardwareConfirmed = false
    ),
    ON_CONFIRMED(
        displayLabel = "ON (Hardware Confirmed)",
        shortBadge = "ON · ACK",
        isActiveVisual = true,
        isHardwareConfirmed = true
    ),
    OFF_CONFIRMED(
        displayLabel = "OFF (Hardware Confirmed)",
        shortBadge = "OFF · ACK",
        isActiveVisual = false,
        isHardwareConfirmed = true
    )
}

data class RelayItemState(
    val channel: RelayChannel,
    val status: RelayStatus = RelayStatus.UNKNOWN,
    val isSending: Boolean = false,
    val lastCommandTimestampMillis: Long? = null
)

enum class LogDirection {
    TX,
    RX,
    STATUS,
    ERROR
}

data class CommandLogEntry(
    val id: Long,
    val timestampMillis: Long,
    val direction: LogDirection,
    val message: String
)

fun createInitialRelayStates(): Map<RelayChannel, RelayItemState> =
    RelayChannel.entries.associateWith { channel ->
        RelayItemState(channel = channel, status = RelayStatus.UNKNOWN)
    }
