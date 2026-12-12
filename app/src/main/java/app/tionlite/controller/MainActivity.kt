package app.tionlite.controller

import android.bluetooth.BluetoothManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.rememberNavController
import app.tionlite.controller.ble.AndroidTionLiteGattClient
import app.tionlite.controller.ble.BleOperationGate
import app.tionlite.controller.ble.BlePermissionPolicy
import app.tionlite.controller.ble.BleScanner
import app.tionlite.controller.device.DeviceRepository
import app.tionlite.controller.device.DeviceStorage
import app.tionlite.controller.device.TionLiteController
import app.tionlite.controller.device.TionLiteGattClientFactory
import app.tionlite.controller.device.TionLiteGroupController
import app.tionlite.controller.ui.DashboardScreen
import app.tionlite.controller.ui.DeviceSettingsScreen
import app.tionlite.controller.ui.DevicesScreen
import app.tionlite.controller.ui.TionLiteTheme
import app.tionlite.controller.ui.TionLiteViewModel

class MainActivity : ComponentActivity() {
    private lateinit var deviceRepository: DeviceRepository
    private lateinit var viewModel: TionLiteViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initializeViewModel()
        setContent { ActivityContent() }
    }

    private fun initializeViewModel() {
        val operationGate = BleOperationGate()
        val scanner = BleScanner(this, operationGate)
        val clientFactory =
            TionLiteGattClientFactory { identifier ->
                val adapter =
                    getSystemService(BluetoothManager::class.java)?.adapter
                        ?: error("Bluetooth is unavailable on this phone")
                AndroidTionLiteGattClient(this, adapter.getRemoteDevice(identifier))
            }
        val controller = TionLiteController(clientFactory, operationGate)
        deviceRepository =
            DeviceRepository(DeviceStorage.from(this)) { identifier ->
                controller.refresh(identifier)
                true
            }
        val groupController = TionLiteGroupController(deviceRepository.devices, controller)
        val factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(TionLiteViewModel::class.java))
                    return TionLiteViewModel(
                        deviceRepository,
                        controller,
                        groupController,
                        operationGate,
                        scanner,
                        deviceRepository,
                    ) as T
                }
            }
        viewModel = ViewModelProvider(this, factory)[TionLiteViewModel::class.java]
    }

    @androidx.compose.runtime.Composable
    private fun ActivityContent() {
        TionLiteTheme {
            Surface(modifier = Modifier.fillMaxSize()) {
                val navController = rememberNavController()
                val state by viewModel.state.collectAsState()
                AppNavigationContent(
                    viewModel = viewModel,
                    navController = navController,
                    state = state,
                    withConnectPermission = connectPermissionAction(navController),
                    openSettings = { navController.navigate("settings") { launchSingleTop = true } },
                )
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun connectPermissionAction(navController: androidx.navigation.NavHostController): ((() -> Unit) -> Unit) {
        var pendingBleAction by remember { mutableStateOf<(() -> Unit)?>(null) }
        val launcher =
            rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
                if (results.values.all { it }) {
                    pendingBleAction?.invoke()
                    pendingBleAction = null
                } else {
                    pendingBleAction = null
                    viewModel.permissionDenied()
                    navController.navigate("settings")
                }
            }
        return { action ->
            val missing =
                BlePermissionPolicy
                    .connectPermissions(Build.VERSION.SDK_INT)
                    .filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
            if (missing.isEmpty()) {
                action()
            } else {
                pendingBleAction = action
                launcher.launch(missing.toTypedArray())
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun AppNavigationContent(
    viewModel: TionLiteViewModel,
    navController: androidx.navigation.NavHostController,
    state: app.tionlite.controller.ui.TionLiteDashboardState,
    withConnectPermission: ((() -> Unit) -> Unit),
    openSettings: () -> Unit,
) {
    MainNavigation(
        navController = navController,
        homeContent = {
            DashboardScreen(
                state = state,
                onRefreshAll = { withConnectPermission { viewModel.refreshAll() } },
                onSetAll = { changes -> withConnectPermission { viewModel.setAll(changes) } },
                onOpenSettings = openSettings,
            )
        },
        devicesContent = {
            DevicesScreen(
                state = state,
                onRefresh = { id -> withConnectPermission { viewModel.refreshDevice(id) } },
                onSet = { id, changes -> withConnectPermission { viewModel.setDevice(id, changes) } },
                onOpenSettings = openSettings,
                onRefreshAll = { withConnectPermission { viewModel.refreshAll() } },
                onReorder = viewModel::reorderDevices,
            )
        },
        settingsContent = { SettingsContent(state, viewModel) },
    )
}

@androidx.compose.runtime.Composable
private fun SettingsContent(
    state: app.tionlite.controller.ui.TionLiteDashboardState,
    viewModel: TionLiteViewModel,
) {
    DeviceSettingsScreen(
        savedDevices = state.devices.map { it.savedDevice },
        state = state.settings,
        onScan = { viewModel.scanForDevices() },
        onPermissionDenied = viewModel::permissionDenied,
        onAdd = { id, name -> viewModel.addDiscoveredDevice(id, name) },
        onRename = { id, name -> viewModel.renameDevice(id, name) },
        onRemap = { oldId, newId -> viewModel.remapDevice(oldId, newId) },
        onRemove = { viewModel.removeDevice(it) },
    )
}
