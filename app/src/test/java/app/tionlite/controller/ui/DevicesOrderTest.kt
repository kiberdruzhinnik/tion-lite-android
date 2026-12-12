package app.tionlite.controller.ui

import app.tionlite.controller.device.SavedTionLiteDevice
import org.junit.Assert.assertEquals
import org.junit.Test

class DevicesOrderTest {
    @Test
    fun resolvesSavedOrderAndAppendsDevicesMissingFromPreference() {
        val devices =
            listOf("A", "B", "C").map { identifier ->
                DeviceDashboardState(SavedTionLiteDevice(identifier, identifier))
            }

        val ordered = orderedDashboardDevices(devices, listOf("C", "A", "removed"))

        assertEquals(listOf("C", "A", "B"), ordered.map { it.savedDevice.bluetoothIdentifier })
    }
}
