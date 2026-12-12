package app.tionlite.controller.device

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

@Serializable
enum class DeviceModel {
    TION_LITE,
}

@Serializable
data class SavedTionLiteDevice(
    val name: String,
    /** Android BluetoothDevice.address; never a macOS CoreBluetooth UUID. */
    val bluetoothIdentifier: String,
    val model: DeviceModel = DeviceModel.TION_LITE,
)

private val Context.savedDevicesDataStore by preferencesDataStore(name = "tion_lite_devices")

/** JSON-backed Preferences DataStore adapter, injectable with a file-backed store in JVM tests. */
class DeviceStorage(
    private val dataStore: DataStore<Preferences>,
    private val json: Json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        },
) {
    val devices: Flow<List<SavedTionLiteDevice>> =
        dataStore.data.map { preferences ->
            val serialized = preferences[DEVICES_KEY] ?: return@map emptyList()
            try {
                json.decodeFromString<List<SavedTionLiteDevice>>(serialized)
            } catch (error: SerializationException) {
                throw IllegalStateException("Saved device mappings could not be decoded", error)
            }
        }

    val deviceOrder: Flow<List<String>?> =
        dataStore.data.map { preferences ->
            preferences[DEVICE_ORDER_KEY]?.let { serialized ->
                try {
                    json.decodeFromString<List<String>>(serialized)
                } catch (error: SerializationException) {
                    throw IllegalStateException("Saved device order could not be decoded", error)
                }
            }
        }

    suspend fun replace(
        devices: List<SavedTionLiteDevice>,
        transformDeviceOrder: (List<String>?) -> List<String>? = { it },
    ) {
        dataStore.edit { preferences ->
            preferences[DEVICES_KEY] = json.encodeToString(devices)
            val order = decodeDeviceOrder(preferences[DEVICE_ORDER_KEY])
            val updatedOrder = transformDeviceOrder(order)
            if (updatedOrder == null) {
                preferences -= DEVICE_ORDER_KEY
            } else {
                preferences[DEVICE_ORDER_KEY] = json.encodeToString(updatedOrder)
            }
        }
    }

    suspend fun replaceDeviceOrder(order: List<String>?) {
        dataStore.edit { preferences ->
            if (order == null) {
                preferences -= DEVICE_ORDER_KEY
            } else {
                preferences[DEVICE_ORDER_KEY] = json.encodeToString(order)
            }
        }
    }

    private fun decodeDeviceOrder(serialized: String?): List<String>? =
        serialized?.let {
            try {
                json.decodeFromString<List<String>>(it)
            } catch (error: SerializationException) {
                throw IllegalStateException("Saved device order could not be decoded", error)
            }
        }

    companion object {
        fun from(context: Context): DeviceStorage = DeviceStorage(context.applicationContext.savedDevicesDataStore)

        private val DEVICES_KEY = stringPreferencesKey("saved_devices_json")
        private val DEVICE_ORDER_KEY = stringPreferencesKey("device_order_json")
    }
}
