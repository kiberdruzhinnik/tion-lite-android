package app.tionlite.controller.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import app.tionlite.controller.ble.BlePermissionPolicy
import app.tionlite.controller.ble.DiscoveredTionLiteDevice
import app.tionlite.controller.device.SavedTionLiteDevice

private val SettingsButtonShape = RoundedCornerShape(8.dp)
private val SettingsButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)

@Composable
fun DeviceSettingsScreen(
    savedDevices: List<SavedTionLiteDevice>,
    state: DeviceSettingsState,
    onScan: () -> Unit,
    onPermissionDenied: () -> Unit,
    onAdd: (String, String) -> Unit,
    onRename: (String, String) -> Unit,
    onRemap: (String, String) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showPermissionHelp by remember { mutableStateOf(state.permissionDenied) }
    LaunchedEffect(state.permissionDenied) { showPermissionHelp = state.permissionDenied }
    var selectedSavedIdentifier by remember(savedDevices) {
        mutableStateOf(savedDevices.firstOrNull()?.bluetoothIdentifier)
    }
    var mappingMenuExpanded by remember { mutableStateOf(false) }
    var pullRefreshScanRequested by remember { mutableStateOf(false) }
    val pullRefreshState = rememberPullToRefreshState()

    LaunchedEffect(state.scanning) {
        if (!state.scanning) pullRefreshScanRequested = false
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.all { it }) {
            showPermissionHelp = false
            onScan()
        } else {
            pullRefreshScanRequested = false
            showPermissionHelp = true
            onPermissionDenied()
        }
    }

    fun requestScan(fromPullToRefresh: Boolean = false) {
        if (fromPullToRefresh) pullRefreshScanRequested = true
        val required = BlePermissionPolicy.scanPermissions(Build.VERSION.SDK_INT)
        val missing = required.filter { context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) {
            showPermissionHelp = false
            onScan()
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    Column(modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = state.scanning && pullRefreshScanRequested,
            onRefresh = { if (!state.scanning) requestScan(fromPullToRefresh = true) },
            state = pullRefreshState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullRefreshState,
                    isRefreshing = state.scanning && pullRefreshScanRequested,
                    modifier = Modifier.align(Alignment.TopCenter).then(
                        if (state.scanning && pullRefreshScanRequested) {
                            Modifier.testTag("settings-pull-refresh-indicator")
                        } else {
                            Modifier
                        },
                    ),
                )
            },
            enabled = !state.scanning,
            modifier = Modifier.weight(1f).widthIn(max = 760.dp).fillMaxWidth()
                .align(Alignment.CenterHorizontally).testTag("settings-pull-refresh"),
        ) {
            LazyColumn(
            Modifier.fillMaxSize().testTag("device-settings-list"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
        ) {
            if (showPermissionHelp) {
                item {
                    PermissionHelpCard(
                        onOpenSettings = {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                },
                            )
                        },
                    )
                }
            }
            item {
                SectionCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("nearby-devices-card")) {
                    Column(Modifier.padding(16.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Nearby devices", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                            val buttonScanInProgress = state.scanning && !pullRefreshScanRequested
                            Button(
                                onClick = { requestScan() },
                                enabled = !state.scanning && state.workingIdentifier == null,
                                shape = SettingsButtonShape,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("scan-button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.alpha(0f).clearAndSetSemantics {},
                                    ) {
                                        Box(Modifier.size(18.dp))
                                        Text("Scanning…")
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (buttonScanInProgress) {
                                            CircularProgressIndicator(
                                                Modifier.size(18.dp).testTag("scan-progress-indicator"),
                                                strokeWidth = 2.dp,
                                            )
                                        } else {
                                            Icon(
                                                painter = painterResource(app.tionlite.controller.R.drawable.ic_bluetooth),
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp).testTag("scan-icon"),
                                            )
                                        }
                                        Text(if (state.scanning) "Scanning…" else "Scan", Modifier.testTag("scan-label"))
                                    }
                                }
                            }
                        }
                        val showScanFeedback = state.errorMessage != null ||
                            state.message != null ||
                            (state.hasScanned && state.discoveredDevices.isEmpty())
                        if (showScanFeedback) Spacer(Modifier.height(10.dp))
                        state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                        if (state.hasScanned && state.discoveredDevices.isEmpty() && state.errorMessage == null) {
                            Text("No compatible Tion Lite devices found. Try scanning again.", Modifier.testTag("no-scan-results"))
                            if (state.nearbyBluetoothDevices.isEmpty()) {
                                Text("Android returned no nearby BLE advertisements. Check that Location is enabled in phone settings, close other BLE apps, and scan again.")
                            } else {
                                Spacer(Modifier.height(8.dp))
                                Text("Other nearby devices reported by Android", style = MaterialTheme.typography.titleSmall)
                                state.nearbyBluetoothDevices.take(12).forEach { nearby ->
                                    Text("${nearby.displayName} · ${nearby.identifier} · RSSI ${nearby.rssi} dBm", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            if (state.discoveredDevices.isNotEmpty()) {
                item {
                    Text(
                        "${state.discoveredDevices.size} compatible device${if (state.discoveredDevices.size == 1) "" else "s"} found",
                        Modifier.padding(horizontal = 20.dp),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(state.discoveredDevices, key = { "found-${it.identifier}" }) { found ->
                    DiscoveredDeviceCard(
                        device = found,
                        savedDevices = savedDevices,
                        selectedSavedIdentifier = selectedSavedIdentifier,
                        onSelectedSavedIdentifier = { selectedSavedIdentifier = it },
                        mappingMenuExpanded = mappingMenuExpanded,
                        onMappingMenuExpandedChange = { mappingMenuExpanded = it },
                        busy = state.workingIdentifier == found.identifier,
                        canRemap = selectedSavedIdentifier != null,
                        onAdd = { name -> onAdd(found.identifier, name) },
                        onRemap = { selectedSavedIdentifier?.let { onRemap(it, found.identifier) } },
                    )
                }
            }

            if (savedDevices.isNotEmpty()) {
                item {
                    Text("Saved devices", Modifier.padding(horizontal = 20.dp, vertical = 4.dp), style = MaterialTheme.typography.titleLarge)
                }
                items(savedDevices, key = { "saved-${it.bluetoothIdentifier}" }) { device ->
                    SavedDeviceCard(
                        device = device,
                        busy = state.workingIdentifier == device.bluetoothIdentifier,
                        onRename = { onRename(device.bluetoothIdentifier, it) },
                        onRemove = { onRemove(device.bluetoothIdentifier) },
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
        }
    }
}

@Composable
private fun PermissionHelpCard(onOpenSettings: () -> Unit) {
    SectionCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("permission-help")) {
        Column(Modifier.padding(16.dp)) {
            Text("Bluetooth permission needed", style = MaterialTheme.typography.titleMedium)
            Text("Allow Nearby devices and Location while scanning. Android and EMUI may require both for BLE discovery.")
            TextButton(
                onClick = onOpenSettings,
                shape = SettingsButtonShape,
                contentPadding = SettingsButtonPadding,
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text("Open app permission settings") }
        }
    }
}

@Composable
private fun SavedDeviceCard(
    device: SavedTionLiteDevice,
    busy: Boolean,
    onRename: (String) -> Unit,
    onRemove: () -> Unit,
) {
    var name by remember(device.bluetoothIdentifier, device.name) { mutableStateOf(device.name) }
    SectionCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${device.name} · Tion Lite", style = MaterialTheme.typography.titleMedium)
                    Text(device.bluetoothIdentifier, style = MaterialTheme.typography.bodySmall)
                }
                Icon(
                    painter = painterResource(app.tionlite.controller.R.drawable.ic_airflow),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                        .testTag("saved-device-icon-${device.bluetoothIdentifier}")
                        .semantics { contentDescription = "${device.name} device" },
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Device name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("rename-field-${device.bluetoothIdentifier}"),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = !busy,
                    onClick = { onRename(name) },
                    shape = SettingsButtonShape,
                    contentPadding = SettingsButtonPadding,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Rename") }
                OutlinedButton(
                    enabled = !busy,
                    onClick = onRemove,
                    shape = SettingsButtonShape,
                    contentPadding = SettingsButtonPadding,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Remove mapping") }
            }
        }
    }
}

@Composable
private fun DiscoveredDeviceCard(
    device: DiscoveredTionLiteDevice,
    savedDevices: List<SavedTionLiteDevice>,
    selectedSavedIdentifier: String?,
    onSelectedSavedIdentifier: (String) -> Unit,
    mappingMenuExpanded: Boolean,
    onMappingMenuExpandedChange: (Boolean) -> Unit,
    busy: Boolean,
    canRemap: Boolean,
    onAdd: (String) -> Unit,
    onRemap: () -> Unit,
) {
    var name by remember(device.identifier) {
        mutableStateOf(device.displayName.takeIf { it.isNotBlank() && it != "Unknown Tion Lite" } ?: "Tion Lite")
    }
    SectionCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(
                device.displayName,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("discovered-device-name-${device.identifier}"),
            )
            Text("${device.identifier} · RSSI ${device.rssi} dBm", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Room name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (savedDevices.isNotEmpty()) {
                Text("Map to saved room", Modifier.padding(top = 4.dp, bottom = 4.dp), style = MaterialTheme.typography.labelLarge)
                BoxedMappingSelector(
                    savedDevices = savedDevices,
                    selectedIdentifier = selectedSavedIdentifier,
                    expanded = mappingMenuExpanded,
                    onExpandedChange = onMappingMenuExpandedChange,
                    onSelected = {
                        onSelectedSavedIdentifier(it)
                        onMappingMenuExpandedChange(false)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !busy && name.isNotBlank(),
                    onClick = { onAdd(name) },
                    shape = SettingsButtonShape,
                    contentPadding = SettingsButtonPadding,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(if (busy) "Testing…" else "Test and add")
                }
                if (canRemap) {
                    OutlinedButton(
                        enabled = !busy,
                        onClick = onRemap,
                        shape = SettingsButtonShape,
                        contentPadding = SettingsButtonPadding,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("remap-room-button"),
                    ) { Text("Remap room") }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}

@Composable
private fun BoxedMappingSelector(
    savedDevices: List<SavedTionLiteDevice>,
    selectedIdentifier: String?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.layout.Box(modifier) {
        OutlinedButton(
            onClick = { onExpandedChange(true) },
            shape = SettingsButtonShape,
            contentPadding = SettingsButtonPadding,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(savedDevices.firstOrNull { it.bluetoothIdentifier == selectedIdentifier }?.name ?: "Select")
        }
        DropdownMenu(expanded, onDismissRequest = { onExpandedChange(false) }) {
            savedDevices.forEach { device ->
                DropdownMenuItem(text = { Text(device.name) }, onClick = { onSelected(device.bluetoothIdentifier) })
            }
        }
    }
}
