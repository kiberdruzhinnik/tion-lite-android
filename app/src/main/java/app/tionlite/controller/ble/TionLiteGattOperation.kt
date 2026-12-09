package app.tionlite.controller.ble

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/** Opens a short-lived GATT session and guarantees cleanup even when the caller is cancelled. */
suspend fun <T> withTionLiteGattSession(
    client: TionLiteGattClient,
    timeoutMillis: Long,
    operation: suspend TionLiteGattSession.() -> T,
): T {
    require(timeoutMillis > 0) { "operation timeout must be positive" }
    val session = TionLiteGattSession(client)
    var operationFailure: Throwable? = null
    try {
        return withTimeout(timeoutMillis) {
            session.open()
            session.operation()
        }
    } catch (error: Throwable) {
        operationFailure = error
        throw error
    } finally {
        withContext(NonCancellable) {
            try {
                session.close()
            } catch (closeFailure: Throwable) {
                val primaryFailure = operationFailure
                if (primaryFailure != null) primaryFailure.addSuppressed(closeFailure) else throw closeFailure
            }
        }
    }
}
