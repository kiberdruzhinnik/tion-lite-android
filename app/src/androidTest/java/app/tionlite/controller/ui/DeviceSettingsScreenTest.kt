package app.tionlite.controller.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import app.tionlite.controller.ble.DiscoveredTionLiteDevice
import app.tionlite.controller.device.SavedTionLiteDevice
import org.junit.Rule
import org.junit.Test

class DeviceSettingsScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun permissionDenialExplainsWhyScanningIsUnavailable() {
        show(state = DeviceSettingsState(permissionDenied = true, errorMessage = "Bluetooth permission is required"))

        compose.onNodeWithText("Bluetooth permission needed").assertIsDisplayed()
        compose.onNodeWithText("Allow Nearby devices and Location while scanning. Android and EMUI may require both for BLE discovery.").assertIsDisplayed()
        compose.onNodeWithText("Open app permission settings").assertIsDisplayed()
    }

    @Test
    fun noScanResultsOfferAnotherScan() {
        show(state = DeviceSettingsState(hasScanned = true, message = "No compatible Tion Lite devices found"))

        compose.onNodeWithText("No compatible Tion Lite devices found. Try scanning again.").assertIsDisplayed()
        compose.onNodeWithText("Android returned no nearby BLE advertisements. Check that Location is enabled in phone settings, close other BLE apps, and scan again.").assertIsDisplayed()
        compose.onNodeWithText("Scan for breezers").assertIsDisplayed()
    }

    @Test
    fun noMatchShowsNearbyBluetoothDiagnostics() {
        show(
            state = DeviceSettingsState(
                hasScanned = true,
                nearbyBluetoothDevices = listOf(DiscoveredTionLiteDevice("Unknown BLE device", "AA:BB:CC:DD:EE:01", -52, isCompatible = false)),
            ),
        )

        compose.onNodeWithText("Other nearby devices reported by Android").assertIsDisplayed()
        compose.onNodeWithText("Unknown BLE device · AA:BB:CC:DD:EE:01 · RSSI -52 dBm").assertIsDisplayed()
    }

    @Test
    fun communicationTestFailureIsShownAndDoesNotAddMapping() {
        show(
            state = DeviceSettingsState(
                hasScanned = true,
                discoveredDevices = listOf(DiscoveredTionLiteDevice("BR Lite", "AA:BB:CC:DD:EE:55", -48)),
                errorMessage = "Tion Lite status communication test failed",
            ),
        )

        compose.onNodeWithText("Tion Lite status communication test failed").assertIsDisplayed()
        compose.onNodeWithText("BR Lite").assertIsDisplayed()
        compose.onNodeWithText("Test and add").assertIsDisplayed()
    }

    @Test
    fun successfulMappingAppearsWithCustomNameAndAndroidIdentifier() {
        show(
            savedDevices = listOf(SavedTionLiteDevice("Kitchen", "AA:BB:CC:DD:EE:55")),
            state = DeviceSettingsState(message = "Device saved after a successful communication test"),
        )

        compose.onNodeWithText("Device saved after a successful communication test").assertIsDisplayed()
        compose.onNodeWithText("Kitchen · Tion Lite").assertIsDisplayed()
        compose.onNodeWithText("AA:BB:CC:DD:EE:55").assertIsDisplayed()
    }

    private fun show(
        savedDevices: List<SavedTionLiteDevice> = emptyList(),
        state: DeviceSettingsState = DeviceSettingsState(),
    ) = compose.setContent {
        MaterialTheme {
            DeviceSettingsScreen(
                savedDevices = savedDevices,
                state = state,
                onScan = {},
                onPermissionDenied = {},
                onAdd = { _, _ -> },
                onRename = { _, _ -> },
                onRemap = { _, _ -> },
                onRemove = {},
                onNavigateBack = {},
            )
        }
    }
}
