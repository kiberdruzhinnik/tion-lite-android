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
    val operationResult =
        runCatching {
            withTimeout(timeoutMillis) {
                session.open()
                session.operation()
            }
        }
    val closeFailure =
        runCatching {
            withContext(NonCancellable) { session.close() }
        }.exceptionOrNull()
    val operationFailure = operationResult.exceptionOrNull()
    if (operationFailure != null) {
        closeFailure?.let(operationFailure::addSuppressed)
        throw operationFailure
    }
    closeFailure?.let { throw it }
    return operationResult.getOrThrow()
}
