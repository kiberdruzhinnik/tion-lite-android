package app.tionlite.controller.device

import app.tionlite.controller.protocol.TionLiteSettingChanges
import app.tionlite.controller.protocol.TionLiteStatus
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TionLiteGroupControllerTest {
    private val savedDevices =
        listOf(
            SavedTionLiteDevice("Kitchen", "AA:BB:CC:00:00:01"),
            SavedTionLiteDevice("Bedroom", "AA:BB:CC:00:00:02"),
            SavedTionLiteDevice("Office", "AA:BB:CC:00:00:03"),
        )

    @Test
    fun failureOnOneDeviceDoesNotStopLaterDevices() =
        runTest {
            val operations = FakeOperations(failIdentifier = savedDevices[1].bluetoothIdentifier)
            val controller = TionLiteGroupController(flowOf(savedDevices), operations)

            val result = controller.refreshAll()

            assertEquals(savedDevices.map { it.bluetoothIdentifier }, operations.visited)
            assertEquals(2, result.succeededCount)
            assertEquals(1, result.failedCount)
            assertFalse(result.allSucceeded)
            assertTrue(result.devices[0].succeeded)
            assertFalse(result.devices[1].succeeded)
            assertTrue(result.devices[2].succeeded)
        }

    @Test
    fun groupSettingIsPassedToEachDeviceInOrder() =
        runTest {
            val operations = FakeOperations()
            val changes = TionLiteSettingChanges(heaterEnabled = false, targetSupplyAirTemperatureC = 18)
            val controller = TionLiteGroupController(flowOf(savedDevices), operations)

            val result = controller.applyToAll(changes)

            assertEquals(savedDevices.map { it.bluetoothIdentifier }, operations.visited)
            assertEquals(listOf(changes, changes, changes), operations.appliedChanges)
            assertEquals(3, result.succeededCount)
        }

    private class FakeOperations(
        private val failIdentifier: String? = null,
    ) : TionLiteDeviceOperations {
        val visited = mutableListOf<String>()
        val appliedChanges = mutableListOf<TionLiteSettingChanges>()

        override suspend fun refresh(androidIdentifier: String): TionLiteStatus {
            visited += androidIdentifier
            if (androidIdentifier == failIdentifier) throw TionLiteUnavailable("test device unavailable")
            return status()
        }

        override suspend fun set(
            androidIdentifier: String,
            changes: TionLiteSettingChanges,
        ): TionLiteStatus {
            visited += androidIdentifier
            appliedChanges += changes
            if (androidIdentifier == failIdentifier) throw TionLiteUnavailable("test device unavailable")
            return status()
        }

        private fun status() =
            TionLiteStatus(
                power = false,
                sound = false,
                light = false,
                filterReplacementRequired = false,
                co2AutoControl = false,
                heaterEnabled = false,
                heaterPresent = true,
                modeCode = 0,
                targetSupplyAirTemperatureC = 18,
                fanSpeed = 0,
                intakeAirTemperatureC = 10,
                outletAirTemperatureC = 10,
                electronicsTemperatureC = 25,
                electronicsOperatingSeconds = 0,
                filterCounterSeconds = 0,
                deviceOperatingSeconds = 0,
                rawDeviceErrorField = 0,
            )
    }
}
