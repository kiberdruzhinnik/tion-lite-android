package app.tionlite.controller.ble

import app.tionlite.controller.protocol.TionLitePacketAssembler
import app.tionlite.controller.protocol.TionLiteResponse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Narrow operation surface implemented by Android BluetoothGatt and exercised with a fake in JVM tests. */
interface TionLiteGattClient {
    val notifications: Flow<ByteArray>

    suspend fun connect()

    suspend fun discoverLiteCharacteristics()

    suspend fun enableNotifications()

    suspend fun writeWithResponse(packet: ByteArray)

    suspend fun close()
}

/** Serializes setup and acknowledged writes while exposing notification responses as protocol messages. */
class TionLiteGattSession(
    private val client: TionLiteGattClient,
) {
    private val operationMutex = Mutex()
    val notifications: Flow<ByteArray> get() = client.notifications

    suspend fun open() =
        operationMutex.withLock {
            client.connect()
            client.discoverLiteCharacteristics()
            client.enableNotifications()
        }

    suspend fun write(packet: ByteArray) =
        operationMutex.withLock {
            client.writeWithResponse(packet.copyOf())
        }

    suspend fun awaitResponse(assembler: TionLitePacketAssembler): TionLiteResponse = client.notifications.mapNotNull(assembler::accept).first()

    suspend fun close() = operationMutex.withLock { client.close() }
}
