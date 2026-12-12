package app.tionlite.controller.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tionlite.controller.ble.ActiveBleOperation
import app.tionlite.controller.ble.BleOperationGate
import app.tionlite.controller.ble.DiscoveredTionLiteDevice
import app.tionlite.controller.ble.TionLiteScanner
import app.tionlite.controller.device.DeviceMappingException
import app.tionlite.controller.device.DeviceMappingOperations
import app.tionlite.controller.device.SavedDeviceSource
import app.tionlite.controller.device.SavedTionLiteDevice
import app.tionlite.controller.device.TionLiteDeviceOperations
import app.tionlite.controller.device.TionLiteGroupController
import app.tionlite.controller.device.TionLiteGroupResult
import app.tionlite.controller.device.TionLiteOperationFailure
import app.tionlite.controller.protocol.TionLiteSettingChanges
import app.tionlite.controller.protocol.TionLiteStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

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
    val deviceOrder: List<String> = emptyList(),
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
            combine(
                savedDevices.devices,
                operationGate.activeOperation,
                deviceMappings?.deviceOrder ?: flowOf(emptyList()),
            ) { devices, operation, order -> Triple(devices, operation, order) }
                .collect { (devices, operation, order) ->
                    mutableState.update { old ->
                        val previous = old.devices.associateBy { it.savedDevice.bluetoothIdentifier }
                        old.copy(
                            devices =
                                devices.map { saved ->
                                    previous[saved.bluetoothIdentifier]?.copy(savedDevice = saved)
                                        ?: DeviceDashboardState(saved)
                                },
                            deviceOrder = order,
                            activeBleOperation = operation,
                        )
                    }
                }
        }
    }

    val reorderDevices: (List<String>) -> Unit = { identifiers ->
        deviceMappings?.let { mappings ->
            viewModelScope.launch { mappings.reorderDevices(identifiers) }
        }
    }

    fun refreshDevice(identifier: String): Job =
        viewModelScope.launch {
            mutableState.updateDevice(identifier) {
                it.copy(
                    freshness = if (it.confirmedStatus == null) DeviceFreshness.LOADING else DeviceFreshness.STALE,
                    action = DeviceAction.REFRESHING,
                    errorMessage = null,
                )
            }
            try {
                val status = deviceOperations.refresh(identifier)
                mutableState.updateDevice(identifier) {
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
                mutableState.markFailed(identifier, cancelled.message ?: "Refresh cancelled")
                throw cancelled
            } catch (failure: TionLiteOperationFailure) {
                mutableState.markFailed(identifier, failure.message ?: "Refresh failed")
            }
        }

    fun setDevice(
        identifier: String,
        changes: TionLiteSettingChanges,
    ): Job =
        viewModelScope.launch {
            mutableState.updateDevice(identifier) {
                it.copy(
                    freshness = if (it.confirmedStatus == null) DeviceFreshness.LOADING else DeviceFreshness.STALE,
                    action = DeviceAction.APPLYING,
                    pendingChanges = changes,
                    errorMessage = null,
                )
            }
            try {
                val status = deviceOperations.set(identifier, changes)
                mutableState.updateDevice(identifier) {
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
                mutableState.markFailed(identifier, cancelled.message ?: "Setting operation cancelled")
                throw cancelled
            } catch (failure: TionLiteOperationFailure) {
                mutableState.markFailed(identifier, failure.message ?: "Setting operation failed")
            }
        }

    fun refreshAll(): Job = runGroupOperation(DeviceAction.REFRESHING, null) { groupController.refreshAll() }

    fun setAll(changes: TionLiteSettingChanges): Job = runGroupOperation(DeviceAction.APPLYING, changes) { groupController.applyToAll(changes) }

    fun scanForDevices(): Job =
        viewModelScope.launch {
            mutableState.update {
                it.copy(
                    settings =
                        it.settings.copy(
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
                        settings =
                            current.settings.copy(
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
            } catch (failure: SecurityException) {
                mutableState.update { current -> current.withScanFailure(failure.message ?: "Scan failed") }
            } catch (failure: IllegalStateException) {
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

    fun addDiscoveredDevice(
        identifier: String,
        name: String,
    ): Job =
        mappingOperation(viewModelScope, mutableState, deviceMappings, identifier) {
            requireNotNull(deviceMappings) { "Device storage is unavailable" }.add(name, identifier)
            "Device saved after a successful communication test"
        }

    fun renameDevice(
        identifier: String,
        name: String,
    ): Job =
        mappingOperation(viewModelScope, mutableState, deviceMappings, identifier) {
            requireNotNull(deviceMappings) { "Device storage is unavailable" }.rename(identifier, name)
            "Device renamed"
        }

    fun remapDevice(
        oldIdentifier: String,
        newIdentifier: String,
    ): Job =
        mappingOperation(viewModelScope, mutableState, deviceMappings, newIdentifier) {
            requireNotNull(deviceMappings) { "Device storage is unavailable" }.remap(oldIdentifier, newIdentifier)
            "Device remapped after a successful communication test"
        }

    fun removeDevice(identifier: String): Job =
        mappingOperation(viewModelScope, mutableState, deviceMappings, identifier) {
            requireNotNull(deviceMappings) { "Device storage is unavailable" }.remove(identifier)
            "Saved mapping removed; Bluetooth bond left intact"
        }

    private fun runGroupOperation(
        action: DeviceAction,
        pendingChanges: TionLiteSettingChanges?,
        operation: suspend () -> TionLiteGroupResult,
    ): Job =
        viewModelScope.launch {
            mutableState.update { it.withGroupOperationStarted(action, pendingChanges) }
            try {
                val result = operation()
                mutableState.update { it.withGroupResult(result, nowMillis()) }
            } catch (cancelled: CancellationException) {
                mutableState.update { it.withGroupOperationCancelled() }
                throw cancelled
            } catch (failure: IOException) {
                mutableState.update { it.withGroupOperationFailed(failure.message ?: "Group operation failed") }
            }
        }
}

private fun MutableStateFlow<TionLiteDashboardState>.markFailed(
    identifier: String,
    message: String,
) {
    updateDevice(identifier) {
        it.copy(
            freshness = if (it.confirmedStatus == null) DeviceFreshness.UNAVAILABLE else DeviceFreshness.STALE,
            action = DeviceAction.IDLE,
            pendingChanges = null,
            errorMessage = message,
        )
    }
}

private inline fun MutableStateFlow<TionLiteDashboardState>.updateDevice(
    identifier: String,
    crossinline transform: (DeviceDashboardState) -> DeviceDashboardState,
) {
    update { current ->
        current.copy(
            devices =
                current.devices.map { device ->
                    if (device.savedDevice.bluetoothIdentifier == identifier) transform(device) else device
                },
        )
    }
}

private fun mappingOperation(
    scope: CoroutineScope,
    state: MutableStateFlow<TionLiteDashboardState>,
    deviceMappings: DeviceMappingOperations?,
    identifier: String,
    operation: suspend () -> String,
): Job =
    scope.launch {
        state.update { it.copy(settings = it.settings.copy(workingIdentifier = identifier, message = null, errorMessage = null)) }
        try {
            val message = operation()
            state.update { it.copy(settings = it.settings.copy(workingIdentifier = null, message = message, errorMessage = null)) }
        } catch (cancelled: CancellationException) {
            state.update { it.copy(settings = it.settings.copy(workingIdentifier = null)) }
            throw cancelled
        } catch (failure: DeviceMappingException) {
            state.update { it.copy(settings = it.settings.copy(workingIdentifier = null, errorMessage = failure.message ?: "Device mapping failed")) }
        } catch (failure: TionLiteOperationFailure) {
            state.update { it.copy(settings = it.settings.copy(workingIdentifier = null, errorMessage = failure.message ?: "Device mapping failed")) }
        }
    }

private fun TionLiteDashboardState.withGroupOperationStarted(
    action: DeviceAction,
    pendingChanges: TionLiteSettingChanges?,
): TionLiteDashboardState =
    copy(
        groupOperationRunning = true,
        groupResult = null,
        devices =
            devices.map { device ->
                device.copy(
                    freshness = if (device.confirmedStatus == null) DeviceFreshness.LOADING else DeviceFreshness.STALE,
                    action = action,
                    pendingChanges = pendingChanges,
                    errorMessage = null,
                )
            },
    )

private fun TionLiteDashboardState.withGroupResult(
    result: TionLiteGroupResult,
    nowMillis: Long,
): TionLiteDashboardState {
    val resultById = result.devices.associateBy { it.device.bluetoothIdentifier }
    return copy(
        groupOperationRunning = false,
        groupResult = result,
        devices =
            devices.map { device ->
                val operationResult =
                    resultById[device.savedDevice.bluetoothIdentifier]
                        ?: return@map device.copy(action = DeviceAction.IDLE)
                if (operationResult.succeeded) {
                    device.copy(
                        confirmedStatus = operationResult.status,
                        freshness = DeviceFreshness.FRESH,
                        action = DeviceAction.IDLE,
                        pendingChanges = null,
                        lastSuccessfulRefreshMillis = nowMillis,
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

private fun TionLiteDashboardState.withGroupOperationCancelled(): TionLiteDashboardState =
    copy(
        groupOperationRunning = false,
        devices = devices.map { it.copy(action = DeviceAction.IDLE) },
    )

private fun TionLiteDashboardState.withGroupOperationFailed(message: String): TionLiteDashboardState =
    copy(
        groupOperationRunning = false,
        devices =
            devices.map { device ->
                device.copy(
                    freshness = if (device.confirmedStatus == null) DeviceFreshness.UNAVAILABLE else DeviceFreshness.STALE,
                    action = DeviceAction.IDLE,
                    pendingChanges = null,
                    errorMessage = message,
                )
            },
    )

private fun TionLiteDashboardState.withScanFailure(message: String): TionLiteDashboardState =
    copy(settings = settings.copy(scanning = false, hasScanned = true, errorMessage = message))
