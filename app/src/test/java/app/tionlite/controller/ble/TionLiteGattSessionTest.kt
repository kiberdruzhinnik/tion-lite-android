package app.tionlite.controller.ble

import app.tionlite.controller.protocol.TionLitePacketAssembler
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class TionLiteGattSessionTest {
    @Test
    fun opensInOrderAndAcknowledgesWritesSequentially() =
        runTest {
            val fake = FakeGattClient()
            val session = TionLiteGattSession(fake)
            session.open()

            val first = async { session.write(byteArrayOf(1)) }
            val second = async { session.write(byteArrayOf(2)) }
            first.await()
            second.await()

            assertEquals(
                listOf("connect", "discover", "subscribe", "write-start-01", "write-end-01", "write-start-02", "write-end-02"),
                fake.events,
            )
        }

    @Test
    fun notificationFragmentsAreDeliveredAsAnAssembledResponse() =
        runTest {
            val requestId = byteArrayOf(0x0D, 0xD7.toByte(), 0x1F, 0x8F.toByte())
            val frame =
                byteArrayOf(
                    0x80.toByte(),
                    0x10,
                    0x00,
                    0x3A,
                    0x02,
                    0x32,
                    0x12,
                    *requestId,
                    0x48,
                    0xD3.toByte(),
                    0xC3.toByte(),
                    0x1A,
                    0xBB.toByte(),
                    0xAA.toByte(),
                )
            val fake = FakeGattClient()
            val session = TionLiteGattSession(fake)
            session.open()

            val response =
                async {
                    session.awaitResponse(TionLitePacketAssembler(requestId))
                }
            fake.notify(frame)

            assertArrayEquals(requestId, response.await().requestId)
            assertEquals(0, response.await().payload.size)
        }

    private class FakeGattClient : TionLiteGattClient {
        private val notificationsChannel = Channel<ByteArray>(Channel.UNLIMITED)
        override val notifications: Flow<ByteArray> = notificationsChannel.receiveAsFlow()
        val events = mutableListOf<String>()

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
            val id =
                packet
                    .single()
                    .toUByte()
                    .toString(16)
                    .padStart(2, '0')
            events += "write-start-$id"
            delay(10)
            events += "write-end-$id"
        }

        override suspend fun close() {
            events += "close"
        }

        fun notify(packet: ByteArray) {
            notificationsChannel.trySend(packet)
        }
    }
}
