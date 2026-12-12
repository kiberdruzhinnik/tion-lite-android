package app.tionlite.controller.device

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class DeviceMappingException(
    message: String,
) : IllegalArgumentException(message)

interface SavedDeviceSource {
    val devices: Flow<List<SavedTionLiteDevice>>
}

interface DeviceMappingOperations : SavedDeviceSource {
    val deviceOrder: Flow<List<String>>

    suspend fun reorderDevices(identifiers: List<String>)

    suspend fun add(
        name: String,
        bluetoothIdentifier: String,
    ): SavedTionLiteDevice

    suspend fun rename(
        bluetoothIdentifier: String,
        name: String,
    ): SavedTionLiteDevice

    suspend fun remap(
        oldIdentifier: String,
        newIdentifier: String,
    ): SavedTionLiteDevice

    suspend fun remove(bluetoothIdentifier: String)
}

/** Local mapping management; the injected probe must complete a valid Lite status exchange. */
class DeviceRepository(
    private val storage: DeviceStorage,
    private val testCommunication: suspend (String) -> Boolean,
) : DeviceMappingOperations {
    private val mutationMutex = Mutex()
    override val devices = storage.devices
    override val deviceOrder: Flow<List<String>> =
        combine(storage.devices, storage.deviceOrder) { saved, preferred ->
            resolveOrder(saved, preferred)
        }

    override suspend fun reorderDevices(identifiers: List<String>) {
        mutationMutex.withLock {
            val current = storage.devices.first().map { it.bluetoothIdentifier }
            require(identifiers.size == current.size && identifiers.toSet() == current.toSet()) {
                "Device order must contain every saved identifier exactly once"
            }
            storage.replaceDeviceOrder(identifiers)
        }
    }

    override suspend fun add(
        name: String,
        bluetoothIdentifier: String,
    ): SavedTionLiteDevice =
        mutationMutex.withLock {
            val normalizedName = normalizeName(name)
            val normalizedId = normalizeIdentifier(bluetoothIdentifier)
            val existing = storage.devices.first()
            rejectDuplicate(existing, normalizedId)
            verifyCommunication(normalizedId)

            val saved = SavedTionLiteDevice(normalizedName, normalizedId)
            storage.replace(existing + saved)
            saved
        }

    override suspend fun rename(
        bluetoothIdentifier: String,
        name: String,
    ): SavedTionLiteDevice =
        mutationMutex.withLock {
            val id = normalizeIdentifier(bluetoothIdentifier)
            val normalizedName = normalizeName(name)
            val existing = storage.devices.first()
            val index = existing.indexOfFirst { it.bluetoothIdentifier == id }
            if (index < 0) throw DeviceMappingException("No saved device uses identifier $id")
            val renamed = existing[index].copy(name = normalizedName)
            storage.replace(existing.toMutableList().also { it[index] = renamed })
            renamed
        }

    override suspend fun remap(
        oldIdentifier: String,
        newIdentifier: String,
    ): SavedTionLiteDevice =
        mutationMutex.withLock {
            val oldId = normalizeIdentifier(oldIdentifier)
            val newId = normalizeIdentifier(newIdentifier)
            val existing = storage.devices.first()
            val index = existing.indexOfFirst { it.bluetoothIdentifier == oldId }
            if (index < 0) throw DeviceMappingException("No saved device uses identifier $oldId")
            rejectDuplicate(existing.filterIndexed { position, _ -> position != index }, newId)
            verifyCommunication(newId)

            val remapped = existing[index].copy(bluetoothIdentifier = newId)
            storage.replace(existing.toMutableList().also { it[index] = remapped }) { order ->
                order?.map { if (it == oldId) newId else it }
            }
            remapped
        }

    override suspend fun remove(bluetoothIdentifier: String) =
        mutationMutex.withLock {
            val id = normalizeIdentifier(bluetoothIdentifier)
            val existing = storage.devices.first()
            if (existing.none { it.bluetoothIdentifier == id }) {
                throw DeviceMappingException("No saved device uses identifier $id")
            }
            // This removes only local DataStore data; it does not call Android's bond management APIs.
            storage.replace(existing.filterNot { it.bluetoothIdentifier == id }) { order ->
                order?.filterNot { it == id }
            }
        }

    private suspend fun verifyCommunication(identifier: String) {
        if (!testCommunication(identifier)) {
            throw DeviceMappingException("Tion Lite status communication test failed for $identifier")
        }
    }

    private fun rejectDuplicate(
        devices: List<SavedTionLiteDevice>,
        identifier: String,
    ) {
        val duplicate = devices.firstOrNull { it.bluetoothIdentifier == identifier }
        if (duplicate != null) {
            throw DeviceMappingException("Identifier is already assigned to '${duplicate.name}'")
        }
    }

    private fun normalizeName(name: String): String =
        name.trim().also {
            if (it.isEmpty()) throw DeviceMappingException("Device name cannot be empty")
        }

    private fun normalizeIdentifier(identifier: String): String =
        identifier.trim().uppercase().also {
            if (it.isEmpty()) throw DeviceMappingException("Bluetooth identifier cannot be empty")
        }

    private fun resolveOrder(
        saved: List<SavedTionLiteDevice>,
        preferred: List<String>?,
    ): List<String> {
        val identifiers = saved.map { it.bluetoothIdentifier }
        val current = identifiers.toSet()
        val retained = preferred.orEmpty().filter { it in current }.distinct()
        return retained + identifiers.filterNot { it in retained }
    }
}
