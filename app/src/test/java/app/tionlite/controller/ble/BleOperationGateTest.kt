package app.tionlite.controller.ble

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BleOperationGateTest {
    @Test
    fun overlappingScanAndControlOperationsRunOneAtATime() =
        runTest {
            val gate = BleOperationGate(nowMillis = { 1234L })
            val firstEntered = CompletableDeferred<Unit>()
            val releaseFirst = CompletableDeferred<Unit>()
            val secondEntered = CompletableDeferred<Unit>()
            var active = 0
            var maximumActive = 0

            val first =
                async {
                    gate.runExclusive(BleOperationKind.CONTROL, "device-1") {
                        active++
                        maximumActive = maxOf(maximumActive, active)
                        firstEntered.complete(Unit)
                        releaseFirst.await()
                        active--
                    }
                }
            firstEntered.await()
            assertEquals(BleOperationKind.CONTROL, gate.activeOperation.value?.kind)
            assertEquals("device-1", gate.activeOperation.value?.androidIdentifier)
            assertEquals(1234L, gate.activeOperation.value?.startedAtMillis)

            val second =
                async {
                    gate.runExclusive(BleOperationKind.SCAN) {
                        active++
                        maximumActive = maxOf(maximumActive, active)
                        secondEntered.complete(Unit)
                        active--
                    }
                }
            assertFalse(secondEntered.isCompleted)

            releaseFirst.complete(Unit)
            first.await()
            second.await()

            assertTrue(secondEntered.isCompleted)
            assertEquals(1, maximumActive)
            assertNull(gate.activeOperation.value)
        }

    @Test
    fun operationStateClearsAfterFailureAndCancellation() =
        runTest {
            val gate = BleOperationGate()
            try {
                gate.runExclusive(BleOperationKind.REFRESH) { throw IllegalStateException("failed") }
            } catch (_: IllegalStateException) {
                // expected
            }
            assertNull(gate.activeOperation.value)

            val entered = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            val job =
                async {
                    gate.runExclusive(BleOperationKind.CONTROL) {
                        entered.complete(Unit)
                        release.await()
                    }
                }
            entered.await()
            job.cancel()
            job.join()
            assertNull(gate.activeOperation.value)
        }
}
