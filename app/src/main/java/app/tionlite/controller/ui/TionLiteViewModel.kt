package app.tionlite.controller.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tionlite.controller.ble.ActiveBleOperation
import app.tionlite.controller.ble.BleOperationGate
import app.tionlite.controller.ble.DiscoveredTionLiteDevice
import app.tionlite.controller.ble.TionLiteScanner
import app.tionlite.controller.device.DeviceMappingOperations
import app.tionlite.controller.device.SavedDeviceSource
import app.tionlite.controller.device.SavedTionLiteDevice
import app.tionlite.controller.device.TionLiteDeviceOperations
import app.tionlite.controller.device.TionLiteGroupController
import app.tionlite.controller.device.TionLiteGroupResult
import app.tionlite.controller.protocol.TionLiteSettingChanges
import app.tionlite.controller.protocol.TionLiteStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DeviceFreshness { UNKNOWN, LOADING, FRESH, STALE, UNAVAILABLE }
enum class DeviceAction { IDLE, REFRESHING, APPLYING }

data class DeviceDashboardState(
    val savedDevice: SavedTionLiteDevice,
    val confirmedStatus: TionLiteStatus? = null,
    val freshness: DeviceFreshness = DeviceFreshness.UNKNOWN,
    val action: DeviceAction = DeviceAction.IDLE,
    val pendingChanges: TionLiteSettingChanges? = null,
    val lastSuccessfulRefreshMillis: Long? = null,
    val errorMessage: String? = null,
)

data class TionLiteDashboardState(
    val devices: List<DeviceDashboardState> = emptyList(),
    val activeBleOperation: ActiveBleOperation? = null,
    val groupOperationRunning: Boolean = false,
    val groupResult: TionLiteGroupResult? = null,
    val settings: DeviceSettingsState = DeviceSettingsState(),
)

data class DeviceSettingsState(
    val scanning: Boolean = false,
    val hasScanned: Boolean = false,
    val discoveredDevices: List<DiscoveredTionLiteDevice> = emptyList(),
    val nearbyBluetoothDevices: List<DiscoveredTionLiteDevice> = emptyList(),
    val workingIdentifier: String? = null,
    val message: String? = null,
    val errorMessage: String? = null,
    val permissionDenied: Boolean = false,
)

