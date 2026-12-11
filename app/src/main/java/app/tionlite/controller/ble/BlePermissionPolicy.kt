package app.tionlite.controller.ble

import android.Manifest
import android.os.Build

/** Runtime permission requirements for foreground BLE scan and connection operations. */
object BlePermissionPolicy {
    fun scanPermissions(apiLevel: Int): List<String> =
        if (apiLevel >= Build.VERSION_CODES.S) {
            listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION,
            )
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    fun connectPermissions(apiLevel: Int): List<String> =
        if (apiLevel >= Build.VERSION_CODES.S) {
            listOf(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            emptyList()
        }
}
