package app.tionlite.controller

import android.bluetooth.BluetoothManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import app.tionlite.controller.ble.AndroidTionLiteGattClient
import app.tionlite.controller.ble.BleScanner
import app.tionlite.controller.ble.BleOperationGate
import app.tionlite.controller.ble.BlePermissionPolicy
import app.tionlite.controller.device.DeviceRepository
import app.tionlite.controller.device.DeviceStorage
import app.tionlite.controller.device.TionLiteController
import app.tionlite.controller.device.TionLiteGattClientFactory
import app.tionlite.controller.device.TionLiteGroupController
import app.tionlite.controller.ui.DashboardScreen
import app.tionlite.controller.ui.DevicesScreen
import app.tionlite.controller.ui.DeviceSettingsScreen
import app.tionlite.controller.ui.TionLiteViewModel
import app.tionlite.controller.ui.TionLiteTheme

class MainActivity : ComponentActivity() {
    private lateinit var deviceRepository: DeviceRepository
    private lateinit var viewModel: TionLiteViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val operationGate = BleOperationGate()
        val scanner = BleScanner(this, operationGate)
        val clientFactory = TionLiteGattClientFactory { identifier ->
            val adapter = getSystemService(BluetoothManager::class.java)?.adapter
                ?: error("Bluetooth is unavailable on this phone")
            AndroidTionLiteGattClient(this, adapter.getRemoteDevice(identifier))
        }
        val controller = TionLiteController(clientFactory, operationGate)
        deviceRepository = DeviceRepository(DeviceStorage.from(this)) { identifier ->
            controller.refresh(identifier)
            true
        }
        val groupController = TionLiteGroupController(deviceRepository.devices, controller)
        val factory = object : ViewModelProvider.Factory {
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

        setContent {
            TionLiteTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val navController = rememberNavController()
                    val state by viewModel.state.collectAsState()
                    var pendingBleAction by remember { mutableStateOf<(() -> Unit)?>(null) }
                    val connectPermissionLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.RequestMultiplePermissions(),
                    ) { results ->
                        if (results.values.all { it }) {
                            pendingBleAction?.invoke()
                            pendingBleAction = null
                        } else {
                            pendingBleAction = null
                            viewModel.permissionDenied()
                            navController.navigate("settings")
                        }
                    }
                    val withConnectPermission: ((() -> Unit) -> Unit) = { action ->
                        val missing = BlePermissionPolicy.connectPermissions(Build.VERSION.SDK_INT)
                            .filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
                        if (missing.isEmpty()) action()
                        else {
                            pendingBleAction = action
                            connectPermissionLauncher.launch(missing.toTypedArray())
                        }
                    }
                    val backStackEntry by navController.currentBackStackEntryAsState()
                    val selectedRoute = backStackEntry?.destination?.route ?: "home"
                    val openSettings = { navigateTo(navController, "settings") }
                    BoxWithConstraints(
                        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
                    ) {
                        val expanded = maxWidth >= 600.dp
                        Scaffold(
                            bottomBar = {
                                if (!expanded) {
                                    NavigationBar {
                                        AppDestination.entries.forEach { destination ->
                                            NavigationBarItem(
                                                selected = selectedRoute == destination.route,
                                                onClick = { navigateTo(navController, destination.route) },
                                                icon = { Icon(painterResource(destination.iconRes), contentDescription = null, modifier = Modifier.clearAndSetSemantics { }) },
                                                label = { Text(destination.label) },
                                                alwaysShowLabel = true,
                                            )
                                        }
                                    }
                                }
                            }
                        ) { contentPadding ->
                            Box(Modifier.fillMaxSize().padding(contentPadding)) {
                                NavHost(
                                    navController = navController,
                                    startDestination = "home",
                                    modifier = Modifier.fillMaxSize().padding(start = if (expanded) 80.dp else 0.dp),
                                ) {
                                    composable("home") {
                                        DashboardScreen(
                                            state = state,
                                            onRefreshAll = { withConnectPermission { viewModel.refreshAll() } },
                                            onSetAll = { changes -> withConnectPermission { viewModel.setAll(changes) } },
                                            onOpenSettings = openSettings,
                                        )
                                    }
                                    composable("devices") {
                                        DevicesScreen(
                                            state = state,
                                            onRefresh = { id -> withConnectPermission { viewModel.refreshDevice(id) } },
                                            onSet = { id, changes -> withConnectPermission { viewModel.setDevice(id, changes) } },
                                            onOpenSettings = openSettings,
                                            onRefreshAll = { withConnectPermission { viewModel.refreshAll() } },
                                        )
                                    }
                                    composable("settings") { SettingsContent(state, viewModel) }
                                }
                                if (expanded) {
                                    NavigationRail(Modifier.align(Alignment.CenterStart)) {
                                        AppDestination.entries.forEach { destination ->
                                            NavigationRailItem(
                                                selected = selectedRoute == destination.route,
                                                onClick = { navigateTo(navController, destination.route) },
                                                icon = { Icon(painterResource(destination.iconRes), contentDescription = null, modifier = Modifier.clearAndSetSemantics { }) },
                                                label = { Text(destination.label) },
                                                alwaysShowLabel = true,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun navigateTo(navController: androidx.navigation.NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private enum class AppDestination(val route: String, val label: String, val iconRes: Int) {
    Home("home", "Home", R.drawable.ic_home_outline),
    Devices("devices", "Devices", R.drawable.ic_airflow),
    Settings("settings", "Settings", R.drawable.ic_tune),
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
