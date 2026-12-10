package app.tionlite.controller.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import app.tionlite.controller.R
import app.tionlite.controller.device.TionLiteGroupResult
import app.tionlite.controller.protocol.TionLiteSettingChanges
import kotlin.math.roundToInt

private val DashboardButtonShape = RoundedCornerShape(8.dp)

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
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 16.dp),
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
    val statuses = devices.mapNotNull { it.confirmedStatus }
    val hasAllStatuses = statuses.size == devices.size
    val currentTemperature = statuses.map { it.targetSupplyAirTemperatureC }.average().takeIf { hasAllStatuses }?.toInt()
    val fanSpeeds = statuses.map { it.fanSpeed }.distinct()
    val currentFanSpeed = fanSpeeds.singleOrNull()?.coerceIn(1, 6)?.takeIf { hasAllStatuses }
    val heater = if (statuses.isEmpty()) false else statuses.map { it.heaterEnabled }.distinct().singleOrNull()?.takeIf { statuses.size == devices.size }
    val power = if (statuses.isEmpty()) false else statuses.map { it.power }.distinct().singleOrNull()?.takeIf { statuses.size == devices.size }
    val activeAction = devices.mapNotNull { it.action.takeIf { action -> action != DeviceAction.IDLE } }.firstOrNull()
    val standaloneError = if (result == null) devices.firstNotNullOfOrNull { it.errorMessage } else null
    val hasFeedback = activeAction != null || standaloneError != null || result != null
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
            TemperatureControl(currentTemperature, enabled && hasAllStatuses) { onSetAll(TionLiteSettingChanges(targetSupplyAirTemperatureC = it)) }
            Spacer(Modifier.height(8.dp))
            FanSpeedControl(currentFanSpeed, enabled && hasAllStatuses) { onSetAll(TionLiteSettingChanges(fanSpeed = it)) }
            HorizontalRule()
            ControlSwitches(
                heater = heater,
                power = power,
                enabled = enabled,
                onHeaterChange = { onSetAll(TionLiteSettingChanges(heaterEnabled = it)) },
                onPowerChange = { onSetAll(TionLiteSettingChanges(power = it)) },
                modifier = Modifier.testTag("group-controls-footer"),
            )
            if (hasFeedback) {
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
                            Text("${failure.device.name}: ${failure.failure?.message ?: "Failed"}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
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
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        PullToRefreshBox(
            isRefreshing = state.groupOperationRunning,
            onRefresh = { if (!state.groupOperationRunning) onRefreshAll() },
            enabled = !state.groupOperationRunning,
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize().testTag("devices-pull-refresh"),
        ) {
            LazyColumn(
                Modifier.fillMaxSize().testTag("devices-list"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 16.dp),
            ) {
                items(state.devices, key = { it.savedDevice.bluetoothIdentifier }) { device ->
                    DeviceControlCard(
                        device = device,
                        onRefresh = { onRefresh(device.savedDevice.bluetoothIdentifier) },
                        onSet = { onSet(device.savedDevice.bluetoothIdentifier, it) },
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
) {
    val status = device.confirmedStatus
    val enabled = device.action == DeviceAction.IDLE
    val cardTemperature = status?.targetSupplyAirTemperatureC
    val fanSpeed = status?.fanSpeed?.coerceIn(1, 6)
    val hasFeedback = device.action != DeviceAction.IDLE ||
        !device.errorMessage.isNullOrBlank() ||
        device.freshness in setOf(DeviceFreshness.LOADING, DeviceFreshness.STALE, DeviceFreshness.UNAVAILABLE) ||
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
                    device.freshness == DeviceFreshness.LOADING -> Text("Reading device status…", style = MaterialTheme.typography.bodySmall)
                    device.freshness == DeviceFreshness.UNAVAILABLE -> Text("Device unavailable. Refresh to try again.", style = MaterialTheme.typography.bodySmall)
                    device.freshness == DeviceFreshness.STALE -> Text("Showing last confirmed state", style = MaterialTheme.typography.bodySmall)
                    status == null -> Text("Status not yet available", style = MaterialTheme.typography.bodySmall)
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
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
private fun OperationFeedback(action: DeviceAction?, errorMessage: String?) {
    if (action != null && action != DeviceAction.IDLE) {
        Text(
            if (action == DeviceAction.REFRESHING) "Refreshing device state…" else "Applying setting…",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.bodySmall,
        )
    }
    errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
}

@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private fun TemperatureControl(value: Int?, enabled: Boolean, onChange: (Int) -> Unit) {
    val sliderValue = value?.coerceIn(0, 25) ?: 20
    var draft by remember(value) { mutableFloatStateOf(sliderValue.toFloat()) }
    val sliderState = remember(value) { SliderState(value = sliderValue.toFloat(), steps = 0, trackRange = 0f..25f) }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Temperature", style = MaterialTheme.typography.titleMedium)
            Text(
                value?.let { "${draft.roundToInt()}°" } ?: "–",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("temperature-value"),
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                enabled = enabled && draft.roundToInt() > 0,
                onClick = { draft = (draft.roundToInt() - 1).toFloat(); onChange(draft.toInt()) },
                shape = DashboardButtonShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(width = 48.dp, height = 48.dp).testTag("temperature-decrement"),
            ) { Text("−") }
            Slider(
                state = sliderState,
                onValueChange = {
                    sliderState.value = it
                    draft = it
                },
                onValueChangeFinished = {
                    val selectedTemperature = draft.roundToInt()
                    draft = selectedTemperature.toFloat()
                    onChange(selectedTemperature)
                },
                enabled = enabled,
                thumb = {
                    Box(Modifier.size(20.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                },
                modifier = Modifier.weight(1f).semantics { contentDescription = "Target supply-air temperature" }.testTag("temperature-slider"),
            )
            OutlinedButton(
                enabled = enabled && draft.roundToInt() < 25,
                onClick = { draft = (draft.roundToInt() + 1).toFloat(); onChange(draft.toInt()) },
                shape = DashboardButtonShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(width = 48.dp, height = 48.dp).testTag("temperature-increment"),
            ) { Text("+") }
        }
    }
}

@Composable
private fun FanSpeedControl(value: Int?, enabled: Boolean, onChange: (Int) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Fan speed", style = MaterialTheme.typography.titleMedium)
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (row in 0..1) {
                Row(
                    Modifier.fillMaxWidth().testTag("fan-speed-row-$row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (speed in (row * 3 + 1)..(row * 3 + 3)) {
                        val selected = speed == value
                        val buttonModifier = Modifier.weight(1f).height(48.dp).semantics { this.selected = selected }.testTag("fan-speed-$speed")
                        if (selected) {
                            Button(onClick = { onChange(speed) }, enabled = enabled, shape = DashboardButtonShape, modifier = buttonModifier) { Text(speed.toString()) }
                        } else {
                            OutlinedButton(onClick = { onChange(speed) }, enabled = enabled, shape = DashboardButtonShape, modifier = buttonModifier) { Text(speed.toString()) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomTitle(title: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.size(44.dp).background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(app.tionlite.controller.R.drawable.ic_airflow),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.testTag("room-title-text"),
        )
    }
}

@Composable
private fun ControlSwitches(
    heater: Boolean?,
    power: Boolean?,
    enabled: Boolean,
    onHeaterChange: (Boolean) -> Unit,
    onPowerChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            ControlSwitch("Heater", R.drawable.ic_heater, heater, enabled, onHeaterChange)
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            ControlSwitch("Power", R.drawable.ic_power, power, enabled, onPowerChange)
        }
    }
}

@Composable
private fun ControlSwitch(
    label: String,
    iconRes: Int,
    checked: Boolean?,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp).testTag("control-icon-$label"),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            softWrap = false,
        )
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked == true,
            onCheckedChange = onChange,
            enabled = enabled,
            modifier = Modifier.width(48.dp).semantics {
                    contentDescription = label
                    this.selected = checked == true
                    stateDescription = when (checked) {
                        null -> "Mixed"
                        true -> "On"
                        false -> "Off"
                    }
                },
        )
    }
}

@Composable
private fun HorizontalRule(modifier: Modifier = Modifier) {
    androidx.compose.material3.HorizontalDivider(modifier.padding(vertical = 8.dp))
}

private fun stateRefreshing(devices: List<DeviceDashboardState>): Boolean = devices.any { it.action == DeviceAction.REFRESHING }
