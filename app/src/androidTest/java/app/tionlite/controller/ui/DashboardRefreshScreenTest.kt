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

class DashboardRefreshScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun homePullToRefreshInvokesGroupCallback() {
        val device = SavedTionLiteDevice("Office", "AA:BB:CC:DD:EE:58")
        var refreshCount = 0
        compose.setContent {
            TionLiteTheme {
                DashboardScreen(
                    state =
                        TionLiteDashboardState(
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
                    state =
                        TionLiteDashboardState(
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
    fun draggingDeviceCardDoesNotRefreshAndPullRefreshWorksAfterward() {
        val first = SavedTionLiteDevice("Kitchen", "AA:BB:CC:DD:EE:71")
        val second = SavedTionLiteDevice("Bedroom", "AA:BB:CC:DD:EE:72")
        val deviceOrder = mutableStateOf(listOf(first.bluetoothIdentifier, second.bluetoothIdentifier))
        var refreshCount = 0
        compose.setContent {
            TionLiteTheme {
                DevicesScreen(
                    state =
                        TionLiteDashboardState(
                            devices = listOf(DeviceDashboardState(first), DeviceDashboardState(second)),
                            deviceOrder = deviceOrder.value,
                        ),
                    onRefresh = {},
                    onSet = { _, _ -> },
                    onOpenSettings = {},
                    onRefreshAll = { refreshCount++ },
                    onReorder = { deviceOrder.value = it },
                )
            }
        }

        val firstCard = compose.onNodeWithTag("device-${first.bluetoothIdentifier}").fetchSemanticsNode().boundsInRoot
        val secondCard = compose.onNodeWithTag("device-${second.bluetoothIdentifier}").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("reorder-${first.bluetoothIdentifier}").performTouchInput {
            down(center)
            moveBy(Offset(0f, secondCard.center.y - firstCard.center.y))
            up()
        }
        compose.runOnIdle {
            assertEquals(listOf(second.bluetoothIdentifier, first.bluetoothIdentifier), deviceOrder.value)
            assertEquals("A reorder gesture must not trigger refresh", 0, refreshCount)
        }

        compose.onNodeWithTag("devices-pull-refresh").performTouchInput { swipeDown() }
        compose.runOnIdle { assertEquals("Pull-to-refresh should be available after dropping", 1, refreshCount) }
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
                            state =
                                TionLiteDashboardState(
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
                            state =
                                TionLiteDashboardState(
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
                    state =
                        TionLiteDashboardState(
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
                devices =
                    listOf(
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
                devices =
                    listOf(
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
                devices =
                    listOf(
                        DeviceDashboardState(first, sampleStatus(), DeviceFreshness.FRESH),
                        DeviceDashboardState(
                            second,
                            sampleStatus(),
                            DeviceFreshness.STALE,
                            errorMessage = "busy",
                        ),
                    ),
                groupResult =
                    TionLiteGroupResult(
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
        val homeState =
            TionLiteDashboardState(
                devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH)),
                groupResult =
                    TionLiteGroupResult(
                        "Refresh all",
                        listOf(TionLiteDeviceResult(device, sampleStatus())),
                    ),
            )
        val devicesState =
            TionLiteDashboardState(
                devices =
                    listOf(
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

        val homeSummaryHeight =
            compose
                .onNodeWithTag("group-result-summary")
                .fetchSemanticsNode()
                .boundsInRoot.height
        compose.runOnIdle { showDevices.value = true }
        val deviceFeedbackHeight =
            compose
                .onNodeWithText("Applying setting…")
                .fetchSemanticsNode()
                .boundsInRoot.height
        assertEquals("Home summary should match the Devices feedback font size", deviceFeedbackHeight, homeSummaryHeight, 0f)
    }

    @Test
    fun homeGroupProgressAndErrorsFollowControlsAndHideEmptyFooter() {
        val device = SavedTionLiteDevice("Living room", "AA:BB:CC:DD:EE:05")
        val dashboardState =
            mutableStateOf(
                TionLiteDashboardState(
                    groupOperationRunning = true,
                    devices =
                        listOf(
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
            dashboardState.value =
                TionLiteDashboardState(
                    devices =
                        listOf(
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
            dashboardState.value =
                TionLiteDashboardState(
                    devices = listOf(DeviceDashboardState(device, sampleStatus(), DeviceFreshness.FRESH)),
                )
        }

        compose.onNodeWithTag("group-feedback").assertDoesNotExist()
        compose.onNodeWithTag("group-feedback-divider").assertDoesNotExist()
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
