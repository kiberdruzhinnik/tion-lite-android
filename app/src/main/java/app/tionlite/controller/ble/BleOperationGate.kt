package app.tionlite.controller.ble

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class BleOperationKind { SCAN, REFRESH, CONTROL }

data class ActiveBleOperation(
    val kind: BleOperationKind,
    val androidIdentifier: String? = null,
    val startedAtMillis: Long,
)

/** Shared app-level lock and foreground operation indicator for scanning and short GATT sessions. */
class BleOperationGate(
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private val mutex = Mutex()
    private val mutableActiveOperation = MutableStateFlow<ActiveBleOperation?>(null)
    val activeOperation: StateFlow<ActiveBleOperation?> = mutableActiveOperation.asStateFlow()

    suspend fun <T> runExclusive(
        kind: BleOperationKind,
        androidIdentifier: String? = null,
        operation: suspend () -> T,
    ): T =
        mutex.withLock {
            mutableActiveOperation.value = ActiveBleOperation(kind, androidIdentifier, nowMillis())
            try {
                operation()
            } finally {
                mutableActiveOperation.value = null
            }
        }
}
