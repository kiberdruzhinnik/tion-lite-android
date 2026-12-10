package app.tionlite.controller

import androidx.compose.material3.Text
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.tionlite.controller.ui.DeviceSettingsState
import app.tionlite.controller.ui.TionLiteTheme
import org.junit.Rule
import org.junit.Test

class MainNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun homeAndDevicesRemainSelectableDuringMappingTest() {
        val settingsState = mutableStateOf(DeviceSettingsState(workingIdentifier = "AA:BB:CC:DD:EE:01"))
        val mappedDeviceName = mutableStateOf<String?>(null)
        show(settingsState, mappedDeviceName)

        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Mapping test in progress").assertIsDisplayed()

        compose.onNodeWithTag("navigation-item-home").performClick()
        compose.onNodeWithText("Home dashboard").assertIsDisplayed()
        compose.onNodeWithTag("navigation-item-home").assertIsSelected()

        compose.onNodeWithTag("navigation-item-devices").performClick()
        compose.onNodeWithText("Devices dashboard").assertIsDisplayed()
        compose.onNodeWithTag("navigation-item-devices").assertIsSelected()
    }

    @Test
    fun homeAndDevicesRemainSelectableAfterMappingCompletes() {
        val settingsState = mutableStateOf(DeviceSettingsState(workingIdentifier = "AA:BB:CC:DD:EE:01"))
        val mappedDeviceName = mutableStateOf<String?>(null)
        show(settingsState, mappedDeviceName)

        compose.onNodeWithText("Settings").performClick()
        compose.onNodeWithText("Mapping test in progress").assertIsDisplayed()
        compose.runOnIdle {
            settingsState.value = DeviceSettingsState(message = "Device saved after a successful communication test")
            mappedDeviceName.value = "Kitchen"
        }
        compose.onNodeWithText("Device saved after a successful communication test").assertIsDisplayed()

        compose.onNodeWithTag("navigation-item-home").performClick()
        compose.onNodeWithText("Home dashboard").assertIsDisplayed()
        compose.onNodeWithText("Kitchen").assertIsDisplayed()
        compose.onNodeWithTag("navigation-item-home").assertIsSelected()

        compose.onNodeWithTag("navigation-item-devices").performClick()
        compose.onNodeWithText("Devices dashboard").assertIsDisplayed()
        compose.onNodeWithText("Kitchen").assertIsDisplayed()
        compose.onNodeWithTag("navigation-item-devices").assertIsSelected()
    }

    private fun show(
        settingsState: MutableState<DeviceSettingsState>,
        mappedDeviceName: MutableState<String?>,
    ) {
        compose.setContent {
            TionLiteTheme {
                MainNavigation(
                    homeContent = {
                        Text("Home dashboard")
                        mappedDeviceName.value?.let { Text(it) }
                    },
                    devicesContent = {
                        Text("Devices dashboard")
                        mappedDeviceName.value?.let { Text(it) }
                    },
                    settingsContent = {
                        if (settingsState.value.workingIdentifier != null) {
                            Text("Mapping test in progress")
                        } else {
                            Text(settingsState.value.message ?: "Settings")
                        }
                    },
                )
            }
        }
    }
}
