package app.tionlite.controller

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.tionlite.controller.ble.DiscoveredTionLiteDevice
import app.tionlite.controller.device.SavedTionLiteDevice
import app.tionlite.controller.ui.DashboardScreen
import app.tionlite.controller.ui.DeviceDashboardState
import app.tionlite.controller.ui.DeviceSettingsScreen
import app.tionlite.controller.ui.DeviceSettingsState
import app.tionlite.controller.ui.DevicesScreen
import app.tionlite.controller.ui.TionLiteDashboardState
import app.tionlite.controller.ui.TionLiteTheme
import org.junit.Rule
import org.junit.Test

class MainNavigationTest {
    @get:Rule val compose = createComposeRule()

    private val savedDevice = SavedTionLiteDevice("Br Lite", "AA:BB:CC:DD:EE:01")

    @Test
    fun homeAndDevicesRemainSelectableDuringMappingOnActualScreens() {
        val settings =
            mutableStateOf(
                DeviceSettingsState(
                    discoveredDevices = listOf(DiscoveredTionLiteDevice("Br Lite", savedDevice.bluetoothIdentifier, -40)),
                    workingIdentifier = savedDevice.bluetoothIdentifier,
                ),
            )
        show(settings)

        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Testing…").assertIsDisplayed()

        compose.onNodeWithTag("navigation-item-home").performClick()
        compose.onNodeWithTag("group-controls").assertIsDisplayed()
        compose.onNodeWithTag("navigation-item-home").assertIsSelected()

        compose.onNodeWithTag("navigation-item-devices").performClick()
        compose.onNodeWithTag("device-${savedDevice.bluetoothIdentifier}").assertIsDisplayed()
        compose.onNodeWithTag("navigation-item-devices").assertIsSelected()
    }

    @Test
    fun homeAndDevicesRemainSelectableAfterPairingOnActualScreens() {
        val settings =
            mutableStateOf(
                DeviceSettingsState(
                    discoveredDevices = listOf(DiscoveredTionLiteDevice("Br Lite", savedDevice.bluetoothIdentifier, -40)),
                    message = "Device saved after a successful communication test",
                ),
            )
        show(settings)

        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Device saved after a successful communication test").assertIsDisplayed()

        compose.onNodeWithTag("navigation-item-home").performClick()
        compose.onNodeWithTag("group-controls").assertIsDisplayed()
        compose.onNodeWithTag("navigation-item-home").assertIsSelected()

        compose.onNodeWithTag("navigation-item-devices").performClick()
        compose.onNodeWithTag("device-${savedDevice.bluetoothIdentifier}").assertIsDisplayed()
        compose.onNodeWithTag("navigation-item-devices").assertIsSelected()
    }

    private fun show(settings: androidx.compose.runtime.MutableState<DeviceSettingsState>) {
        compose.setContent {
            TionLiteTheme {
                val dashboard = TionLiteDashboardState(devices = listOf(DeviceDashboardState(savedDevice)))
                MainNavigation(
                    homeContent = {
                        DashboardScreen(dashboard, onRefreshAll = {}, onSetAll = {}, onOpenSettings = {})
                    },
                    devicesContent = {
                        DevicesScreen(dashboard, onRefresh = { }, onSet = { _, _ -> }, onOpenSettings = {})
                    },
                    settingsContent = {
                        DeviceSettingsScreen(
                            savedDevices = listOf(savedDevice),
                            state = settings.value,
                            onScan = {},
                            onPermissionDenied = {},
                            onAdd = { _, _ -> },
                            onRename = { _, _ -> },
                            onRemap = { _, _ -> },
                            onRemove = {},
                        )
                    },
                )
            }
        }
    }
}
