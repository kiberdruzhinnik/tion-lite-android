package app.tionlite.controller.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.tionlite.controller.R
import app.tionlite.controller.device.TionLiteGroupResult
import app.tionlite.controller.protocol.TionLiteSettingChanges
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal val DashboardButtonShape = RoundedCornerShape(8.dp)

internal fun orderedDashboardDevices(
    devices: List<DeviceDashboardState>,
    order: List<String>,
): List<DeviceDashboardState> {
    val byIdentifier = devices.associateBy { it.savedDevice.bluetoothIdentifier }
    val currentIdentifiers = byIdentifier.keys
    val resolvedIdentifiers =
        order.filter { it in currentIdentifiers }.distinct() +
            devices.map { it.savedDevice.bluetoothIdentifier }.filterNot { it in order }
    return resolvedIdentifiers.mapNotNull(byIdentifier::get)
}

@Composable
fun DashboardScreen(
    state: TionLiteDashboardState,
    onRefreshAll: () -> Unit,
    onSetAll: (TionLiteSettingChanges) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.devices.isEmpty()) {
        Column(
            modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("No devices saved", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text("Add a Tion Lite from Settings to get started.")
            Spacer(Modifier.height(16.dp))
            Button(onClick = onOpenSettings, shape = DashboardButtonShape) { Text("Open Settings") }
        }
        return
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        PullToRefreshBox(
            isRefreshing = state.groupOperationRunning,
            onRefresh = { if (!state.groupOperationRunning) onRefreshAll() },
            enabled = !state.groupOperationRunning,
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize().testTag("dashboard-pull-refresh"),
        ) {
            LazyColumn(
                Modifier.fillMaxSize().testTag("dashboard-list"),
                contentPadding =
                    androidx.compose.foundation.layout
                        .PaddingValues(vertical = 16.dp),
            ) {
                item {
                    GroupControlCard(
                        devices = state.devices,
                        enabled = !state.groupOperationRunning,
                        onRefreshAll = onRefreshAll,
                        onSetAll = onSetAll,
                        result = state.groupResult,
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupControlCard(
    devices: List<DeviceDashboardState>,
    enabled: Boolean,
    onRefreshAll: () -> Unit,
    onSetAll: (TionLiteSettingChanges) -> Unit,
    result: TionLiteGroupResult?,
) {
    val controls = groupControlValues(devices, result)
    val cardModifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("group-controls")

    Card(
        modifier = cardModifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(20.dp)) {
            DashboardCardHeader(
                title = "All rooms",
                refreshing = stateRefreshing(devices),
                enabled = enabled,
                onRefresh = onRefreshAll,
                refreshButtonTag = "refresh-all",
            )
            HorizontalRule()
            TemperatureControl(controls.temperature, enabled && controls.hasAllStatuses) { onSetAll(TionLiteSettingChanges(targetSupplyAirTemperatureC = it)) }
            Spacer(Modifier.height(8.dp))
            FanSpeedControl(controls.fanSpeed, enabled && controls.hasAllStatuses) { onSetAll(TionLiteSettingChanges(fanSpeed = it)) }
            HorizontalRule()
            ControlSwitches(
                heater = controls.heater,
                power = controls.power,
                enabled = enabled,
                onHeaterChange = { onSetAll(TionLiteSettingChanges(heaterEnabled = it)) },
                onPowerChange = { onSetAll(TionLiteSettingChanges(power = it)) },
                modifier = Modifier.testTag("group-controls-footer"),
            )
            if (controls.hasFeedback) GroupFeedback(controls.activeAction, controls.error, result)
        }
    }
}

private data class GroupControlValues(
    val hasAllStatuses: Boolean,
    val temperature: Int?,
    val fanSpeed: Int?,
    val heater: Boolean?,
    val power: Boolean?,
    val activeAction: DeviceAction?,
    val error: String?,
    val hasFeedback: Boolean,
)

private fun groupControlValues(
    devices: List<DeviceDashboardState>,
    result: TionLiteGroupResult?,
): GroupControlValues {
    val statuses = devices.mapNotNull { it.confirmedStatus }
    val hasAllStatuses = statuses.size == devices.size
    val temperature =
        statuses
            .map { it.targetSupplyAirTemperatureC }
            .average()
            .takeIf { hasAllStatuses }
            ?.toInt()
    val fanSpeed =
        statuses
            .map { it.fanSpeed }
            .distinct()
            .singleOrNull()
            ?.coerceIn(1, 6)
            ?.takeIf { hasAllStatuses }
    val heater =
        if (statuses.isEmpty()) {
            false
        } else {
            statuses
                .map { it.heaterEnabled }
                .distinct()
                .singleOrNull()
                ?.takeIf { hasAllStatuses }
        }
    val power =
        if (statuses.isEmpty()) {
            false
        } else {
            statuses
                .map { it.power }
                .distinct()
                .singleOrNull()
                ?.takeIf { hasAllStatuses }
        }
    val activeAction = devices.mapNotNull { it.action.takeIf { action -> action != DeviceAction.IDLE } }.firstOrNull()
    val error = if (result == null) devices.firstNotNullOfOrNull { it.errorMessage } else null
    return GroupControlValues(
        hasAllStatuses = hasAllStatuses,
        temperature = temperature,
        fanSpeed = fanSpeed,
        heater = heater,
        power = power,
        activeAction = activeAction,
        error = error,
        hasFeedback = activeAction != null || error != null || result != null,
    )
}

@Composable
private fun GroupFeedback(
    activeAction: DeviceAction?,
    standaloneError: String?,
    result: TionLiteGroupResult?,
) {
    HorizontalRule(Modifier.testTag("group-feedback-divider"))
    Column(Modifier.testTag("group-feedback")) {
        OperationFeedback(activeAction, standaloneError)
        result?.let {
            Text(
                "${it.operationName}: ${it.succeededCount} succeeded, ${it.failedCount} failed",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("group-result-summary"),
            )
            it.devices.filterNot { outcome -> outcome.succeeded }.forEach { failure ->
                Text(
                    "${failure.device.name}: ${failure.failure?.message ?: "Failed"}",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun DevicesScreen(
    state: TionLiteDashboardState,
    onRefresh: (String) -> Unit,
    onSet: (String, TionLiteSettingChanges) -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshAll: () -> Unit = {},
    onReorder: (List<String>) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (state.devices.isEmpty()) {
        Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("No devices saved", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text("Add a Tion Lite from Settings to get started.")
            Spacer(Modifier.height(16.dp))
            Button(onClick = onOpenSettings, shape = DashboardButtonShape) { Text("Open Settings") }
        }
        return
    }
    val orderedStateDevices = orderedDashboardDevices(state.devices, state.deviceOrder)
    val resolvedOrder = orderedStateDevices.map { it.savedDevice.bluetoothIdentifier }
    var orderedIdentifiers by remember { mutableStateOf(resolvedOrder) }
    LaunchedEffect(resolvedOrder) { orderedIdentifiers = resolvedOrder }
    val devicesByIdentifier = state.devices.associateBy { it.savedDevice.bluetoothIdentifier }
    val orderedDevices = orderedIdentifiers.mapNotNull(devicesByIdentifier::get)
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var draggedIdentifier by remember { mutableStateOf<String?>(null) }
    var draggedCenter by remember { mutableFloatStateOf(0f) }

    fun moveIdentifier(
        identifier: String,
        targetIndex: Int,
    ) {
        val fromIndex = orderedIdentifiers.indexOf(identifier)
        if (fromIndex < 0 || targetIndex !in orderedIdentifiers.indices || fromIndex == targetIndex) return
        orderedIdentifiers =
            orderedIdentifiers.toMutableList().also { order ->
                val moved = order.removeAt(fromIndex)
                order.add(targetIndex.coerceIn(0, order.size), moved)
            }
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        PullToRefreshBox(
            isRefreshing = state.groupOperationRunning,
            onRefresh = { if (!state.groupOperationRunning) onRefreshAll() },
            enabled = !state.groupOperationRunning,
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize().testTag("devices-pull-refresh"),
        ) {
            LazyColumn(
                Modifier.fillMaxSize().testTag("devices-list"),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding =
                    androidx.compose.foundation.layout
                        .PaddingValues(vertical = 16.dp),
            ) {
                items(orderedDevices, key = { it.savedDevice.bluetoothIdentifier }) { device ->
                    val identifier = device.savedDevice.bluetoothIdentifier
                    DeviceControlCard(
                        device = device,
                        onRefresh = { onRefresh(device.savedDevice.bluetoothIdentifier) },
                        onSet = { onSet(device.savedDevice.bluetoothIdentifier, it) },
                        dragHandle = {
                            DeviceReorderHandle(
                                identifier = identifier,
                                deviceName = device.savedDevice.name,
                                index = orderedIdentifiers.indexOf(identifier),
                                count = orderedIdentifiers.size,
                                onMove = { target ->
                                    moveIdentifier(identifier, target)
                                    onReorder(orderedIdentifiers)
                                },
                                onDragStart = {
                                    draggedIdentifier = identifier
                                    draggedCenter =
                                        listState.layoutInfo.visibleItemsInfo
                                            .firstOrNull { it.key == identifier }
                                            ?.let { it.offset + it.size / 2f } ?: 0f
                                },
                                onDrag = { deltaY ->
                                    if (draggedIdentifier != identifier) return@DeviceReorderHandle
                                    draggedCenter += deltaY
                                    val layout = listState.layoutInfo
                                    val viewportStart = layout.viewportStartOffset.toFloat()
                                    val viewportEnd = layout.viewportEndOffset.toFloat()
                                    if (draggedCenter < viewportStart + 32f) {
                                        coroutineScope.launch { listState.scrollBy(-28f) }
                                    } else if (draggedCenter > viewportEnd - 32f) {
                                        coroutineScope.launch { listState.scrollBy(28f) }
                                    }
                                    val visible = layout.visibleItemsInfo.filter { it.key != identifier }
                                    val crossed =
                                        visible.firstOrNull {
                                            draggedCenter < it.offset + it.size / 2f
                                        } ?: visible.lastOrNull()
                                    if (crossed != null) {
                                        val crossedIdentifier = crossed.key as? String ?: return@DeviceReorderHandle
                                        val before = draggedCenter < crossed.offset + crossed.size / 2f
                                        val remaining = orderedIdentifiers.filterNot { it == identifier }
                                        val crossedIndex = remaining.indexOf(crossedIdentifier)
                                        if (crossedIndex >= 0) {
                                            val insertionIndex = crossedIndex + if (before) 0 else 1
                                            moveIdentifier(identifier, insertionIndex)
                                        }
                                    }
                                },
                                onDragEnd = {
                                    draggedIdentifier = null
                                    onReorder(orderedIdentifiers)
                                },
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceControlCard(
    device: DeviceDashboardState,
    onRefresh: () -> Unit,
    onSet: (TionLiteSettingChanges) -> Unit,
    dragHandle: @Composable () -> Unit,
) {
    val status = device.confirmedStatus
    val enabled = device.action == DeviceAction.IDLE
    val cardTemperature = status?.targetSupplyAirTemperatureC
    val fanSpeed = status?.fanSpeed?.coerceIn(1, 6)
    val hasFeedback =
        device.action != DeviceAction.IDLE ||
            !device.errorMessage.isNullOrBlank() ||
            device.freshness in setOf(DeviceFreshness.LOADING, DeviceFreshness.UNAVAILABLE) ||
            status == null
    Card(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("device-${device.savedDevice.bluetoothIdentifier}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(20.dp)) {
            DashboardCardHeader(
                title = device.savedDevice.name,
                refreshing = device.action == DeviceAction.REFRESHING,
                enabled = enabled,
                onRefresh = onRefresh,
                refreshButtonTag = "refresh-${device.savedDevice.bluetoothIdentifier}",
                leadingContent = dragHandle,
            )
            HorizontalRule()
            TemperatureControl(cardTemperature, enabled && status != null) {
                onSet(TionLiteSettingChanges(targetSupplyAirTemperatureC = it))
            }
            Spacer(Modifier.height(8.dp))
            FanSpeedControl(fanSpeed, enabled && status != null) { onSet(TionLiteSettingChanges(fanSpeed = it)) }
            HorizontalRule()
            ControlSwitches(
                heater = status?.heaterEnabled ?: false,
                power = status?.power,
                enabled = enabled && status != null,
                onHeaterChange = { onSet(TionLiteSettingChanges(heaterEnabled = it)) },
                onPowerChange = { onSet(TionLiteSettingChanges(power = it)) },
                modifier = Modifier.testTag("device-controls-footer-${device.savedDevice.bluetoothIdentifier}"),
            )
            if (hasFeedback) HorizontalRule()
            Column(Modifier.testTag("device-feedback-${device.savedDevice.bluetoothIdentifier}")) {
                OperationFeedback(device.action, device.errorMessage)
                when {
                    device.freshness == DeviceFreshness.LOADING -> {
                        Text("Reading device status…", style = MaterialTheme.typography.bodySmall)
                    }

                    device.freshness == DeviceFreshness.UNAVAILABLE -> {
                        Text(
                            "Device unavailable. Refresh to try again.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    status == null -> {
                        Text("Status not yet available", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardCardHeader(
    title: String,
    refreshing: Boolean,
    enabled: Boolean,
    onRefresh: () -> Unit,
    refreshButtonTag: String,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        leadingContent?.invoke()
        RoomTitle(title, Modifier.weight(1f))
        DashboardRefreshButton(
            refreshing = refreshing,
            enabled = enabled,
            onClick = onRefresh,
            modifier = Modifier.testTag(refreshButtonTag),
        )
    }
}

@Composable
private fun DeviceReorderHandle(
    identifier: String,
    deviceName: String,
    index: Int,
    count: Int,
    onMove: (Int) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(48.dp)
                .testTag("reorder-$identifier")
                .semantics {
                    contentDescription = "Reorder $deviceName"
                    customActions =
                        listOfNotNull(
                            if (index > 0) {
                                CustomAccessibilityAction("Move up") {
                                    onMove(index - 1)
                                    true
                                }
                            } else {
                                null
                            },
                            if (index >= 0 && index < count - 1) {
                                CustomAccessibilityAction("Move down") {
                                    onMove(index + 1)
                                    true
                                }
                            } else {
                                null
                            },
                        )
                }.pointerInput(identifier) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { onDragStart() },
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragEnd,
                        onDrag = { change, amount ->
                            change.consume()
                            onDrag(amount.y)
                        },
                    )
                },
        contentAlignment = Alignment.Center,
    ) {
        Text("⠿", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DashboardRefreshButton(
    refreshing: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        enabled = enabled,
        onClick = onClick,
        shape = DashboardButtonShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = modifier.height(48.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text("Refreshing…", Modifier.alpha(0f).clearAndSetSemantics {})
            Text(if (refreshing) "Refreshing…" else "Refresh")
        }
    }
}

@Composable
private fun OperationFeedback(
    action: DeviceAction?,
    errorMessage: String?,
) {
    if (action != null && action != DeviceAction.IDLE) {
        Text(
            if (action == DeviceAction.REFRESHING) "Refreshing device state…" else "Applying setting…",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodySmall,
        )
    }
    errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
}

private fun stateRefreshing(devices: List<DeviceDashboardState>): Boolean = devices.any { it.action == DeviceAction.REFRESHING }
