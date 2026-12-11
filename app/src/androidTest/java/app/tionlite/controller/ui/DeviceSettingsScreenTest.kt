package app.tionlite.controller.ui

import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.tionlite.controller.ble.DiscoveredTionLiteDevice
import app.tionlite.controller.device.SavedTionLiteDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        compose
            .onNodeWithText(
                "Android returned no nearby BLE advertisements. Check that Location is enabled in phone settings, close other BLE apps, and scan again.",
            ).assertIsDisplayed()
        compose.onNodeWithText("Scan").assertIsDisplayed()
    }

    @Test
    fun noMatchShowsNearbyBluetoothDiagnostics() {
        show(
            state =
                DeviceSettingsState(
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
            state =
                DeviceSettingsState(
                    hasScanned = true,
                    discoveredDevices = listOf(DiscoveredTionLiteDevice("BR Lite", "AA:BB:CC:DD:EE:55", -48)),
                    errorMessage = "Tion Lite status communication test failed",
                ),
        )

        compose.onNodeWithText("Tion Lite status communication test failed").assertIsDisplayed()
        compose.onNodeWithTag("discovered-device-name-AA:BB:CC:DD:EE:55").assertIsDisplayed()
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

    @Test
    fun scanAndSavedDeviceShowIconsWithReadableLabels() {
        val identifier = "AA:BB:CC:DD:EE:56"
        show(savedDevices = listOf(SavedTionLiteDevice("Kitchen", identifier)))

        compose.onNodeWithText("Nearby devices").assertIsDisplayed()
        compose.onNodeWithText("Scan").assertIsDisplayed()
        compose.onNodeWithTag("scan-icon", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Kitchen · Tion Lite").assertIsDisplayed()
        compose.onNodeWithText(identifier).assertIsDisplayed()
        compose.onNodeWithTag("saved-device-icon-$identifier").assertIsDisplayed()
    }

    @Test
    fun settingsPullToRefreshStartsScanWithGrantedPermissions() {
        val settingsState = mutableStateOf(DeviceSettingsState())
        compose.setContent {
            val appContext = LocalContext.current
            val grantedContext =
                object : ContextWrapper(appContext) {
                    override fun checkSelfPermission(permission: String): Int = PackageManager.PERMISSION_GRANTED
                }
            androidx.compose.runtime.CompositionLocalProvider(LocalContext provides grantedContext) {
                MaterialTheme {
                    DeviceSettingsScreen(
                        savedDevices = emptyList(),
                        state = settingsState.value,
                        onScan = { settingsState.value = settingsState.value.copy(scanning = true) },
                        onPermissionDenied = {},
                        onAdd = { _, _ -> },
                        onRename = { _, _ -> },
                        onRemap = { _, _ -> },
                        onRemove = {},
                    )
                }
            }
        }

        val idleButtonBounds = compose.onNodeWithTag("scan-button").fetchSemanticsNode().boundsInRoot

        compose.onNodeWithTag("settings-pull-refresh").performTouchInput { swipeDown() }
        compose.runOnIdle { assertTrue("Settings pull should start a scan", settingsState.value.scanning) }
        compose.onNodeWithText("Scanning…").assertIsDisplayed()
        compose.onNodeWithTag("scan-icon", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("scan-progress-indicator").assertDoesNotExist()
        compose.onNodeWithTag("settings-pull-refresh-indicator").assertIsDisplayed()
        val pullScanningButtonBounds = compose.onNodeWithTag("scan-button").fetchSemanticsNode().boundsInRoot
        assertEquals("Pull scanning button width should remain stable", idleButtonBounds.width, pullScanningButtonBounds.width, 0f)
        assertEquals("Pull scanning button height should remain stable", idleButtonBounds.height, pullScanningButtonBounds.height, 0f)

        compose.runOnIdle { settingsState.value = settingsState.value.copy(scanning = false) }
        compose.onNodeWithTag("settings-pull-refresh-indicator").assertDoesNotExist()
    }

    @Test
    fun scanButtonDoesNotAnimatePullToRefreshIndicator() {
        val settingsState = mutableStateOf(DeviceSettingsState())
        compose.setContent {
            val appContext = LocalContext.current
            val grantedContext =
                object : ContextWrapper(appContext) {
                    override fun checkSelfPermission(permission: String): Int = PackageManager.PERMISSION_GRANTED
                }
            androidx.compose.runtime.CompositionLocalProvider(LocalContext provides grantedContext) {
                MaterialTheme {
                    DeviceSettingsScreen(
                        savedDevices = emptyList(),
                        state = settingsState.value,
                        onScan = { settingsState.value = settingsState.value.copy(scanning = true) },
                        onPermissionDenied = {},
                        onAdd = { _, _ -> },
                        onRename = { _, _ -> },
                        onRemap = { _, _ -> },
                        onRemove = {},
                    )
                }
            }
        }

        val idleButtonBounds = compose.onNodeWithTag("scan-button").fetchSemanticsNode().boundsInRoot

        compose.onNodeWithTag("scan-button").performClick()
        compose.runOnIdle { assertTrue("Tapping Scan should start a scan", settingsState.value.scanning) }
        compose.onNodeWithText("Scanning…").assertIsDisplayed()
        compose.onNodeWithTag("scan-progress-indicator").assertIsDisplayed()
        compose.onNodeWithTag("scan-icon").assertDoesNotExist()
        compose.onNodeWithTag("settings-pull-refresh-indicator").assertDoesNotExist()
        val buttonScanningBounds = compose.onNodeWithTag("scan-button").fetchSemanticsNode().boundsInRoot
        assertEquals("Button scanning width should remain stable", idleButtonBounds.width, buttonScanningBounds.width, 0f)
        assertEquals("Button scanning height should remain stable", idleButtonBounds.height, buttonScanningBounds.height, 0f)

        compose.runOnIdle { settingsState.value = settingsState.value.copy(scanning = false) }
        compose.onNodeWithText("Scan").assertIsDisplayed()
        compose.onNodeWithText("Scanning…").assertDoesNotExist()
    }

    @Test
    fun settingsPullToRefreshIsIgnoredWhileScanIsRunning() {
        var scanCount = 0
        show(state = DeviceSettingsState(scanning = true), onScan = { scanCount++ })

        compose.onNodeWithTag("settings-pull-refresh").performTouchInput { swipeDown() }
        compose.runOnIdle { assertTrue("An active scan must not be restarted", scanCount == 0) }
    }

    @Test
    fun firstSettingsSectionHasTopContentPadding() {
        show()

        val listTop =
            compose
                .onNodeWithTag("device-settings-list")
                .fetchSemanticsNode()
                .boundsInRoot.top
        val sectionTop =
            compose
                .onNodeWithTag("nearby-devices-card")
                .fetchSemanticsNode()
                .boundsInRoot.top

        assertTrue("Settings content should start below the list top", sectionTop > listTop)
    }

    @Test
    fun settingsContentStaysReadableAtCompactWidthAndLargeText() {
        val identifier = "AA:BB:CC:DD:EE:57"
        val darkTheme = androidx.compose.runtime.mutableStateOf(true)
        compose.setContent {
            TionLiteTheme(darkTheme = darkTheme.value) {
                val largeTextDensity = Density(LocalDensity.current.density, fontScale = 1.3f)
                CompositionLocalProvider(LocalDensity provides largeTextDensity) {
                    Box(Modifier.width(320.dp).height(640.dp)) {
                        DeviceSettingsScreen(
                            savedDevices = listOf(SavedTionLiteDevice("Kitchen", identifier)),
                            state = DeviceSettingsState(),
                            onScan = {},
                            onPermissionDenied = {},
                            onAdd = { _, _ -> },
                            onRename = { _, _ -> },
                            onRemap = { _, _ -> },
                            onRemove = {},
                        )
                    }
                }
            }
        }

        compose.onNodeWithText("Nearby devices").assertIsDisplayed()
        compose.onNodeWithText("Scan").assertIsDisplayed()
        compose.onNodeWithTag("device-settings-list").performScrollToNode(hasText("Kitchen · Tion Lite"))
        compose.onNodeWithTag("saved-device-icon-$identifier").assertIsDisplayed()
        compose.onNodeWithText("Kitchen · Tion Lite").assertIsDisplayed()
        compose.runOnIdle { darkTheme.value = false }
        compose.onNodeWithText("Nearby devices").assertIsDisplayed()
        compose.onNodeWithText("Scan").assertIsDisplayed()
        compose.onNodeWithTag("device-settings-list").performScrollToNode(hasText("Kitchen · Tion Lite"))
        compose.onNodeWithText("Kitchen · Tion Lite").assertIsDisplayed()
    }

    private fun show(
        savedDevices: List<SavedTionLiteDevice> = emptyList(),
        state: DeviceSettingsState = DeviceSettingsState(),
        onScan: () -> Unit = {},
    ) = compose.setContent {
        MaterialTheme {
            DeviceSettingsScreen(
                savedDevices = savedDevices,
                state = state,
                onScan = onScan,
                onPermissionDenied = {},
                onAdd = { _, _ -> },
                onRename = { _, _ -> },
                onRemap = { _, _ -> },
                onRemove = {},
            )
        }
    }
}
