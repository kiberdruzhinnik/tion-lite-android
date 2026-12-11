package app.tionlite.controller.ble

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TionLiteGattOperationTest {
    @Test
    fun closesAfterSuccessfulOperation() =
        runTest {
            val fake = FakeGattClient()

            val result = withTionLiteGattSession(fake, timeoutMillis = 100) { "done" }

            assertEquals("done", result)
            assertEquals("close", fake.events.last())
        }

    @Test
    fun closesAfterOperationException() =
        runTest {
            val fake = FakeGattClient()
            try {
                withTionLiteGattSession<Unit>(fake, timeoutMillis = 100) {
                    throw IllegalStateException("operation failed")
                }
            } catch (error: IllegalStateException) {
                assertEquals("operation failed", error.message)
            }
            assertEquals("close", fake.events.last())
        }

    @Test
    fun closesAfterDeadlineTimeout() =
        runTest {
            val fake = FakeGattClient()
            try {
                withTionLiteGattSession<Unit>(fake, timeoutMillis = 50) { delay(100) }
            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                // expected
            }
            assertEquals("close", fake.events.last())
        }

    @Test
    fun closesAfterCallerCancellation() =
        runTest {
            val fake = FakeGattClient()
            val enteredOperation = CompletableDeferred<Unit>()
            val job =
                async {
                    withTionLiteGattSession<Unit>(fake, timeoutMillis = 10_000) {
                        enteredOperation.complete(Unit)
                        kotlinx.coroutines.awaitCancellation()
                    }
                }
            enteredOperation.await()
            job.cancelAndJoin()

            assertEquals("close", fake.events.last())
        }

    @Test
    fun closeFailureDoesNotHideOperationFailure() =
        runTest {
            val fake = FakeGattClient(closeFailure = IllegalArgumentException("close failed"))
            try {
                withTionLiteGattSession<Unit>(fake, timeoutMillis = 100) {
                    throw IllegalStateException("primary failure")
                }
            } catch (error: IllegalStateException) {
                assertEquals("primary failure", error.message)
                assertTrue(
                    error.suppressed
                        .single()
                        .message!!
                        .contains("close failed"),
                )
            }
        }

    private class FakeGattClient(
        private val closeFailure: Throwable? = null,
    ) : TionLiteGattClient {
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
            events += "write"
        }

        override suspend fun close() {
            events += "close"
            closeFailure?.let { throw it }
        }
    }
}
