package app.tionlite.controller.device

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class DeviceRepositoryTest {
    @Test
    fun mappingsPersistAcrossDatastoreReopen() =
        runTest {
            val file = Files.createTempDirectory("tion-device-store").resolve("devices.preferences_pb").toFile()
            val scope1 = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            val firstStore = newStore(file, scope1)
            val firstRepository = DeviceRepository(DeviceStorage(firstStore)) { true }
            firstRepository.add("Kitchen", "aa:bb:cc:dd:ee:ff")
            scope1.cancel()

            val scope2 = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            try {
                val reopened = DeviceRepository(DeviceStorage(newStore(file, scope2))) { true }
                assertEquals(
                    listOf(SavedTionLiteDevice("Kitchen", "AA:BB:CC:DD:EE:FF")),
                    reopened.devices.first(),
                )
            } finally {
                scope2.cancel()
                file.parentFile?.deleteRecursively()
            }
        }

    @Test
    fun deviceOrderFallsBackToMappingOrderAndPersistsAcrossDatastoreReopen() =
        runTest {
            val file = Files.createTempDirectory("tion-device-order-store").resolve("devices.preferences_pb").toFile()
            val scope1 = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            val first = DeviceRepository(DeviceStorage(newStore(file, scope1))) { true }
            first.add("Kitchen", "aa:bb:cc:dd:ee:01")
            first.add("Bedroom", "aa:bb:cc:dd:ee:02")
            assertEquals(listOf("AA:BB:CC:DD:EE:01", "AA:BB:CC:DD:EE:02"), first.deviceOrder.first())
            first.reorderDevices(listOf("AA:BB:CC:DD:EE:02", "AA:BB:CC:DD:EE:01"))
            scope1.cancel()

            val scope2 = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            try {
                val reopened = DeviceRepository(DeviceStorage(newStore(file, scope2))) { true }
                assertEquals(listOf("AA:BB:CC:DD:EE:02", "AA:BB:CC:DD:EE:01"), reopened.deviceOrder.first())
                assertEquals(
                    listOf("AA:BB:CC:DD:EE:01", "AA:BB:CC:DD:EE:02"),
                    reopened.devices.first().map { it.bluetoothIdentifier },
                )
            } finally {
                scope2.cancel()
                file.parentFile?.deleteRecursively()
            }
        }

    @Test
    fun mappingMutationsKeepPresentationOrderConsistentWithoutChangingMappingOrder() =
        runTest {
            val repository = DeviceRepository(DeviceStorage(newStoreInTestScope(backgroundScope))) { true }
            repository.add("Kitchen", "aa:bb:cc:dd:ee:01")
            repository.add("Bedroom", "aa:bb:cc:dd:ee:02")
            repository.reorderDevices(listOf("AA:BB:CC:DD:EE:02", "AA:BB:CC:DD:EE:01"))

            repository.add("Office", "aa:bb:cc:dd:ee:03")
            repository.rename("aa:bb:cc:dd:ee:02", "Guest room")
            assertEquals(
                listOf("AA:BB:CC:DD:EE:02", "AA:BB:CC:DD:EE:01", "AA:BB:CC:DD:EE:03"),
                repository.deviceOrder.first(),
            )

            repository.remap("aa:bb:cc:dd:ee:01", "aa:bb:cc:dd:ee:04")
            assertEquals(
                listOf("AA:BB:CC:DD:EE:02", "AA:BB:CC:DD:EE:04", "AA:BB:CC:DD:EE:03"),
                repository.deviceOrder.first(),
            )
            repository.remove("aa:bb:cc:dd:ee:02")
            assertEquals(
                listOf("AA:BB:CC:DD:EE:04", "AA:BB:CC:DD:EE:03"),
                repository.deviceOrder.first(),
            )
            assertEquals(
                listOf("AA:BB:CC:DD:EE:04", "AA:BB:CC:DD:EE:03"),
                repository.devices.first().map { it.bluetoothIdentifier },
            )
        }

    @Test
    fun rejectsDuplicateIdentifierAndRequiresProbeBeforeAdding() =
        runTest {
            val store = newStoreInTestScope(backgroundScope)
            var probes = 0
            val repository =
                DeviceRepository(DeviceStorage(store)) {
                    probes++
                    true
                }
            repository.add("Hall", "aa:bb:cc:dd:ee:ff")

            try {
                repository.add("Spare", "AA:BB:CC:DD:EE:FF")
                throw AssertionError("expected duplicate mapping to be rejected")
            } catch (error: DeviceMappingException) {
                assertTrue(error.message!!.contains("already assigned"))
            }
            assertEquals(1, probes)
            assertEquals(1, repository.devices.first().size)
        }

    @Test
    fun remapRequiresSuccessfulProbeAndPreservesName() =
        runTest {
            val store = newStoreInTestScope(backgroundScope)
            var reachable = true
            var probes = 0
            val repository =
                DeviceRepository(DeviceStorage(store)) {
                    probes++
                    reachable
                }
            repository.add("Bedroom", "aa:bb:cc:dd:ee:01")

            reachable = false
            try {
                repository.remap("aa:bb:cc:dd:ee:01", "aa:bb:cc:dd:ee:02")
                throw AssertionError("expected remap to require a successful probe")
            } catch (error: DeviceMappingException) {
                assertTrue(error.message!!.contains("test failed"))
            }
            assertEquals(
                "AA:BB:CC:DD:EE:01",
                repository.devices
                    .first()
                    .single()
                    .bluetoothIdentifier,
            )

            reachable = true
            val remapped = repository.remap("aa:bb:cc:dd:ee:01", "aa:bb:cc:dd:ee:02")
            assertEquals("Bedroom", remapped.name)
            assertEquals("AA:BB:CC:DD:EE:02", remapped.bluetoothIdentifier)
            assertEquals(3, probes)
        }

    @Test
    fun rejectsFailedCommunicationTestWithoutSaving() =
        runTest {
            val repository = DeviceRepository(DeviceStorage(newStoreInTestScope(backgroundScope))) { false }
            try {
                repository.add("Office", "aa:bb:cc:dd:ee:ff")
                throw AssertionError("expected failed communication test")
            } catch (error: DeviceMappingException) {
                assertTrue(error.message!!.contains("test failed"))
            }
            assertTrue(repository.devices.first().isEmpty())
        }

    @Test
    fun renameAndRemoveOnlyAffectLocalMappings() =
        runTest {
            val repository = DeviceRepository(DeviceStorage(newStoreInTestScope(backgroundScope))) { true }
            repository.add(" Office ", "aa:bb:cc:dd:ee:ff")
            assertEquals("Work", repository.rename("AA:BB:CC:DD:EE:FF", " Work ").name)
            repository.remove("aa:bb:cc:dd:ee:ff")
            assertFalse(repository.devices.first().any { it.name == "Work" })
        }

    private fun newStore(
        file: java.io.File,
        scope: CoroutineScope,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })

    private fun newStoreInTestScope(scope: CoroutineScope): DataStore<Preferences> {
        val file = Files.createTempDirectory("tion-device-store-test").resolve("devices.preferences_pb").toFile()
        return PreferenceDataStoreFactory.create(
            scope = CoroutineScope(scope.coroutineContext + Dispatchers.IO),
            produceFile = { file },
        )
    }
}
