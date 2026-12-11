package app.tionlite.controller.ui

import app.tionlite.controller.ble.BleOperationGate
import app.tionlite.controller.device.SavedDeviceSource
import app.tionlite.controller.device.SavedTionLiteDevice
import app.tionlite.controller.device.TionLiteDeviceOperations
import app.tionlite.controller.device.TionLiteGroupController
import app.tionlite.controller.protocol.TionLiteSettingChanges
import app.tionlite.controller.protocol.TionLiteStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class TionLiteViewModelTest {
    @get:Rule val mainDispatcher = MainDispatcherRule()

    @Test
    fun pendingSettingDoesNotReplaceConfirmedStateUntilVerified() =
        runTest {
            val device = SavedTionLiteDevice("Kitchen", "AA:BB:CC:DD:EE:FF")
            val initial = status(light = true)
            val verified = status(light = false)
            val operations = FakeOperations(initial, verified)
            val source =
                object : SavedDeviceSource {
                    override val devices: Flow<List<SavedTionLiteDevice>> = flowOf(listOf(device))
                }
            val groupController = TionLiteGroupController(source.devices, operations)
            val viewModel = TionLiteViewModel(source, operations, groupController, BleOperationGate(), nowMillis = { 777L })

            viewModel.refreshDevice(device.bluetoothIdentifier).join()
            val beforeChange =
                viewModel.state.value.devices
                    .single()
            assertEquals(initial, beforeChange.confirmedStatus)
            assertEquals(DeviceFreshness.FRESH, beforeChange.freshness)

            val settingJob =
                viewModel.setDevice(
                    device.bluetoothIdentifier,
                    TionLiteSettingChanges(light = false),
                )
            operations.setEntered.await()
            val pending =
                viewModel.state.value.devices
                    .single()
            assertEquals(initial, pending.confirmedStatus)
            assertEquals(DeviceFreshness.STALE, pending.freshness)
            assertEquals(DeviceAction.APPLYING, pending.action)
            assertEquals(TionLiteSettingChanges(light = false), pending.pendingChanges)
            assertNull(viewModel.state.value.groupResult)

            operations.releaseSet.complete(Unit)
            settingJob.join()
            val confirmed =
                viewModel.state.value.devices
                    .single()
            assertEquals(verified, confirmed.confirmedStatus)
            assertEquals(DeviceFreshness.FRESH, confirmed.freshness)
            assertEquals(DeviceAction.IDLE, confirmed.action)
            assertNull(confirmed.pendingChanges)
            assertEquals(777L, confirmed.lastSuccessfulRefreshMillis)
            assertFalse(confirmed.confirmedStatus!!.light)
        }

    private class FakeOperations(
        private val initial: TionLiteStatus,
        private val verified: TionLiteStatus,
    ) : TionLiteDeviceOperations {
        val setEntered = CompletableDeferred<Unit>()
        val releaseSet = CompletableDeferred<Unit>()

        override suspend fun refresh(androidIdentifier: String): TionLiteStatus = initial

        override suspend fun set(
            androidIdentifier: String,
            changes: TionLiteSettingChanges,
        ): TionLiteStatus {
            setEntered.complete(Unit)
            releaseSet.await()
            return verified
        }
    }

    private fun status(light: Boolean) =
        TionLiteStatus(
            power = true,
            sound = true,
            light = light,
            filterReplacementRequired = false,
            co2AutoControl = false,
            heaterEnabled = true,
            heaterPresent = true,
            modeCode = 1,
            targetSupplyAirTemperatureC = 20,
            fanSpeed = 4,
            intakeAirTemperatureC = -2,
            outletAirTemperatureC = 16,
            electronicsTemperatureC = 42,
            electronicsOperatingSeconds = 864000,
            filterCounterSeconds = 2592000,
            deviceOperatingSeconds = 43200000,
            rawDeviceErrorField = 7,
        )

    class MainDispatcherRule : TestWatcher() {
        override fun starting(description: Description) {
            Dispatchers.setMain(UnconfinedTestDispatcher())
        }

        override fun finished(description: Description) {
            Dispatchers.resetMain()
        }
    }
}
