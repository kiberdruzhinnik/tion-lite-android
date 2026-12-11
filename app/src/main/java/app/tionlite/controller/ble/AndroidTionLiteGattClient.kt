package app.tionlite.controller.ble

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothStatusCodes
import android.content.Context
import android.os.Build
import app.tionlite.controller.protocol.TionLiteProtocol
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/** One short-lived native BluetoothGatt client for a single Tion Lite operation. */
class AndroidTionLiteGattClient(
    context: Context,
    private val device: BluetoothDevice,
) : TionLiteGattClient {
    private val appContext = context.applicationContext
    private val callbackLock = Any()
    private val callbacks = Channel<ByteArray>(Channel.UNLIMITED)
    private val apiOperationMutex = Mutex()

    @Volatile private var gatt: BluetoothGatt? = null

    @Volatile private var writeCharacteristic: BluetoothGattCharacteristic? = null

    @Volatile private var notifyCharacteristic: BluetoothGattCharacteristic? = null
    private var connectResult: CompletableDeferred<Unit>? = null
    private var operationResult: CompletableDeferred<Int>? = null

    override val notifications: Flow<ByteArray> = callbacks.receiveAsFlow()

    private val gattCallback =
        object : BluetoothGattCallback() {
            override fun onConnectionStateChange(
                gatt: BluetoothGatt,
                status: Int,
                newState: Int,
            ) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    failPending(IllegalStateException("GATT connection failed (status $status)"))
                    return
                }
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    synchronized(callbackLock) { connectResult }?.complete(Unit)
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    failPending(IllegalStateException("GATT device disconnected"))
                }
            }

            override fun onServicesDiscovered(
                gatt: BluetoothGatt,
                status: Int,
            ) = completeOperation(status)

            override fun onDescriptorWrite(
                gatt: BluetoothGatt,
                descriptor: BluetoothGattDescriptor,
                status: Int,
            ) = completeOperation(status)

            override fun onCharacteristicWrite(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int,
            ) = completeOperation(status)

            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray,
            ) {
                if (characteristic.uuid == NOTIFY_UUID) callbacks.trySend(value.copyOf())
            }

            @Suppress("DEPRECATION")
            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
            ) {
                if (characteristic.uuid == NOTIFY_UUID) callbacks.trySend(characteristic.value?.copyOf() ?: return)
            }
        }

    override suspend fun connect() =
        apiOperationMutex.withLock {
            check(gatt == null) { "GATT session is already connected" }
            val result = CompletableDeferred<Unit>()
            synchronized(callbackLock) { connectResult = result }
            val opened =
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        device.connectGatt(appContext, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
                    } else {
                        @Suppress("DEPRECATION")
                        device.connectGatt(appContext, false, gattCallback)
                    }
                } catch (error: SecurityException) {
                    synchronized(callbackLock) { connectResult = null }
                    throw error
                }
            if (opened == null) {
                synchronized(callbackLock) { connectResult = null }
                throw IllegalStateException("Android could not create a GATT connection")
            }
            gatt = opened
            try {
                result.await()
            } finally {
                synchronized(callbackLock) { if (connectResult === result) connectResult = null }
            }
        }

    override suspend fun discoverLiteCharacteristics() =
        apiOperationMutex.withLock {
            val client = requireGatt()
            awaitGattOperation { client.discoverServices() }
            val service =
                client.getService(SERVICE_UUID)
                    ?: throw IllegalStateException("Tion Lite GATT service was not found")
            writeCharacteristic = service.getCharacteristic(WRITE_UUID)
                ?: throw IllegalStateException("Tion Lite write characteristic was not found")
            notifyCharacteristic = service.getCharacteristic(NOTIFY_UUID)
                ?: throw IllegalStateException("Tion Lite notify characteristic was not found")
            val write = requireNotNull(writeCharacteristic)
            check((write.properties and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0) {
                "Tion Lite write characteristic does not support acknowledged writes"
            }
            val notify = requireNotNull(notifyCharacteristic)
            check((notify.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) {
                "Tion Lite notify characteristic does not support notifications"
            }
        }

    override suspend fun enableNotifications() =
        apiOperationMutex.withLock {
            val client = requireGatt()
            val characteristic = requireNotNull(notifyCharacteristic) { "GATT services have not been discovered" }
            check(client.setCharacteristicNotification(characteristic, true)) {
                "Android rejected notification subscription"
            }
            val descriptor =
                characteristic.getDescriptor(CCCD_UUID)
                    ?: throw IllegalStateException("Tion Lite notification descriptor was not found")
            awaitGattOperation {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    client.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) ==
                        BluetoothStatusCodes.SUCCESS
                } else {
                    @Suppress("DEPRECATION")
                    descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    @Suppress("DEPRECATION")
                    client.writeDescriptor(descriptor)
                }
            }
        }

    override suspend fun writeWithResponse(packet: ByteArray) =
        apiOperationMutex.withLock {
            val client = requireGatt()
            val characteristic = requireNotNull(writeCharacteristic) { "GATT services have not been discovered" }
            check(packet.isNotEmpty()) { "cannot write an empty BLE packet" }
            awaitGattOperation {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    client.writeCharacteristic(
                        characteristic,
                        packet.copyOf(),
                        BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT,
                    ) == BluetoothStatusCodes.SUCCESS
                } else {
                    @Suppress("DEPRECATION")
                    characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                    @Suppress("DEPRECATION")
                    characteristic.value = packet.copyOf()
                    @Suppress("DEPRECATION")
                    client.writeCharacteristic(characteristic)
                }
            }
        }

    override suspend fun close() =
        apiOperationMutex.withLock {
            synchronized(callbackLock) {
                connectResult?.cancel()
                operationResult?.cancel()
                connectResult = null
                operationResult = null
            }
            val client = gatt
            gatt = null
            writeCharacteristic = null
            notifyCharacteristic = null
            if (client != null) {
                runCatching { client.disconnect() }
                runCatching { client.close() }
            }
            callbacks.close()
            Unit
        }

    private suspend fun awaitGattOperation(start: () -> Boolean) {
        val result = CompletableDeferred<Int>()
        synchronized(callbackLock) {
            check(operationResult == null) { "another GATT callback operation is pending" }
            operationResult = result
        }
        val started =
            try {
                start()
            } catch (error: SecurityException) {
                synchronized(callbackLock) { if (operationResult === result) operationResult = null }
                throw error
            }
        if (!started) {
            synchronized(callbackLock) { if (operationResult === result) operationResult = null }
            throw IllegalStateException("Android rejected the GATT operation")
        }
        try {
            val status = result.await()
            check(status == BluetoothGatt.GATT_SUCCESS) { "GATT operation failed (status $status)" }
        } finally {
            synchronized(callbackLock) { if (operationResult === result) operationResult = null }
        }
    }

    private fun completeOperation(status: Int) {
        synchronized(callbackLock) { operationResult }?.complete(status)
    }

    private fun failPending(error: Throwable) {
        synchronized(callbackLock) {
            connectResult?.completeExceptionally(error)
            operationResult?.completeExceptionally(error)
        }
    }

    private fun requireGatt(): BluetoothGatt = gatt ?: error("GATT session is not connected")

    private companion object {
        val SERVICE_UUID: UUID = UUID.fromString(TionLiteProtocol.SERVICE_UUID)
        val WRITE_UUID: UUID = UUID.fromString(TionLiteProtocol.WRITE_UUID)
        val NOTIFY_UUID: UUID = UUID.fromString(TionLiteProtocol.NOTIFY_UUID)
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
