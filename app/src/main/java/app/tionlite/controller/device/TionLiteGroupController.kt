package app.tionlite.controller.device

import app.tionlite.controller.protocol.TionLiteSettingChanges
import app.tionlite.controller.protocol.TionLiteStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

data class TionLiteDeviceResult(
    val device: SavedTionLiteDevice,
    val status: TionLiteStatus? = null,
    val failure: TionLiteOperationFailure? = null,
) {
    val succeeded: Boolean get() = status != null && failure == null
}

data class TionLiteGroupResult(
    val operationName: String,
    val devices: List<TionLiteDeviceResult>,
) {
    val succeededCount: Int get() = devices.count(TionLiteDeviceResult::succeeded)
    val failedCount: Int get() = devices.size - succeededCount
    val allSucceeded: Boolean get() = failedCount == 0
}

/** Runs each saved device operation sequentially and records failures without stopping the group. */
class TionLiteGroupController(
    private val savedDevices: Flow<List<SavedTionLiteDevice>>,
    private val operations: TionLiteDeviceOperations,
) {
    suspend fun refreshAll(): TionLiteGroupResult = runSequentially("Refresh all") { id ->
        operations.refresh(id)
    }

    suspend fun applyToAll(changes: TionLiteSettingChanges): TionLiteGroupResult =
        runSequentially("Apply settings to all") { id -> operations.set(id, changes) }

    private suspend fun runSequentially(
        operationName: String,
        action: suspend (String) -> TionLiteStatus,
    ): TionLiteGroupResult {
        val devices = savedDevices.first()
        val results = mutableListOf<TionLiteDeviceResult>()
        devices.forEach { device ->
            try {
                results += TionLiteDeviceResult(
                    device = device,
                    status = action(device.bluetoothIdentifier),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: TionLiteOperationFailure) {
                results += TionLiteDeviceResult(device = device, failure = failure)
            } catch (failure: Exception) {
                results += TionLiteDeviceResult(
                    device = device,
                    failure = TionLiteUnavailable(failure.message ?: "Device operation failed", failure),
                )
            }
        }
        return TionLiteGroupResult(operationName, results)
    }
}
