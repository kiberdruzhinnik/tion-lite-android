package app.tionlite.controller.ble

import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.ParcelUuid
import app.tionlite.controller.protocol.TionLiteProtocol
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

data class DiscoveredTionLiteDevice(
    val displayName: String,
    val identifier: String,
    val rssi: Int,
    val isCompatible: Boolean = true,
)

interface TionLiteScanner {
    suspend fun scanFor(durationMillis: Long): List<DiscoveredTionLiteDevice>
}

/** Native Android scanner. A scan ends when its caller cancels or its deadline expires. */
class BleScanner(
    context: Context,
    private val operationGate: BleOperationGate = BleOperationGate(),
) : TionLiteScanner {
    private val adapter =
        context.applicationContext
            .getSystemService(BluetoothManager::class.java)
            ?.adapter

    fun scanResults(): Flow<DiscoveredTionLiteDevice> =
        callbackFlow {
            val scanner =
                adapter?.bluetoothLeScanner
                    ?: run {
                        close(IllegalStateException("Bluetooth LE scanner is unavailable or Bluetooth is off"))
                        return@callbackFlow
                    }
            val callback =
                object : ScanCallback() {
                    override fun onScanResult(
                        callbackType: Int,
                        result: ScanResult,
                    ) {
                        emitIfCompatible(result)
                    }

                    override fun onBatchScanResults(results: MutableList<ScanResult>) {
                        results.forEach(::emitIfCompatible)
                    }

                    override fun onScanFailed(errorCode: Int) {
                        close(IllegalStateException("Bluetooth scan failed (code $errorCode)"))
                    }

                    private fun emitIfCompatible(result: ScanResult) {
                        try {
                            val advertisedName = result.scanRecord?.deviceName
                            val platformName = runCatching { result.device.name }.getOrNull()
                            val name = advertisedName ?: platformName ?: "Unknown BLE device"
                            val hasLiteService =
                                result.scanRecord
                                    ?.serviceUuids
                                    ?.any { it.uuid == TION_LITE_SERVICE_UUID } == true
                            val hasLiteName =
                                listOfNotNull(advertisedName, platformName)
                                    .any { it.lowercase(Locale.ROOT).contains("br lite") }
                            trySend(
                                DiscoveredTionLiteDevice(
                                    displayName = name,
                                    identifier = result.device.address,
                                    rssi = result.rssi,
                                    isCompatible = hasLiteService || hasLiteName,
                                ),
                            )
                        } catch (error: SecurityException) {
                            close(error)
                        }
                    }
                }

            try {
                scanner.startScan(
                    null,
                    ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),
                    callback,
                )
            } catch (error: SecurityException) {
                close(error)
            } catch (error: IllegalStateException) {
                close(error)
            }

            awaitClose { runCatching { scanner.stopScan(callback) } }
        }

    override suspend fun scanFor(durationMillis: Long): List<DiscoveredTionLiteDevice> {
        require(durationMillis > 0) { "scan duration must be positive" }
        return operationGate.runExclusive(BleOperationKind.SCAN) {
            val found = linkedMapOf<String, DiscoveredTionLiteDevice>()
            withTimeoutOrNull(durationMillis) {
                scanResults().collect { result ->
                    val previous = found[result.identifier]
                    if (previous == null || result.rssi > previous.rssi) {
                        found[result.identifier] = result
                    }
                }
            }
            found.values.sortedByDescending { it.rssi }
        }
    }

    private companion object {
        val TION_LITE_SERVICE_UUID = ParcelUuid.fromString(TionLiteProtocol.SERVICE_UUID)
    }
}
