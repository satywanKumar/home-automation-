package `in`.sribstech.bluetoothhomeautomation

import `in`.sribstech.bluetoothhomeautomation.bluetooth.BluetoothCommandManager
import `in`.sribstech.bluetoothhomeautomation.model.RelayChannel
import `in`.sribstech.bluetoothhomeautomation.model.RelayCommands
import `in`.sribstech.bluetoothhomeautomation.model.RelayStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream

class BluetoothCommandManagerTest {

    @Test
    fun formatCommandPacket_appendsSingleNewline() {
        val manager = BluetoothCommandManager(
            outputStreamProvider = { null },
            isConnectedProvider = { false },
            onConnectionLost = {}
        )

        assertEquals("LED_ON\n", manager.formatCommandPacket(RelayCommands.LED_ON))
        assertEquals("FAN_OFF\n", manager.formatCommandPacket("  FAN_OFF\r\n"))
        assertEquals("MACHINE_ON\n", manager.formatCommandPacket("MACHINE_ON\n\n"))
    }

    @Test
    fun sendCommand_writesUtf8NewlineTerminatedBytes() = runTest {
        val output = ByteArrayOutputStream()
        val manager = BluetoothCommandManager(
            outputStreamProvider = { output },
            isConnectedProvider = { true },
            onConnectionLost = {},
            minCommandSpacingMillis = 0L
        )

        val result = manager.sendCommand(RelayCommands.TUBE_ON)
        assertTrue(result.isSuccess)
        assertEquals("TUBE_ON\n", output.toString(Charsets.UTF_8.name()))
        assertEquals(8, result.getOrThrow().bytesWritten)
    }

    @Test
    fun sendCommand_failsWhenDisconnected() = runTest {
        val output = ByteArrayOutputStream()
        val manager = BluetoothCommandManager(
            outputStreamProvider = { output },
            isConnectedProvider = { false },
            onConnectionLost = {},
            minCommandSpacingMillis = 0L
        )

        val result = manager.sendCommand(RelayCommands.LED_ON)
        assertTrue(result.isFailure)
        assertEquals(0, output.size())
    }

    @Test
    fun sendCommand_notifiesConnectionLostOnIoException() = runTest {
        var disconnectReason: String? = null
        val failingStream = object : OutputStream() {
            override fun write(b: Int) {
                throw IOException("Broken pipe")
            }
        }
        val manager = BluetoothCommandManager(
            outputStreamProvider = { failingStream },
            isConnectedProvider = { true },
            onConnectionLost = { disconnectReason = it },
            minCommandSpacingMillis = 0L
        )

        val result = manager.sendCommand(RelayCommands.MACHINE_ON)
        assertTrue(result.isFailure)
        assertTrue(disconnectReason?.contains("Broken pipe") == true)
    }

    @Test
    fun parseHardwareAcknowledgement_recognizesAckAndOkPrefixesOnly() {
        val manager = BluetoothCommandManager(
            outputStreamProvider = { null },
            isConnectedProvider = { false },
            onConnectionLost = {}
        )

        assertEquals(
            RelayChannel.LED_BULB to RelayStatus.ON_CONFIRMED,
            manager.parseHardwareAcknowledgement("ACK:LED_ON")
        )
        assertEquals(
            RelayChannel.FAN to RelayStatus.OFF_CONFIRMED,
            manager.parseHardwareAcknowledgement("ok:fan_off")
        )
        assertEquals(
            RelayChannel.MACHINE to RelayStatus.ON_CONFIRMED,
            manager.parseHardwareAcknowledgement("ACK:MACHINE_ON\r\n")
        )
        assertNull(manager.parseHardwareAcknowledgement("LED_ON"))
        assertNull(manager.parseHardwareAcknowledgement("RANDOM_NOISE"))
    }

    @Test
    fun allEightRelayCommands_matchRequiredProtocol() {
        assertEquals("LED_ON", RelayCommands.LED_ON)
        assertEquals("LED_OFF", RelayCommands.LED_OFF)
        assertEquals("FAN_ON", RelayCommands.FAN_ON)
        assertEquals("FAN_OFF", RelayCommands.FAN_OFF)
        assertEquals("TUBE_ON", RelayCommands.TUBE_ON)
        assertEquals("TUBE_OFF", RelayCommands.TUBE_OFF)
        assertEquals("MACHINE_ON", RelayCommands.MACHINE_ON)
        assertEquals("MACHINE_OFF", RelayCommands.MACHINE_OFF)
    }
}
