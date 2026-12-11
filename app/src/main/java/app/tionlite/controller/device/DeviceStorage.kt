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

    suspend fun replace(devices: List<SavedTionLiteDevice>) {
        dataStore.edit { preferences ->
            preferences[DEVICES_KEY] = json.encodeToString(devices)
        }
    }

    companion object {
        fun from(context: Context): DeviceStorage = DeviceStorage(context.applicationContext.savedDevicesDataStore)

        private val DEVICES_KEY = stringPreferencesKey("saved_devices_json")
    }
}