class TionLiteViewModel(
    private val savedDevices: SavedDeviceSource,
    private val deviceOperations: TionLiteDeviceOperations,
    private val groupController: TionLiteGroupController,
    operationGate: BleOperationGate,
    private val deviceScanner: TionLiteScanner? = null,
    private val deviceMappings: DeviceMappingOperations? = null,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val mutableState = MutableStateFlow(TionLiteDashboardState())
    val state: StateFlow<TionLiteDashboardState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(savedDevices.devices, operationGate.activeOperation) { devices, operation -> devices to operation }
                .collect { (devices, operation) ->
                    mutableState.update { old ->
                        val previous = old.devices.associateBy { it.savedDevice.bluetoothIdentifier }
                        old.copy(
                            devices = devices.map { saved ->
                                previous[saved.bluetoothIdentifier]?.copy(savedDevice = saved)
                                    ?: DeviceDashboardState(saved)
                            },
                            activeBleOperation = operation,
                        )
                    }
                }
        }
    }

    fun refreshDevice(identifier: String): Job = viewModelScope.launch {
        updateDevice(identifier) {
            it.copy(
                freshness = if (it.confirmedStatus == null) DeviceFreshness.LOADING else DeviceFreshness.STALE,
                action = DeviceAction.REFRESHING,
                errorMessage = null,
            )
        }
        try {
            val status = deviceOperations.refresh(identifier)
            updateDevice(identifier) {
                it.copy(
                    confirmedStatus = status,
                    freshness = DeviceFreshness.FRESH,
                    action = DeviceAction.IDLE,
                    pendingChanges = null,
                    lastSuccessfulRefreshMillis = nowMillis(),
                    errorMessage = null,
                )
            }
        } catch (cancelled: CancellationException) {
            markFailed(identifier, cancelled.message ?: "Refresh cancelled")
            throw cancelled
        } catch (failure: Exception) {
            markFailed(identifier, failure.message ?: "Refresh failed")
        }
    }

    fun setDevice(identifier: String, changes: TionLiteSettingChanges): Job = viewModelScope.launch {
        updateDevice(identifier) {
            it.copy(
                freshness = if (it.confirmedStatus == null) DeviceFreshness.LOADING else DeviceFreshness.STALE,
                action = DeviceAction.APPLYING,
                pendingChanges = changes,
                errorMessage = null,
            )
        }
        try {
            val status = deviceOperations.set(identifier, changes)
            updateDevice(identifier) {
                it.copy(
                    confirmedStatus = status,
                    freshness = DeviceFreshness.FRESH,
                    action = DeviceAction.IDLE,
                    pendingChanges = null,
                    lastSuccessfulRefreshMillis = nowMillis(),
                    errorMessage = null,
                )
            }
        } catch (cancelled: CancellationException) {
            markFailed(identifier, cancelled.message ?: "Setting operation cancelled")
            throw cancelled
        } catch (failure: Exception) {
            markFailed(identifier, failure.message ?: "Setting operation failed")
        }
    }

    fun refreshAll(): Job = runGroupOperation(DeviceAction.REFRESHING, null) { groupController.refreshAll() }

    fun setAll(changes: TionLiteSettingChanges): Job =
        runGroupOperation(DeviceAction.APPLYING, changes) { groupController.applyToAll(changes) }

    fun scanForDevices(): Job = viewModelScope.launch {
        mutableState.update {
            it.copy(
                settings = it.settings.copy(
                    scanning = true,
                    hasScanned = false,
                    discoveredDevices = emptyList(),
                    nearbyBluetoothDevices = emptyList(),
                    message = null,
                    errorMessage = null,
                    permissionDenied = false,
                ),
            )
        }
        try {
            val found = requireNotNull(deviceScanner) { "Bluetooth scanner is unavailable" }.scanFor(10_000)
            val compatible = found.filter { it.isCompatible }
            val otherNearby = found.filterNot { it.isCompatible }
            mutableState.update { current ->
                current.copy(
                    settings = current.settings.copy(
                        scanning = false,
                        hasScanned = true,
                        discoveredDevices = compatible,
                        nearbyBluetoothDevices = otherNearby,
                        message = if (compatible.isEmpty()) "No compatible Tion Lite devices found" else null,
                    ),
                )
            }
        } catch (cancelled: CancellationException) {
            mutableState.update { it.copy(settings = it.settings.copy(scanning = false)) }
            throw cancelled
        } catch (failure: Exception) {
            mutableState.update {
                it.copy(settings = it.settings.copy(scanning = false, hasScanned = true, errorMessage = failure.message ?: "Scan failed"))
            }
        }
    }

    fun permissionDenied() {
        mutableState.update {
            it.copy(settings = it.settings.copy(permissionDenied = true, errorMessage = "Bluetooth permission is required to scan and connect"))
        }
    }

    fun addDiscoveredDevice(identifier: String, name: String): Job = mappingOperation(identifier) {
        requireNotNull(deviceMappings) { "Device storage is unavailable" }.add(name, identifier)
        "Device saved after a successful communication test"
    }

    fun renameDevice(identifier: String, name: String): Job = mappingOperation(identifier) {
        requireNotNull(deviceMappings) { "Device storage is unavailable" }.rename(identifier, name)
        "Device renamed"
    }

    fun remapDevice(oldIdentifier: String, newIdentifier: String): Job = mappingOperation(newIdentifier) {
        requireNotNull(deviceMappings) { "Device storage is unavailable" }.remap(oldIdentifier, newIdentifier)
        "Device remapped after a successful communication test"
    }

    fun removeDevice(identifier: String): Job = mappingOperation(identifier) {
        requireNotNull(deviceMappings) { "Device storage is unavailable" }.remove(identifier)
        "Saved mapping removed; Bluetooth bond left intact"
    }

    private fun mappingOperation(identifier: String, operation: suspend () -> String): Job = viewModelScope.launch {
        mutableState.update { it.copy(settings = it.settings.copy(workingIdentifier = identifier, message = null, errorMessage = null)) }
        try {
            val message = operation()
            mutableState.update {
                it.copy(settings = it.settings.copy(workingIdentifier = null, message = message, errorMessage = null))
            }
        } catch (cancelled: CancellationException) {
            mutableState.update { it.copy(settings = it.settings.copy(workingIdentifier = null)) }
            throw cancelled
        } catch (failure: Exception) {
            mutableState.update {
                it.copy(settings = it.settings.copy(workingIdentifier = null, errorMessage = failure.message ?: "Device mapping failed"))
            }
        }
    }

    private fun runGroupOperation(
        action: DeviceAction,
        pendingChanges: TionLiteSettingChanges?,
        operation: suspend () -> TionLiteGroupResult,
    ): Job = viewModelScope.launch {
        mutableState.update { current ->
            current.copy(
                groupOperationRunning = true,
                groupResult = null,
                devices = current.devices.map {
                    it.copy(
                        freshness = if (it.confirmedStatus == null) DeviceFreshness.LOADING else DeviceFreshness.STALE,
                        action = action,
                        pendingChanges = pendingChanges,
                        errorMessage = null,
                    )
                },
            )
        }
        try {
            val result = operation()
            val resultById = result.devices.associateBy { it.device.bluetoothIdentifier }
            mutableState.update { current ->
                current.copy(
                    groupOperationRunning = false,
                    groupResult = result,
                    devices = current.devices.map { device ->
                        val operationResult = resultById[device.savedDevice.bluetoothIdentifier]
                            ?: return@map device.copy(action = DeviceAction.IDLE)
                        if (operationResult.succeeded) {
                            device.copy(
                                confirmedStatus = operationResult.status,
                                freshness = DeviceFreshness.FRESH,
                                action = DeviceAction.IDLE,
                                pendingChanges = null,
                                lastSuccessfulRefreshMillis = nowMillis(),
                                errorMessage = null,
                            )
                        } else {
                            device.copy(
                                freshness = if (device.confirmedStatus == null) DeviceFreshness.UNAVAILABLE else DeviceFreshness.STALE,
                                action = DeviceAction.IDLE,
                                pendingChanges = null,
                                errorMessage = operationResult.failure?.message,
                            )
                        }
                    },
                )
            }
        } catch (cancelled: CancellationException) {
            mutableState.update { current ->
                current.copy(
                    groupOperationRunning = false,
                    devices = current.devices.map { it.copy(action = DeviceAction.IDLE) },
                )
            }
            throw cancelled
        } catch (failure: Exception) {
            mutableState.update { current ->
                current.copy(
                    groupOperationRunning = false,
                    devices = current.devices.map {
                        it.copy(
                            freshness = if (it.confirmedStatus == null) DeviceFreshness.UNAVAILABLE else DeviceFreshness.STALE,
                            action = DeviceAction.IDLE,
                            pendingChanges = null,
                            errorMessage = failure.message ?: "Group operation failed",
                        )
                    },
                )
            }
        }
    }

    private fun markFailed(identifier: String, message: String) {
        updateDevice(identifier) {
            it.copy(
                freshness = if (it.confirmedStatus == null) DeviceFreshness.UNAVAILABLE else DeviceFreshness.STALE,
                action = DeviceAction.IDLE,
                pendingChanges = null,
                errorMessage = message,
            )
        }
    }

    private inline fun updateDevice(
        identifier: String,
        crossinline transform: (DeviceDashboardState) -> DeviceDashboardState,
    ) {
        mutableState.update { current ->
            current.copy(devices = current.devices.map { device ->
                if (device.savedDevice.bluetoothIdentifier == identifier) transform(device) else device
            })
        }
    }
}
