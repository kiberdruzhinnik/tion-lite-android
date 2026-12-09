package app.tionlite.controller.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performClick
import app.tionlite.controller.device.SavedTionLiteDevice
import app.tionlite.controller.device.TionLiteDeviceResult
import app.tionlite.controller.device.TionLiteGroupResult
import app.tionlite.controller.device.TionLiteUnavailable
import app.tionlite.controller.protocol.TionLiteSettingChanges
import app.tionlite.controller.protocol.TionLiteStatus
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density

class DashboardScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun followsBothSystemThemes() {
        val lightBackground = mutableStateOf(Color.Unspecified)
        compose.setContent {
            TionLiteTheme(darkTheme = false) {
                val background = MaterialTheme.colorScheme.background
                SideEffect { lightBackground.value = background }
            }
        }
        compose.runOnIdle { }
        val light = lightBackground.value

        compose.setContent {
            TionLiteTheme(darkTheme = true) {
                val background = MaterialTheme.colorScheme.background
                SideEffect { lightBackground.value = background }
            }
        }
        compose.runOnIdle { }
        assertNotEquals(light, lightBackground.value)
    }

    @Test
    fun fanSpeedRowsHaveVisibleVerticalSpacing() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:16")
        show(
            TionLiteDashboardState(
                devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH)),
            ),
        )

        val firstRow = compose.onNodeWithTag("fan-speed-row-0").fetchSemanticsNode().boundsInRoot
        val secondRow = compose.onNodeWithTag("fan-speed-row-1").fetchSemanticsNode().boundsInRoot

        assertTrue("fan-speed rows should have a visible gap", secondRow.top > firstRow.bottom)
    }

    @Test
    fun dashboardShowsBluetoothOperationProgress() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:02")
        show(
            TionLiteDashboardState(
                activeBleOperation = app.tionlite.controller.ble.ActiveBleOperation(
                    app.tionlite.controller.ble.BleOperationKind.CONTROL,
                    device.bluetoothIdentifier,
                    123L,
                ),
                devices = listOf(DeviceDashboardState(device, action = DeviceAction.APPLYING)),
            ),
        )

        compose.onNodeWithText("Applying and verifying setting…").assertIsDisplayed()
        compose.onNodeWithText("Applying setting; waiting for verification…").assertIsDisplayed()
    }

    @Test
    fun emptyDashboardExplainsHowToAddDevices() {
        show(TionLiteDashboardState())

        compose.onNodeWithText("No breezers saved").assertIsDisplayed()
        compose.onNodeWithText("Open device settings").assertIsDisplayed()
    }

    @Test
    fun dashboardShowsLoadingStaleUnavailableAndVerifiedStates() {
        val device = SavedTionLiteDevice("Hall", "AA:BB:CC:DD:EE:01")
        show(
            TionLiteDashboardState(
                devices = listOf(DeviceDashboardState(device, freshness = DeviceFreshness.LOADING)),
            ),
        )

        compose.onNodeWithText("Reading device status…").assertIsDisplayed()
    }

    @Test
    fun dashboardShowsStaleAndUnavailableStates() {
        val stale = SavedTionLiteDevice("Stale", "AA:BB:CC:DD:EE:11")
        val unavailable = SavedTionLiteDevice("Unavailable", "AA:BB:CC:DD:EE:12")
        show(
            TionLiteDashboardState(
                devices = listOf(
                    DeviceDashboardState(stale, sampleStatus(), DeviceFreshness.STALE),
                    DeviceDashboardState(unavailable, freshness = DeviceFreshness.UNAVAILABLE, errorMessage = "No response"),
                ),
            ),
        )

        compose.onNodeWithText("Stale").assertIsDisplayed()
        compose.onNodeWithText("Tion Lite · Last reading may be stale").assertIsDisplayed()
    }

    @Test
    fun dashboardShowsUnavailableError() {
        val device = SavedTionLiteDevice("Unavailable", "AA:BB:CC:DD:EE:12")
        show(
            TionLiteDashboardState(
                devices = listOf(DeviceDashboardState(device, freshness = DeviceFreshness.UNAVAILABLE, errorMessage = "Device did not respond")),
            ),
        )

        compose.onNodeWithText("Device did not respond").assertIsDisplayed()
    }

    @Test
    fun individualPowerControlsReflectConfirmedOffState() {
        val device = SavedTionLiteDevice("Powered off", "AA:BB:CC:DD:EE:14")
        show(
            TionLiteDashboardState(
                devices = listOf(DeviceDashboardState(device, confirmedStatus = sampleStatus(power = false), freshness = DeviceFreshness.FRESH)),
            ),
        )

        compose.onNodeWithTag("power-on-${device.bluetoothIdentifier}").assertIsNotSelected()
        compose.onNodeWithTag("power-off-${device.bluetoothIdentifier}").assertIsSelected()
    }

    @Test
    fun individualPowerControlsReflectConfirmedOnState() {
        val device = SavedTionLiteDevice("Powered on", "AA:BB:CC:DD:EE:15")
        show(
            TionLiteDashboardState(
                devices = listOf(DeviceDashboardState(device, confirmedStatus = sampleStatus(power = true), freshness = DeviceFreshness.FRESH)),
            ),
        )

        compose.onNodeWithTag("power-on-${device.bluetoothIdentifier}").assertIsSelected()
        compose.onNodeWithTag("power-off-${device.bluetoothIdentifier}").assertIsNotSelected()
    }

    @Test
    fun heaterAndPowerControlsShowIconsAndAccessibleLabels() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:17")
        show(
            TionLiteDashboardState(
                devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH)),
            ),
        )

        compose.onNodeWithText("Heater").assertIsDisplayed()
        compose.onNodeWithText("Power").assertIsDisplayed()
        compose.onNodeWithTag("control-icon-Heater").assertIsDisplayed()
        compose.onNodeWithTag("control-icon-Power").assertIsDisplayed()
        compose.onNodeWithContentDescription("Heater").assertIsDisplayed()
        compose.onNodeWithContentDescription("Power").assertIsDisplayed()
    }

    @Test
    fun homeRefreshButtonInvokesGroupCallback() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:18")
        var refreshedAll = false
        compose.setContent {
            TionLiteTheme {
                DashboardScreen(
                    state = TionLiteDashboardState(
                        devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH)),
                    ),
                    onRefreshAll = { refreshedAll = true },
                    onSetAll = {},
                    onOpenSettings = {},
                )
            }
        }
        compose.onNodeWithTag("refresh-all").assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(refreshedAll) }
    }

    @Test
    fun dashboardControlsStayVisibleAtCompactWidthAndLargeText() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:20")
        val darkTheme = mutableStateOf(true)
        compose.setContent {
            TionLiteTheme(darkTheme = darkTheme.value) {
                val largeTextDensity = Density(LocalDensity.current.density, fontScale = 1.3f)
                CompositionLocalProvider(LocalDensity provides largeTextDensity) {
                    Box(Modifier.width(320.dp).height(640.dp)) {
                        DashboardScreen(
                            state = TionLiteDashboardState(
                                devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH)),
                            ),
                            onRefreshAll = {},
                            onSetAll = {},
                            onOpenSettings = {},
                        )
                    }
                }
            }
        }

        compose.onNodeWithTag("refresh-all").assertIsDisplayed()
        compose.onNodeWithTag("fan-speed-row-0").assertIsDisplayed()
        compose.onNodeWithTag("fan-speed-row-1").assertIsDisplayed()
        compose.onNodeWithText("Heater").assertIsDisplayed()
        compose.onNodeWithText("Power").assertIsDisplayed()
        compose.runOnIdle { darkTheme.value = false }
        compose.onNodeWithTag("refresh-all").assertIsDisplayed()
        compose.onNodeWithTag("fan-speed-row-1").assertIsDisplayed()
        compose.onNodeWithText("Heater").assertIsDisplayed()
        compose.onNodeWithText("Power").assertIsDisplayed()
    }

    @Test
    fun deviceControlsStayReachableAtCompactWidthAndLargeText() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:21")
        val darkTheme = mutableStateOf(true)
        compose.setContent {
            TionLiteTheme(darkTheme = darkTheme.value) {
                val largeTextDensity = Density(LocalDensity.current.density, fontScale = 1.3f)
                CompositionLocalProvider(LocalDensity provides largeTextDensity) {
                    Box(Modifier.width(320.dp).height(640.dp)) {
                        DevicesScreen(
                            state = TionLiteDashboardState(
                                devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH)),
                            ),
                            onRefresh = {},
                            onSet = { _, _ -> },
                            onOpenSettings = {},
                        )
                    }
                }
            }
        }

        compose.onNodeWithTag("refresh-${device.bluetoothIdentifier}").assertIsDisplayed()
        compose.onNodeWithTag("fan-speed-row-0").assertIsDisplayed()
        compose.onNodeWithTag("fan-speed-row-1").assertIsDisplayed()
        compose.onNodeWithTag("devices-list").performScrollToNode(hasText("Heater"))
        compose.onNodeWithText("Heater").assertIsDisplayed()
        compose.onNodeWithText("Power").assertIsDisplayed()
        compose.runOnIdle { darkTheme.value = false }
        compose.onNodeWithTag("devices-list").performScrollToNode(hasText("Heater"))
        compose.onNodeWithText("Heater").assertIsDisplayed()
        compose.onNodeWithText("Power").assertIsDisplayed()
    }

    @Test
    fun deviceRefreshButtonInvokesDeviceCallback() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:19")
        var refreshedIdentifier: String? = null
        compose.setContent {
            TionLiteTheme {
                DevicesScreen(
                    state = TionLiteDashboardState(
                        devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH)),
                    ),
                    onRefresh = { refreshedIdentifier = it },
                    onSet = { _, _ -> },
                    onOpenSettings = {},
                )
            }
        }
        compose.onNodeWithTag("refresh-${device.bluetoothIdentifier}").assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(refreshedIdentifier == device.bluetoothIdentifier) }
    }

    @Test
    fun dashboardShowsVerifiedTelemetryWithAccurateLabels() {
        val device = SavedTionLiteDevice("Verified", "AA:BB:CC:DD:EE:13")
        show(
            TionLiteDashboardState(
                devices = listOf(
                    DeviceDashboardState(
                        device,
                        sampleStatus(),
                        DeviceFreshness.FRESH,
                        lastSuccessfulRefreshMillis = 1_800_000_000_000,
                    ),
                ),
            ),
        )

        compose.onNodeWithTag("dashboard-list").performScrollToNode(hasText("Device response field 7 (meaning unverified)"))
        compose.onNodeWithText("Confirmed state · Power On · Fan 4/6").assertIsDisplayed()
        compose.onNodeWithText("Target supply-air temperature 20 °C").assertIsDisplayed()
        compose.onNodeWithText("Device response field 7 (meaning unverified)").assertIsDisplayed()
    }

    @Test
    fun pendingSettingShowsOldConfirmedStateUntilVerification() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:02")
        show(
            TionLiteDashboardState(
                devices = listOf(
                    DeviceDashboardState(
                        savedDevice = device,
                        confirmedStatus = sampleStatus(light = true),
                        freshness = DeviceFreshness.STALE,
                        action = DeviceAction.APPLYING,
                        pendingChanges = TionLiteSettingChanges(light = false),
                    ),
                ),
            ),
        )

        compose.onNodeWithText("Applying setting; waiting for verification…").assertIsDisplayed()
        compose.onNodeWithText("Confirmed state · Power On · Fan 4/6").assertIsDisplayed()
        compose.onNodeWithText("Last reading may be stale").assertIsDisplayed()
    }

    @Test
    fun groupOperationDisplaysAggregateAndPerDeviceOutcomes() {
        val first = SavedTionLiteDevice("Kitchen", "AA:BB:CC:DD:EE:03")
        val second = SavedTionLiteDevice("Bedroom", "AA:BB:CC:DD:EE:04")
        show(
            TionLiteDashboardState(
                devices = listOf(DeviceDashboardState(first), DeviceDashboardState(second)),
                groupResult = TionLiteGroupResult(
                    "Refresh all",
                    listOf(
                        TionLiteDeviceResult(first, sampleStatus()),
                        TionLiteDeviceResult(second, failure = TionLiteUnavailable("busy")),
                    ),
                ),
            ),
        )

        compose.onNodeWithTag("dashboard-list").performScrollToNode(hasText("Refresh all: 1 succeeded, 1 failed"))
        compose.onNodeWithText("Refresh all: 1 succeeded, 1 failed").assertIsDisplayed()
        compose.onNodeWithText("Bedroom: busy").assertIsDisplayed()
    }

    private fun show(state: TionLiteDashboardState) = compose.setContent {
        TionLiteTheme {
            DashboardScreen(
                state = state,
                onRefreshAll = {},
                onSetAll = {},
                onOpenSettings = {},
            )
        }
    }

    private fun sampleStatus(light: Boolean = false, power: Boolean = true) = TionLiteStatus(
        power = power,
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
}
