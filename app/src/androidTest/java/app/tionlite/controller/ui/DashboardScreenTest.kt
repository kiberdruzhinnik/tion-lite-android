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
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density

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
        val dashboardState = mutableStateOf(
            TionLiteDashboardState(
                devices = listOf(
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
            dashboardState.value = TionLiteDashboardState(
                devices = listOf(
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
        val dashboardState = mutableStateOf(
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
            compose.onNodeWithTag(feedbackTag).fetchSemanticsNode().boundsInRoot.top >=
                compose.onNodeWithTag(footerTag).fetchSemanticsNode().boundsInRoot.bottom,
        )

        compose.runOnIdle {
            dashboardState.value = TionLiteDashboardState(
                devices = listOf(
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
            compose.onNodeWithTag(feedbackTag).fetchSemanticsNode().boundsInRoot.top >=
                compose.onNodeWithTag(footerTag).fetchSemanticsNode().boundsInRoot.bottom,
        )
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
                devices = listOf(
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
        val dashboardState = mutableStateOf(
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

        val idleWidth = compose.onNodeWithTag("refresh-all").fetchSemanticsNode().boundsInRoot.width
        compose.runOnIdle {
            dashboardState.value = dashboardState.value.copy(
                devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.LOADING, DeviceAction.REFRESHING)),
                groupOperationRunning = true,
            )
        }
        compose.onNodeWithText("Refreshing…").assertIsDisplayed()
        val refreshingWidth = compose.onNodeWithTag("refresh-all").fetchSemanticsNode().boundsInRoot.width

        assertEquals("Home refresh button width should not change while refreshing", idleWidth, refreshingWidth, 0f)
    }

    @Test
    fun devicesRefreshButtonKeepsWidthWhileRefreshing() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:70")
        val dashboardState = mutableStateOf(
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
        val idleWidth = compose.onNodeWithTag(buttonTag).fetchSemanticsNode().boundsInRoot.width
        compose.runOnIdle {
            dashboardState.value = dashboardState.value.copy(
                devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.LOADING, DeviceAction.REFRESHING)),
            )
        }
        compose.onNodeWithText("Refreshing…").assertIsDisplayed()
        val refreshingWidth = compose.onNodeWithTag(buttonTag).fetchSemanticsNode().boundsInRoot.width

        assertEquals("Devices refresh button width should not change while refreshing", idleWidth, refreshingWidth, 0f)
    }

    @Test
    fun homePullToRefreshInvokesGroupCallback() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:58")
        var refreshCount = 0
        compose.setContent {
            TionLiteTheme {
                DashboardScreen(
                    state = TionLiteDashboardState(
                        devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH)),
                    ),
                    onRefreshAll = { refreshCount++ },
                    onSetAll = {},
                    onOpenSettings = {},
                )
            }
        }

        compose.onNodeWithTag("dashboard-pull-refresh").performTouchInput { swipeDown() }
        compose.runOnIdle { assertTrue("Home pull should refresh all devices", refreshCount == 1) }
    }

    @Test
    fun devicesPullToRefreshInvokesGroupCallbackAndRetainsIndividualRefresh() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:59")
        var refreshCount = 0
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
                    onRefreshAll = { refreshCount++ },
                )
            }
        }

        compose.onNodeWithTag("devices-pull-refresh").performTouchInput { swipeDown() }
        compose.runOnIdle { assertTrue("Devices pull should refresh all devices", refreshCount == 1) }
        compose.onNodeWithTag("refresh-${device.bluetoothIdentifier}").performClick()
        compose.runOnIdle { assertTrue(refreshedIdentifier == device.bluetoothIdentifier) }
    }

    @Test
    fun dashboardPullToRefreshIsDisabledDuringGroupOperation() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:60")
        var refreshCount = 0
        show(
            TionLiteDashboardState(
                devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.STALE, DeviceAction.REFRESHING)),
                groupOperationRunning = true,
            ),
            onRefreshAll = { refreshCount++ },
        )

        compose.onNodeWithTag("dashboard-pull-refresh").performTouchInput { swipeDown() }
        compose.runOnIdle { assertTrue("An active group operation must not be restarted", refreshCount == 0) }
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
        showDevices(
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

        compose.onNodeWithContentDescription("Target supply-air temperature").assertIsDisplayed()
        compose.onNodeWithTag("temperature-value").assertTextEquals("20°")
        compose.onAllNodesWithTag("fan-speed-value").assertCountEquals(0)
        compose.onNodeWithTag("fan-speed-4").assertIsSelected()
        compose.onAllNodesWithText("Device response field 7 (meaning unverified)").assertCountEquals(0)
    }

    @Test
    fun pendingSettingShowsOldConfirmedStateUntilVerification() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:02")
        showDevices(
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

        compose.onNodeWithText("Applying setting…").assertIsDisplayed()
        compose.onNodeWithText("Showing last confirmed state").assertDoesNotExist()
        compose.onNodeWithTag("temperature-value").assertTextEquals("20°")
        compose.onAllNodesWithTag("fan-speed-value").assertCountEquals(0)
        compose.onNodeWithTag("fan-speed-4").assertIsSelected()
    }

    @Test
    fun groupOperationDisplaysAggregateAndPerDeviceOutcomes() {
        val first = SavedTionLiteDevice("Kitchen", "AA:BB:CC:DD:EE:03")
        val second = SavedTionLiteDevice("Bedroom", "AA:BB:CC:DD:EE:04")
        show(
            TionLiteDashboardState(
                devices = listOf(
                    DeviceDashboardState(first, sampleStatus(), DeviceFreshness.FRESH),
                    DeviceDashboardState(
                        second,
                        sampleStatus(),
                        DeviceFreshness.STALE,
                        errorMessage = "busy",
                    ),
                ),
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
        compose.onAllNodesWithText("Bedroom: busy").assertCountEquals(1)
        assertGroupFeedbackFollowsControls()
    }

    @Test
    fun homeGroupSummaryUsesDevicesFeedbackTextSize() {
        val device = SavedTionLiteDevice("Kitchen", "AA:BB:CC:DD:EE:71")
        val showDevices = mutableStateOf(false)
        val homeState = TionLiteDashboardState(
            devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH)),
            groupResult = TionLiteGroupResult(
                "Refresh all",
                listOf(TionLiteDeviceResult(device, sampleStatus())),
            ),
        )
        val devicesState = TionLiteDashboardState(
            devices = listOf(
                DeviceDashboardState(
                    device,
                    sampleStatus(),
                    DeviceFreshness.STALE,
                    action = DeviceAction.APPLYING,
                ),
            ),
        )
        compose.setContent {
            TionLiteTheme {
                if (showDevices.value) {
                    DevicesScreen(devicesState, onRefresh = {}, onSet = { _, _ -> }, onOpenSettings = {})
                } else {
                    DashboardScreen(homeState, onRefreshAll = {}, onSetAll = {}, onOpenSettings = {})
                }
            }
        }

        val homeSummaryHeight = compose.onNodeWithTag("group-result-summary").fetchSemanticsNode().boundsInRoot.height
        compose.runOnIdle { showDevices.value = true }
        val deviceFeedbackHeight = compose.onNodeWithText("Applying setting…").fetchSemanticsNode().boundsInRoot.height
        assertEquals("Home summary should match the Devices feedback font size", deviceFeedbackHeight, homeSummaryHeight, 0f)
    }

    @Test
    fun homeGroupProgressAndErrorsFollowControlsAndHideEmptyFooter() {
        val device = SavedTionLiteDevice("Living room", "AA:BB:CC:DD:EE:05")
        val dashboardState = mutableStateOf(
            TionLiteDashboardState(
                groupOperationRunning = true,
                devices = listOf(
                    DeviceDashboardState(
                        device,
                        sampleStatus(),
                        DeviceFreshness.STALE,
                        action = DeviceAction.REFRESHING,
                    ),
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

        compose.onNodeWithText("Refreshing device state…").assertIsDisplayed()
        compose.onNodeWithTag("group-feedback-divider").assertIsDisplayed()
        assertGroupFeedbackFollowsControls()

        compose.runOnIdle {
            dashboardState.value = TionLiteDashboardState(
                devices = listOf(
                    DeviceDashboardState(
                        device,
                        sampleStatus(),
                        DeviceFreshness.UNAVAILABLE,
                        errorMessage = "Tion Lite status request timed out",
                    ),
                ),
            )
        }

        compose.onNodeWithText("Tion Lite status request timed out").assertIsDisplayed()
        assertGroupFeedbackFollowsControls()

        compose.runOnIdle {
            dashboardState.value = TionLiteDashboardState(
                devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH)),
            )
        }

        compose.onNodeWithTag("group-feedback").assertDoesNotExist()
        compose.onNodeWithTag("group-feedback-divider").assertDoesNotExist()
    }

    private fun assertGroupFeedbackFollowsControls() {
        val footerBottom = compose.onNodeWithTag("group-controls-footer").fetchSemanticsNode().boundsInRoot.bottom
        val feedbackTop = compose.onNodeWithTag("group-feedback").fetchSemanticsNode().boundsInRoot.top
        assertTrue("Home group feedback should follow the Heater and Power controls", feedbackTop >= footerBottom)
    }

    private fun show(state: TionLiteDashboardState, onRefreshAll: () -> Unit = {}) = compose.setContent {
        TionLiteTheme {
            DashboardScreen(
                state = state,
                onRefreshAll = onRefreshAll,
                onSetAll = {},
                onOpenSettings = {},
            )
        }
    }

    private fun showDevices(state: TionLiteDashboardState) = compose.setContent {
        TionLiteTheme {
            DevicesScreen(
                state = state,
                onRefresh = {},
                onSet = { _, _ -> },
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
