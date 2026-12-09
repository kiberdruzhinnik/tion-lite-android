package app.tionlite.controller.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.tionlite.controller.device.TionLiteGroupResult
import app.tionlite.controller.protocol.TionLiteSettingChanges
import app.tionlite.controller.protocol.TionLiteStatus
import java.text.DateFormat
import java.util.Date

@Composable
fun DashboardScreen(
    state: TionLiteDashboardState,
    onRefresh: (String) -> Unit,
    onSet: (String, TionLiteSettingChanges) -> Unit,
    onRefreshAll: () -> Unit,
    onSetAll: (TionLiteSettingChanges) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Tion Lite", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                state.activeBleOperation?.let { operation ->
                    Text(
                        text = when (operation.kind) {
                            app.tionlite.controller.ble.BleOperationKind.SCAN -> "Scanning for breezers…"
                            app.tionlite.controller.ble.BleOperationKind.REFRESH -> "Refreshing device…"
                            app.tionlite.controller.ble.BleOperationKind.CONTROL -> "Applying and verifying setting…"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            TextButton(onClick = onOpenSettings) { Text("Devices") }
        }

        if (state.devices.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("No breezers saved", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Add a Tion Lite from device settings to get started.")
                Spacer(Modifier.height(16.dp))
                Button(onClick = onOpenSettings) { Text("Open device settings") }
            }
            return
        }

        LazyColumn(
            Modifier.fillMaxSize().testTag("dashboard-list"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
            items(state.devices, key = { it.savedDevice.bluetoothIdentifier }) { device ->
                DeviceCard(
                    device = device,
                    onRefresh = { onRefresh(device.savedDevice.bluetoothIdentifier) },
                    onSet = { onSet(device.savedDevice.bluetoothIdentifier, it) },
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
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
    var fanSpeed by remember { mutableFloatStateOf(1f) }
    var targetTemperature by remember { mutableFloatStateOf(20f) }
    val confirmed = devices.mapNotNull { it.confirmedStatus }
    val heater = confirmed.isNotEmpty() && confirmed.all { it.heaterEnabled }
    val light = confirmed.isNotEmpty() && confirmed.all { it.light }
    val sound = confirmed.isNotEmpty() && confirmed.all { it.sound }

    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("group-controls")) {
        Column(Modifier.padding(16.dp)) {
            Text("All devices", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = enabled, onClick = onRefreshAll) { Text("Refresh all") }
                TextButton(enabled = enabled, onClick = { onSetAll(TionLiteSettingChanges(power = true)) }) { Text("Turn all on") }
                TextButton(enabled = enabled, onClick = { onSetAll(TionLiteSettingChanges(power = false)) }) { Text("Turn all off") }
            }
            GroupSlider(
                label = "Fan speed for all",
                value = fanSpeed,
                range = 1f..6f,
                steps = 4,
                enabled = enabled,
                onValueChange = { fanSpeed = it },
                onFinished = { onSetAll(TionLiteSettingChanges(fanSpeed = fanSpeed.toInt())) },
            )
            GroupSlider(
                label = "Supply-air target for all",
                value = targetTemperature,
                range = 0f..25f,
                steps = 24,
                enabled = enabled,
                onValueChange = { targetTemperature = it },
                onFinished = { onSetAll(TionLiteSettingChanges(targetSupplyAirTemperatureC = targetTemperature.toInt())) },
            )
            GroupSwitch("Heater enabled on all", heater, enabled) { onSetAll(TionLiteSettingChanges(heaterEnabled = it)) }
            GroupSwitch("Indicator light on all", light, enabled) { onSetAll(TionLiteSettingChanges(light = it)) }
            GroupSwitch("Sound on all", sound, enabled) { onSetAll(TionLiteSettingChanges(sound = it)) }
            result?.let {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text("${it.operationName}: ${it.succeededCount} succeeded, ${it.failedCount} failed")
                it.devices.filter { device -> !device.succeeded }.forEach { failure ->
                    Text(
                        "${failure.device.name}: ${failure.failure?.message ?: "Failed"}",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceCard(
    device: DeviceDashboardState,
    onRefresh: () -> Unit,
    onSet: (TionLiteSettingChanges) -> Unit,
) {
    val status = device.confirmedStatus
    val enabled = device.action == DeviceAction.IDLE
    var fanDraft by remember(device.savedDevice.bluetoothIdentifier, status?.fanSpeed, device.action) {
        mutableFloatStateOf((status?.fanSpeed ?: 1).coerceIn(1, 6).toFloat())
    }
    var temperatureDraft by remember(
        device.savedDevice.bluetoothIdentifier,
        status?.targetSupplyAirTemperatureC,
        device.action,
    ) {
        mutableFloatStateOf((status?.targetSupplyAirTemperatureC ?: 20).toFloat())
    }

    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("device-${device.savedDevice.bluetoothIdentifier}")) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(device.savedDevice.name, style = MaterialTheme.typography.titleLarge)
                    Text("Tion Lite · ${freshnessLabel(device.freshness)}", style = MaterialTheme.typography.bodySmall)
                }
                TextButton(enabled = enabled, onClick = onRefresh) { Text("Refresh") }
            }
            device.action.let { action ->
                if (action != DeviceAction.IDLE) {
                    Text(
                        if (action == DeviceAction.REFRESHING) "Refreshing…" else "Applying setting; waiting for verification…",
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("device-progress-${device.savedDevice.bluetoothIdentifier}"),
                    )
                }
            }
            device.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            status?.let { confirmed ->
                Text(
                    "Confirmed state · Power ${if (confirmed.power) "On" else "Off"} · Fan ${confirmed.fanSpeed}/6",
                    style = MaterialTheme.typography.bodyMedium,
                )
                device.lastSuccessfulRefreshMillis?.let { time ->
                    Text("Last refreshed ${DateFormat.getDateTimeInstance().format(Date(time))}", style = MaterialTheme.typography.bodySmall)
                }
            } ?: Text(
                if (device.freshness == DeviceFreshness.LOADING) "Reading device status…" else "Status not yet available",
                style = MaterialTheme.typography.bodyMedium,
            )
            HorizontalDivider(Modifier.padding(vertical = 10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PowerChoiceButton(
                    label = "On",
                    selected = status?.power == true,
                    enabled = enabled && status != null,
                    testTag = "power-on-${device.savedDevice.bluetoothIdentifier}",
                    onClick = { onSet(TionLiteSettingChanges(power = true)) },
                )
                PowerChoiceButton(
                    label = "Off",
                    selected = status?.power == false,
                    enabled = enabled && status != null,
                    testTag = "power-off-${device.savedDevice.bluetoothIdentifier}",
                    onClick = { onSet(TionLiteSettingChanges(power = false)) },
                )
            }
            DeviceSlider(
                label = "Fan speed",
                value = fanDraft,
                valueLabel = "${fanDraft.toInt()}/6",
                range = 1f..6f,
                steps = 4,
                enabled = enabled,
                onValueChange = { fanDraft = it },
                onFinished = { onSet(TionLiteSettingChanges(fanSpeed = fanDraft.toInt())) },
            )
            DeviceSlider(
                label = "Target supply-air temperature",
                value = temperatureDraft,
                valueLabel = "${temperatureDraft.toInt()} °C",
                range = 0f..25f,
                steps = 24,
                enabled = enabled,
                onValueChange = { temperatureDraft = it },
                onFinished = {
                    onSet(TionLiteSettingChanges(targetSupplyAirTemperatureC = temperatureDraft.toInt()))
                },
            )
            DeviceSwitch("Heater", status?.heaterEnabled, enabled) { onSet(TionLiteSettingChanges(heaterEnabled = it)) }
            DeviceSwitch("Indicator light", status?.light, enabled) { onSet(TionLiteSettingChanges(light = it)) }
            DeviceSwitch("Sound", status?.sound, enabled) { onSet(TionLiteSettingChanges(sound = it)) }
            if (status != null) TelemetryDetails(status)
        }
    }
}

@Composable
private fun PowerChoiceButton(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val modifier = Modifier.testTag(testTag).semantics { this.selected = selected }
    if (selected) {
        Button(onClick = onClick, enabled = enabled, modifier = modifier) { Text(label) }
    } else {
        OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier) { Text(label) }
    }
}

@Composable
private fun DeviceSlider(
    label: String,
    value: Float,
    valueLabel: String,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit,
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label)
            Text(valueLabel, fontWeight = FontWeight.Medium)
        }
        Slider(value, onValueChange, valueRange = range, steps = steps, enabled = enabled, onValueChangeFinished = onFinished)
    }
}

@Composable
private fun GroupSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit,
) {
    DeviceSlider(label, value, value.toInt().toString(), range, steps, enabled, onValueChange, onFinished)
}

