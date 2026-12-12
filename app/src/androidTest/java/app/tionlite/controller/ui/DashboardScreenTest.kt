package app.tionlite.controller.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.tionlite.controller.device.SavedTionLiteDevice
import app.tionlite.controller.device.TionLiteDeviceResult
import app.tionlite.controller.device.TionLiteGroupResult
import app.tionlite.controller.device.TionLiteUnavailable
import app.tionlite.controller.protocol.TionLiteSettingChanges
import app.tionlite.controller.protocol.TionLiteStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DashboardScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun followsBothSystemThemes() {
        val lightBackground = mutableStateOf(Color.Unspecified)
        val darkTheme = mutableStateOf(false)
        compose.setContent {
            TionLiteTheme(darkTheme = darkTheme.value) {
                val background = MaterialTheme.colorScheme.background
                SideEffect { lightBackground.value = background }
            }
        }
        compose.runOnIdle { }
        val light = lightBackground.value
        compose.runOnIdle { darkTheme.value = true }
        compose.waitForIdle()
        assertNotEquals(light, lightBackground.value)
    }

    @Test
    fun deviceOrderCanBeChangedThroughAccessibleGripAction() {
        val first = SavedTionLiteDevice("Kitchen", "AA:BB:CC:DD:EE:41")
        val second = SavedTionLiteDevice("Bedroom", "AA:BB:CC:DD:EE:42")
        val storedOrder = mutableStateOf(listOf(first.bluetoothIdentifier, second.bluetoothIdentifier))
        compose.setContent {
            TionLiteTheme {
                DevicesScreen(
                    state =
                        TionLiteDashboardState(
                            devices = listOf(DeviceDashboardState(first), DeviceDashboardState(second)),
                            deviceOrder = storedOrder.value,
                        ),
                    onRefresh = {},
                    onSet = { _, _ -> },
                    onOpenSettings = {},
                    onReorder = { storedOrder.value = it },
                )
            }
        }

        val moveDown =
            compose
                .onNodeWithTag("reorder-${first.bluetoothIdentifier}")
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]
                .first { it.label == "Move down" }
        compose.runOnIdle { moveDown.action() }

        assertEquals(listOf(second.bluetoothIdentifier, first.bluetoothIdentifier), storedOrder.value)
    }

    @Test
    fun deviceCardsCanBeReorderedByDraggingTheGrip() {
        val first = SavedTionLiteDevice("Kitchen", "AA:BB:CC:DD:EE:43")
        val second = SavedTionLiteDevice("Bedroom", "AA:BB:CC:DD:EE:44")
        val storedOrder = mutableStateOf(listOf(first.bluetoothIdentifier, second.bluetoothIdentifier))
        compose.setContent {
            TionLiteTheme {
                DevicesScreen(
                    state =
                        TionLiteDashboardState(
                            devices = listOf(DeviceDashboardState(first), DeviceDashboardState(second)),
                            deviceOrder = storedOrder.value,
                        ),
                    onRefresh = {},
                    onSet = { _, _ -> },
                    onOpenSettings = {},
                    onReorder = { storedOrder.value = it },
                )
            }
        }

        val firstCard = compose.onNodeWithTag("device-${first.bluetoothIdentifier}").fetchSemanticsNode().boundsInRoot
        val secondCard = compose.onNodeWithTag("device-${second.bluetoothIdentifier}").fetchSemanticsNode().boundsInRoot
        val handleTag = compose.onNodeWithTag("reorder-${first.bluetoothIdentifier}")
        val dragDistance = (secondCard.top + secondCard.height / 2f) - (firstCard.top + firstCard.height / 2f)
        handleTag.performTouchInput {
            down(center)
            moveBy(Offset(0f, dragDistance))
            up()
        }
        compose.waitForIdle()

        assertEquals(listOf(second.bluetoothIdentifier, first.bluetoothIdentifier), storedOrder.value)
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
    fun homeTemperatureAndFanControlsWaitForEveryDeviceStatus() {
        val ready = SavedTionLiteDevice("Ready", "AA:BB:CC:DD:EE:30")
        val unknown = SavedTionLiteDevice("Unknown", "AA:BB:CC:DD:EE:31")
        val dashboardState =
            mutableStateOf(
                TionLiteDashboardState(
                    devices =
                        listOf(
                            DeviceDashboardState(ready, sampleStatus(), DeviceFreshness.FRESH),
                            DeviceDashboardState(unknown),
                        ),
                ),
            )
        compose.setContent {
            TionLiteTheme {
                DashboardScreen(
                    state = dashboardState.value,
                    onRefreshAll = {},
                    onSetAll = {},
                    onOpenSettings = {},
                )
            }
        }

        compose.onNodeWithTag("temperature-value").assertTextEquals("–")
        compose.onAllNodesWithTag("fan-speed-value").assertCountEquals(0)
        compose.onNodeWithTag("temperature-decrement").assertIsNotEnabled()
        compose.onNodeWithTag("temperature-increment").assertIsNotEnabled()
        compose.onNodeWithTag("temperature-slider").assertIsNotEnabled()
        compose.onNodeWithTag("fan-speed-4").assertIsNotEnabled()
        compose.onNodeWithTag("fan-speed-4").assertIsNotSelected()

        compose.runOnIdle {
            dashboardState.value =
                TionLiteDashboardState(
                    devices =
                        listOf(
                            DeviceDashboardState(ready, sampleStatus(), DeviceFreshness.FRESH),
                            DeviceDashboardState(unknown, sampleStatus(), DeviceFreshness.FRESH),
                        ),
                )
        }

        compose.onNodeWithTag("temperature-value").assertTextEquals("20°")
        compose.onAllNodesWithTag("fan-speed-value").assertCountEquals(0)
        compose.onNodeWithTag("temperature-increment").assertIsEnabled()
        compose.onNodeWithTag("fan-speed-4").assertIsEnabled()
        compose.onNodeWithTag("fan-speed-4").assertIsSelected()
    }

    @Test
    fun deviceTemperatureAndFanControlsWaitForStatusAndKeepButtonBounds() {
        val device = SavedTionLiteDevice("Unknown", "AA:BB:CC:DD:EE:32")
        compose.setContent {
            TionLiteTheme {
                DevicesScreen(
                    state = TionLiteDashboardState(devices = listOf(DeviceDashboardState(device))),
                    onRefresh = {},
                    onSet = { _, _ -> },
                    onOpenSettings = {},
                )
            }
        }

        compose.onNodeWithTag("temperature-value").assertTextEquals("–")
        compose.onAllNodesWithTag("fan-speed-value").assertCountEquals(0)
        compose.onNodeWithTag("temperature-slider").assertIsNotEnabled()
        compose.onNodeWithTag("fan-speed-1").assertIsNotEnabled()
        compose.onNodeWithTag("fan-speed-1").assertIsNotSelected()
        listOf("temperature-decrement", "temperature-increment").forEach { tag ->
            val button = compose.onNodeWithTag(tag).assertIsDisplayed().assertIsNotEnabled()
            val bounds = button.fetchSemanticsNode().boundsInRoot
            assertTrue("$tag should retain its button bounds", bounds.width > 0f && bounds.height > 0f)
        }
    }

    @Test
    fun deviceCardShowsLoadingAndErrorFeedbackAfterControls() {
        val device = SavedTionLiteDevice("Room", "AA:BB:CC:DD:EE:33")
        val dashboardState =
            mutableStateOf(
                TionLiteDashboardState(
                    devices = listOf(DeviceDashboardState(device, freshness = DeviceFreshness.LOADING, action = DeviceAction.REFRESHING)),
                ),
            )
        compose.setContent {
            TionLiteTheme {
                DevicesScreen(
                    state = dashboardState.value,
                    onRefresh = {},
                    onSet = { _, _ -> },
                    onOpenSettings = {},
                )
            }
        }

        val footerTag = "device-controls-footer-${device.bluetoothIdentifier}"
        val feedbackTag = "device-feedback-${device.bluetoothIdentifier}"
        compose.onNodeWithText("Reading device status…").assertIsDisplayed()
        assertTrue(
            "loading feedback should follow the Heater and Power controls",
            compose
                .onNodeWithTag(feedbackTag)
                .fetchSemanticsNode()
                .boundsInRoot.top >=
                compose
                    .onNodeWithTag(footerTag)
                    .fetchSemanticsNode()
                    .boundsInRoot.bottom,
        )

        compose.runOnIdle {
            dashboardState.value =
                TionLiteDashboardState(
                    devices =
                        listOf(
                            DeviceDashboardState(
                                device,
                                freshness = DeviceFreshness.UNAVAILABLE,
                                errorMessage = "Tion Lite status request timed out",
                            ),
                        ),
                )
        }

        compose.onNodeWithText("Tion Lite status request timed out").assertIsDisplayed()
        compose.onNodeWithText("Device unavailable. Refresh to try again.").assertIsDisplayed()
        assertTrue(
            "error feedback should follow the Heater and Power controls",
            compose
                .onNodeWithTag(feedbackTag)
                .fetchSemanticsNode()
                .boundsInRoot.top >=
                compose
                    .onNodeWithTag(footerTag)
                    .fetchSemanticsNode()
                    .boundsInRoot.bottom,
        )
    }

    @Test
    fun dashboardShowsBluetoothOperationProgress() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:02")
        show(
            TionLiteDashboardState(
                activeBleOperation =
                    app.tionlite.controller.ble.ActiveBleOperation(
                        app.tionlite.controller.ble.BleOperationKind.CONTROL,
                        device.bluetoothIdentifier,
                        123L,
                    ),
                devices = listOf(DeviceDashboardState(device, action = DeviceAction.APPLYING)),
            ),
        )

        compose.onNodeWithText("Applying setting…").assertIsDisplayed()
    }

    @Test
    fun emptyDashboardExplainsHowToAddDevices() {
        show(TionLiteDashboardState())

        compose.onNodeWithText("No devices saved").assertIsDisplayed()
        compose.onNodeWithText("Open Settings").assertIsDisplayed()
    }

    @Test
    fun dashboardShowsLoadingStaleUnavailableAndVerifiedStates() {
        val device = SavedTionLiteDevice("Hall", "AA:BB:CC:DD:EE:01")
        showDevices(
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
        showDevices(
            TionLiteDashboardState(
                devices =
                    listOf(
                        DeviceDashboardState(stale, sampleStatus(), DeviceFreshness.STALE),
                        DeviceDashboardState(unavailable, freshness = DeviceFreshness.UNAVAILABLE, errorMessage = "No response"),
                    ),
            ),
        )

        compose.onNodeWithText("Stale").assertIsDisplayed()
        compose.onNodeWithText("Showing last confirmed state").assertDoesNotExist()
        compose.onNodeWithText("No response").assertIsDisplayed()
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
        showDevices(
            TionLiteDashboardState(
                devices = listOf(DeviceDashboardState(device, confirmedStatus = sampleStatus(power = false), freshness = DeviceFreshness.FRESH)),
            ),
        )

        compose.onNodeWithContentDescription("Power").assertIsOff()
    }

    @Test
    fun individualPowerControlsReflectConfirmedOnState() {
        val device = SavedTionLiteDevice("Powered on", "AA:BB:CC:DD:EE:15")
        showDevices(
            TionLiteDashboardState(
                devices = listOf(DeviceDashboardState(device, confirmedStatus = sampleStatus(power = true), freshness = DeviceFreshness.FRESH)),
            ),
        )

        compose.onNodeWithContentDescription("Power").assertIsOn()
    }

    @Test
    fun heaterAndPowerControlsShowIconsAndAccessibleLabels() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:17")
        showDevices(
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
                    state =
                        TionLiteDashboardState(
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
    fun homeAndDevicesCardTitlesUseTheSameTypographySize() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:68")
        val showDeviceCard = mutableStateOf(false)
        compose.setContent {
            TionLiteTheme {
                if (showDeviceCard.value) {
                    DevicesScreen(
                        state = TionLiteDashboardState(devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH))),
                        onRefresh = {},
                        onSet = { _, _ -> },
                        onOpenSettings = {},
                    )
                } else {
                    DashboardScreen(
                        state = TionLiteDashboardState(devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH))),
                        onRefreshAll = {},
                        onSetAll = {},
                        onOpenSettings = {},
                    )
                }
            }
        }

        val homeTitleBounds = compose.onNodeWithTag("room-title-text").fetchSemanticsNode().boundsInRoot
        compose.runOnIdle { showDeviceCard.value = true }
        val devicesTitleBounds = compose.onNodeWithTag("room-title-text").fetchSemanticsNode().boundsInRoot

        assertEquals("Home and Devices card titles should use the same text size", homeTitleBounds.height, devicesTitleBounds.height, 0f)
    }

    @Test
    fun homeRefreshButtonKeepsWidthWhileRefreshing() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:69")
        val dashboardState =
            mutableStateOf(
                TionLiteDashboardState(devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH))),
            )
        compose.setContent {
            TionLiteTheme {
                DashboardScreen(
                    state = dashboardState.value,
                    onRefreshAll = {},
                    onSetAll = {},
                    onOpenSettings = {},
                )
            }
        }

        val idleWidth =
            compose
                .onNodeWithTag("refresh-all")
                .fetchSemanticsNode()
                .boundsInRoot.width
        compose.runOnIdle {
            dashboardState.value =
                dashboardState.value.copy(
                    devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.LOADING, DeviceAction.REFRESHING)),
                    groupOperationRunning = true,
                )
        }
        compose.onNodeWithText("Refreshing…").assertIsDisplayed()
        val refreshingWidth =
            compose
                .onNodeWithTag("refresh-all")
                .fetchSemanticsNode()
                .boundsInRoot.width

        assertEquals("Home refresh button width should not change while refreshing", idleWidth, refreshingWidth, 0f)
    }

    @Test
    fun devicesRefreshButtonKeepsWidthWhileRefreshing() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:70")
        val dashboardState =
            mutableStateOf(
                TionLiteDashboardState(devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH))),
            )
        compose.setContent {
            TionLiteTheme {
                DevicesScreen(
                    state = dashboardState.value,
                    onRefresh = {},
                    onSet = { _, _ -> },
                    onOpenSettings = {},
                )
            }
        }

        val buttonTag = "refresh-${device.bluetoothIdentifier}"
        val idleWidth =
            compose
                .onNodeWithTag(buttonTag)
                .fetchSemanticsNode()
                .boundsInRoot.width
        compose.runOnIdle {
            dashboardState.value =
                dashboardState.value.copy(
                    devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.LOADING, DeviceAction.REFRESHING)),
                )
        }
        compose.onNodeWithText("Refreshing…").assertIsDisplayed()
        val refreshingWidth =
            compose
                .onNodeWithTag(buttonTag)
                .fetchSemanticsNode()
                .boundsInRoot.width

        assertEquals("Devices refresh button width should not change while refreshing", idleWidth, refreshingWidth, 0f)
    }

    private fun assertGroupFeedbackFollowsControls() {
        val footerBottom =
            compose
                .onNodeWithTag("group-controls-footer")
                .fetchSemanticsNode()
                .boundsInRoot.bottom
        val feedbackTop =
            compose
                .onNodeWithTag("group-feedback")
                .fetchSemanticsNode()
                .boundsInRoot.top
        assertTrue("Home group feedback should follow the Heater and Power controls", feedbackTop >= footerBottom)
    }

    private fun show(
        state: TionLiteDashboardState,
        onRefreshAll: () -> Unit = {},
    ) = compose.setContent {
        TionLiteTheme {
            DashboardScreen(
                state = state,
                onRefreshAll = onRefreshAll,
                onSetAll = {},
                onOpenSettings = {},
            )
        }
    }

    private fun showDevices(state: TionLiteDashboardState) =
        compose.setContent {
            TionLiteTheme {
                DevicesScreen(
                    state = state,
                    onRefresh = {},
                    onSet = { _, _ -> },
                    onOpenSettings = {},
                )
            }
        }

    private fun sampleStatus(
        light: Boolean = false,
        power: Boolean = true,
    ) = TionLiteStatus(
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
