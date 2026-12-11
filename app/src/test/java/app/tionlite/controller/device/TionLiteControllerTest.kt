package app.tionlite.controller.device

import app.tionlite.controller.ble.TionLiteGattClient
import app.tionlite.controller.protocol.TionLitePacketFragmenter
import app.tionlite.controller.protocol.TionLiteSettingChanges
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TionLiteControllerTest {
    private val requestId = byteArrayOf(0x0D, 0xD7.toByte(), 0x1F, 0x8F.toByte())
    private val setRequestId = byteArrayOf(0x22, 0x33, 0x44, 0x55)

    @Test
    fun refreshDecodesStatusAndClosesGatt() =
        runTest {
            val fake = ScriptedGattClient(listOf(statusPayload()))
            val status = controller { fake }.refresh(DEVICE_ID)

            assertEquals(4, status.fanSpeed)
            assertEquals("close", fake.events.last())
        }

    @Test
    fun settingUsesFreshStateAndReturnsVerifiedDeviceState() =
        runTest {
            val before = statusPayload()
            val after = before.copyOf().also { it[0] = 0xC3.toByte() }
            val fake = ScriptedGattClient(listOf(before, after), setRequestId)
            val actual = controller { fake }.set(DEVICE_ID, TionLiteSettingChanges(light = false))

            assertFalse(actual.light)
            assertTrue(actual.power)
            assertTrue(actual.sound)
            assertTrue(actual.heaterEnabled)
            assertEquals(4, actual.fanSpeed)
            assertEquals(0x13, fake.commandBytes[15].toInt() and 0xFF)
            assertEquals(0x14, fake.commandBytes[18].toInt() and 0xFF)
            assertEquals(0x04, fake.commandBytes[19].toInt() and 0xFF)
            assertEquals("close", fake.events.last())
        }

    @Test
    fun reportsPostWriteMismatchInsteadOfOptimisticallyConfirming() =
        runTest {
            val fake = ScriptedGattClient(listOf(statusPayload(), statusPayload()), setRequestId)
            val error =
                expectFailure<TionLiteVerificationMismatch> {
                    controller { fake }.set(DEVICE_ID, TionLiteSettingChanges(light = false))
                }

            assertTrue(error.actual.light)
            assertEquals("close", fake.events.last())
        }

    @Test
    fun reportsMalformedStatusAsProtocolFailure() =
        runTest {
            val fake = ScriptedGattClient(listOf(byteArrayOf(0x01)))
            expectFailure<TionLiteProtocolFailure> { controller { fake }.refresh(DEVICE_ID) }
            assertEquals("close", fake.events.last())
        }

    @Test
    fun readsBackAfterAmbiguousWriteTimeoutAndDoesNotRetryAutomatically() =
        runTest {
            val first = ScriptedGattClient(listOf(statusPayload()), setRequestId, hangSetWrite = true)
            val recovery = ScriptedGattClient(listOf(statusPayload()))
            var clientIndex = 0
            val operation =
                TionLiteController(
                    clientFactory = { if (clientIndex++ == 0) first else recovery },
                    operationTimeoutMillis = 50,
                    verificationDelay = {},
                    entropySource = deterministicEntropy(),
                )

            val error =
                expectFailure<TionLiteAmbiguousWriteTimeout> {
                    operation.set(DEVICE_ID, TionLiteSettingChanges(light = false))
                }

            assertEquals(2, clientIndex)
            assertTrue(first.events.contains("close"))
            assertTrue(error.actual!!.light)
            assertEquals("close", recovery.events.last())
        }

    private fun controller(client: (String) -> ScriptedGattClient) =
        TionLiteController(
            clientFactory = { client(it) },
            operationTimeoutMillis = 5_000,
            verificationDelay = {},
            entropySource = deterministicEntropy(),
        )

    private fun deterministicEntropy() =
        object : app.tionlite.controller.device.TionLiteEntropySource {
            private val values = listOf(0x11, 0x22, 0x33, 0x44, 0x55, 0x22, 0x33, 0x44, 0x55)
            private var index = 0

            override fun nextByte(): Int = values[index++]
        }

    private fun statusPayload(): ByteArray =
        javaClass
            .getResourceAsStream("/tion-lite/reference-vectors.json")!!
            .bufferedReader()
            .use {
                kotlinx.serialization.json.Json
                    .parseToJsonElement(it.readText())
                    .jsonObject
                    .getValue("syntheticStatusResponse")
                    .jsonObject
                    .getValue("payloadHex")
                    .jsonPrimitive.content
                    .hexBytes()
            }

    private suspend inline fun <reified T : Throwable> expectFailure(crossinline block: suspend () -> Unit): T {
        try {
            block()
            throw AssertionError("Expected ${T::class.java.simpleName}")
        } catch (error: Throwable) {
            if (error is T) return error
            throw error
        }
    }

    private class ScriptedGattClient(
        private val statusResponses: List<ByteArray>,
        private val setRequestId: ByteArray = ByteArray(4),
        private val hangSetWrite: Boolean = false,
    ) : TionLiteGattClient {
        private val channel = Channel<ByteArray>(Channel.UNLIMITED)
        override val notifications: Flow<ByteArray> = channel.receiveAsFlow()
        val events = mutableListOf<String>()
        val commandBytes = ByteArray(31)
        private var statusIndex = 0
        private var commandOffset = 0

        override suspend fun connect() {
            events += "connect"
        }

        override suspend fun discoverLiteCharacteristics() {
            events += "discover"
        }

        override suspend fun enableNotifications() {
            events += "subscribe"
        }

        override suspend fun writeWithResponse(packet: ByteArray) {
            val marker = packet[0].toInt() and 0xFF
            events += "write-${marker.toString(16)}"
            if (marker == 0x80) {
                val payload = statusResponses[statusIndex++]
                emitFrame(statusFrame(payload, STATUS_ID))
                return
            }

            if (marker == 0x00) {
                commandBytes[0] = 0x00
                packet.copyInto(commandBytes, destinationOffset = 1, startIndex = 1)
                commandOffset = packet.size
            } else if (marker == 0x40 || marker == 0xC0) {
                packet.copyInto(commandBytes, destinationOffset = commandOffset, startIndex = 1)
                commandOffset += packet.size - 1
            }
            if (marker == 0xC0) {
                if (hangSetWrite) awaitCancellation()
                emitFrame(statusFrame(byteArrayOf(), this.setRequestId))
            }
        }

        override suspend fun close() {
            events += "close"
            channel.close()
        }

        private fun emitFrame(frame: ByteArray) {
            TionLitePacketFragmenter.fragment(frame).forEach { channel.trySend(it) }
        }

        private fun statusFrame(
            payload: ByteArray,
            id: ByteArray,
        ): ByteArray {
            val frame = ByteArray(15 + payload.size + 2)
            frame[0] = 0
            frame[1] = (frame.size - 1).toByte()
            frame[3] = 0x3A
            id.copyInto(frame, 7)
            payload.copyInto(frame, 15)
            frame[frame.lastIndex - 1] = 0xBB.toByte()
            frame[frame.lastIndex] = 0xAA.toByte()
            return frame
        }

        private companion object {
            val STATUS_ID = byteArrayOf(0x0D, 0xD7.toByte(), 0x1F, 0x8F.toByte())
        }
    }

    private companion object {
        const val DEVICE_ID = "AA:BB:CC:DD:EE:FF"
    }

    private fun String.hexBytes(): ByteArray = chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