@Composable
private fun DeviceSwitch(label: String, checked: Boolean?, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label)
        if (checked == null) Text("Unknown", style = MaterialTheme.typography.bodySmall)
        Switch(
            checked = checked ?: false,
            enabled = enabled && checked != null,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun GroupSwitch(label: String, checked: Boolean, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label)
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun TelemetryDetails(status: TionLiteStatus) {
    HorizontalDivider(Modifier.padding(vertical = 10.dp))
    Text("Air", style = MaterialTheme.typography.titleMedium)
    Text("Intake ${status.intakeAirTemperatureC} °C · Outlet ${status.outletAirTemperatureC} °C")
    Text("Target supply-air temperature ${status.targetSupplyAirTemperatureC} °C")
    Text("Heater ${if (status.heaterEnabled) "enabled" else "disabled"} · Heating activity estimate ${if (status.estimatedHeatingActivity) "active" else "inactive"}")
    Spacer(Modifier.height(6.dp))
    Text("Filter counter ${status.remainingFilterCounterDays.toInt()} days · Replacement warning ${if (status.filterReplacementRequired) "yes" else "no"}")
    Text("Electronics ${status.electronicsTemperatureC} °C · Device runtime ${status.deviceOperatingDays.toInt()} days")
    Text("Electronics runtime ${status.electronicsOperatingDays.toInt()} days")
    Text("Device response field ${status.rawDeviceErrorField} (meaning unverified)", style = MaterialTheme.typography.bodySmall)
}

private fun freshnessLabel(freshness: DeviceFreshness): String = when (freshness) {
    DeviceFreshness.UNKNOWN -> "Not refreshed"
    DeviceFreshness.LOADING -> "Loading"
    DeviceFreshness.FRESH -> "Current"
    DeviceFreshness.STALE -> "Last reading may be stale"
    DeviceFreshness.UNAVAILABLE -> "Unavailable"
}
