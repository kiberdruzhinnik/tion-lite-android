package app.tionlite.controller.ble

import android.Manifest
import org.junit.Assert.assertEquals
import org.junit.Test

class BlePermissionPolicyTest {
    @Test
    fun api26To30RequireForegroundLocationForScan() {
        listOf(26, 28, 29, 30).forEach { api ->
            assertEquals(listOf(Manifest.permission.ACCESS_FINE_LOCATION), BlePermissionPolicy.scanPermissions(api))
            assertEquals(emptyList<String>(), BlePermissionPolicy.connectPermissions(api))
        }
    }

    @Test
    fun api31AndLaterUseNearbyDevicesAndLocationForCompatibleBleScanning() {
        listOf(31, 33, 35, 37).forEach { api ->
            assertEquals(
                listOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                ),
                BlePermissionPolicy.scanPermissions(api),
            )
            assertEquals(listOf(Manifest.permission.BLUETOOTH_CONNECT), BlePermissionPolicy.connectPermissions(api))
        }
    }
}
