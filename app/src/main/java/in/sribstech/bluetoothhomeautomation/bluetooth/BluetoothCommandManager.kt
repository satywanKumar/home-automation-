package `in`.sribstech.bluetoothhomeautomation.bluetooth

import `in`.sribstech.bluetoothhomeautomation.model.RelayChannel
import `in`.sribstech.bluetoothhomeautomation.model.RelayStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream

/**
 * Metadata returned when a command packet is successfully flushed to the Bluetooth output stream.
 */
data class CommandWriteResult(
    val command: String,
    val formattedPacket: String,
    val bytesWritten: Int,
    val timestampMillis: Long
)

/**
 * Centralized command transmission manager for the 4-channel Arduino relay protocol.
 *
 * All writes are:
 * - Serialized via a [Mutex] to prevent overlapping frames on HC-05 UART.
 * - Throttled slightly to protect against accidental double-taps.
 * - Terminated with a single newline (`\n`) and encoded as UTF-8.
 */
class BluetoothCommandManager(
    private val outputStreamProvider: () -> OutputStream?,
    private val isConnectedProvider: () -> Boolean,
    private val onConnectionLost: (String) -> Unit,
    private val minCommandSpacingMillis: Long = DEFAULT_MIN_COMMAND_SPACING_MS
) {
    private val writeMutex = Mutex()
    private var lastWriteTimestampMillis: Long = 0L

    /**
     * Formats a raw command string with exactly one trailing newline terminator.
     */
    fun formatCommandPacket(command: String): String {
        val clean = command.trim().replace("\r", "").replace("\n", "")
        return "$clean\n"
    }

    /**
     * Verifies connection state, appends `\n`, encodes to UTF-8, and writes bytes to the active RFCOMM stream.
     *
     * Note: A successful write only confirms the bytes left the Android Bluetooth stack.
     * It does NOT confirm the physical relay toggled until the Arduino sends an acknowledgement.
     */
    suspend fun sendCommand(command: String): Result<CommandWriteResult> = withContext(Dispatchers.IO) {
        val cleanCommand = command.trim()
        if (cleanCommand.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Command cannot be empty."))
        }

        writeMutex.withLock {
            if (!isConnectedProvider()) {
                return@withLock Result.failure(
                    IllegalStateException("Bluetooth is not connected. Connect to your HC-05 module first.")
                )
            }

            val outputStream = outputStreamProvider()
                ?: return@withLock Result.failure(
                    IllegalStateException("Bluetooth output stream is unavailable.")
                )

            // Guard rapid consecutive presses so the HC-05 serial buffer stays clean.
            val now = System.currentTimeMillis()
            val elapsed = now - lastWriteTimestampMillis
            if (lastWriteTimestampMillis > 0L && elapsed in 0 until minCommandSpacingMillis) {
                delay(minCommandSpacingMillis - elapsed)
            }

            val packet = formatCommandPacket(cleanCommand)
            val payloadBytes = packet.toByteArray(Charsets.UTF_8)

            try {
                outputStream.write(payloadBytes)
                outputStream.flush()
                val writtenAt = System.currentTimeMillis()
                lastWriteTimestampMillis = writtenAt
                Result.success(
                    CommandWriteResult(
                        command = cleanCommand,
                        formattedPacket = packet,
                        bytesWritten = payloadBytes.size,
                        timestampMillis = writtenAt
                    )
                )
            } catch (e: IOException) {
                val reason = "Bluetooth write failed: ${e.message ?: "connection closed unexpectedly."}"
                onConnectionLost(reason)
                Result.failure(IOException(reason, e))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    /**
     * Parses an optional future Arduino acknowledgement line.
     *
     * Supported acknowledgement formats:
     * - `ACK:LED_ON`, `ACK:LED_OFF`, `ACK:FAN_ON`, etc.
     * - `OK:TUBE_ON`, `OK:MACHINE_OFF`, etc.
     */
    fun parseHardwareAcknowledgement(rawLine: String): Pair<RelayChannel, RelayStatus>? {
        val normalized = rawLine.trim().uppercase()
        val commandPart = when {
            normalized.startsWith("ACK:") -> normalized.removePrefix("ACK:").trim()
            normalized.startsWith("OK:") -> normalized.removePrefix("OK:").trim()
            else -> return null
        }

        val channel = RelayChannel.fromCommand(commandPart) ?: return null
        val confirmedStatus = when (commandPart) {
            channel.onCommand -> RelayStatus.ON_CONFIRMED
            channel.offCommand -> RelayStatus.OFF_CONFIRMED
            else -> return null
        }
        return channel to confirmedStatus
    }

    companion object {
        const val DEFAULT_MIN_COMMAND_SPACING_MS = 180L
    }
}
