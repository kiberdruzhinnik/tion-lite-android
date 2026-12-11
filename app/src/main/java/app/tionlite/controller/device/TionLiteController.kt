package app.tionlite.controller.device

import app.tionlite.controller.ble.BleOperationGate
import app.tionlite.controller.ble.BleOperationKind
import app.tionlite.controller.ble.TionLiteGattClient
import app.tionlite.controller.ble.TionLiteGattSession
import app.tionlite.controller.ble.withTionLiteGattSession
import app.tionlite.controller.protocol.TionLitePacketAssembler
import app.tionlite.controller.protocol.TionLitePacketFragmenter
import app.tionlite.controller.protocol.TionLiteProtocol
import app.tionlite.controller.protocol.TionLiteProtocolException
import app.tionlite.controller.protocol.TionLiteSettingChanges
import app.tionlite.controller.protocol.TionLiteStatus
import app.tionlite.controller.protocol.TionLiteStatusDecoder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import java.security.SecureRandom

private fun raiseOperationFailure(error: Throwable): Nothing = throw error

private const val RANDOM_BYTE_UPPER_BOUND_EXCLUSIVE = 0xFF

sealed class TionLiteOperationFailure(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

class TionLiteUnavailable(
    message: String,
    cause: Throwable? = null,
) : TionLiteOperationFailure(message, cause)

class TionLitePermissionFailure(
    message: String,
    cause: Throwable? = null,
) : TionLiteOperationFailure(message, cause)

class TionLiteOperationTimeout(
    message: String,
    cause: Throwable? = null,
) : TionLiteOperationFailure(message, cause)

class TionLiteProtocolFailure(
    message: String,
    cause: Throwable? = null,
) : TionLiteOperationFailure(message, cause)

class TionLiteVerificationMismatch(
    val requested: TionLiteSettingChanges,
    val actual: TionLiteStatus,
) : TionLiteOperationFailure("The breezer returned state that does not match the requested setting")

class TionLiteAmbiguousWriteTimeout(
    val requested: TionLiteSettingChanges,
    val actual: TionLiteStatus?,
    cause: Throwable,
) : TionLiteOperationFailure(
        if (actual == null) {
            "Write confirmation timed out and the breezer could not be read back"
        } else {
            "Write confirmation timed out; the breezer state was read back and does not match the request"
        },
        cause,
    )

fun interface TionLiteGattClientFactory {
    fun create(androidIdentifier: String): TionLiteGattClient
}

fun interface TionLiteEntropySource {
    fun nextByte(): Int
}

interface TionLiteDeviceOperations {
    suspend fun refresh(androidIdentifier: String): TionLiteStatus

    suspend fun set(
        androidIdentifier: String,
        changes: TionLiteSettingChanges,
    ): TionLiteStatus
}

/** Coordinates fresh status, merged writes, read-back verification, and bounded BLE sessions. */
class TionLiteController(
    private val clientFactory: TionLiteGattClientFactory,
    private val operationGate: BleOperationGate = BleOperationGate(),
    private val operationTimeoutMillis: Long = 30_000,
    private val verificationDelay: suspend (Long) -> Unit = { delay(it) },
    private val entropySource: TionLiteEntropySource = SecureTionLiteEntropy(),
) : TionLiteDeviceOperations {
    init {
        require(operationTimeoutMillis > 0) { "operation timeout must be positive" }
    }

    override suspend fun refresh(androidIdentifier: String): TionLiteStatus =
        operationGate.runExclusive(BleOperationKind.REFRESH, androidIdentifier) {
            refreshWithinGate(androidIdentifier)
        }

    override suspend fun set(
        androidIdentifier: String,
        changes: TionLiteSettingChanges,
    ): TionLiteStatus =
        operationGate.runExclusive(BleOperationKind.CONTROL, androidIdentifier) {
            setWithinGate(androidIdentifier, changes)
        }

    private suspend fun setWithinGate(
        androidIdentifier: String,
        changes: TionLiteSettingChanges,
    ): TionLiteStatus {
        require(changes != TionLiteSettingChanges()) { "at least one setting must be changed" }
        var phase = SetPhase.FRESH_STATUS
        return try {
            withTionLiteGattSession(clientFactory.create(androidIdentifier), operationTimeoutMillis) {
                val current = readStatus()
                val requested = TionLiteStatusDecoder.merge(current, changes)
                val entropy = deterministicEntropy()
                val frame =
                    TionLiteProtocol.encodeSetRequest(
                        requested = requested,
                        currentHeaterTemperatureC = current.targetSupplyAirTemperatureC,
                        currentFanSpeed = current.fanSpeed,
                        entropy = entropy,
                    )

                phase = SetPhase.COMMAND_WRITE
                TionLitePacketFragmenter.fragment(frame).forEach { packet -> write(packet) }

                phase = SetPhase.COMMAND_RESPONSE
                awaitResponse(TionLitePacketAssembler(entropy.requestId.map(Int::toByte).toByteArray()))

                phase = SetPhase.VERIFICATION
                verificationDelay(VERIFICATION_DELAY_MILLIS)
                val actual = readStatus()
                if (!matches(actual, changes)) raiseOperationFailure(TionLiteVerificationMismatch(changes, actual))
                actual
            }
        } catch (error: CancellationException) {
            if (error !is TimeoutCancellationException) raiseOperationFailure(error)
            if (phase !in setOf(SetPhase.COMMAND_WRITE, SetPhase.COMMAND_RESPONSE)) {
                raiseOperationFailure(TionLiteOperationTimeout("Tion Lite setting operation timed out", error))
            }

            val actual =
                try {
                    refreshWithinGate(androidIdentifier)
                } catch (recoveryFailure: CancellationException) {
                    raiseOperationFailure(recoveryFailure)
                } catch (recoveryFailure: TionLiteOperationFailure) {
                    raiseOperationFailure(TionLiteAmbiguousWriteTimeout(changes, null, recoveryFailure))
                }
            if (matches(actual, changes)) {
                actual
            } else {
                raiseOperationFailure(TionLiteAmbiguousWriteTimeout(changes, actual, error))
            }
        } catch (error: TionLiteOperationFailure) {
            raiseOperationFailure(error)
        } catch (error: TionLiteProtocolException) {
            raiseOperationFailure(classify(error))
        } catch (error: SecurityException) {
            raiseOperationFailure(classify(error))
        } catch (error: IllegalStateException) {
            raiseOperationFailure(classify(error))
        }
    }

    private suspend fun TionLiteGattSession.readStatus(): TionLiteStatus {
        write(TionLiteProtocol.encodeStatusRequest())
        val response = awaitResponse(TionLitePacketAssembler(STATUS_REQUEST_ID))
        return TionLiteStatusDecoder.decode(response.payload)
    }

    private suspend fun refreshWithinGate(androidIdentifier: String): TionLiteStatus =
        try {
            withTionLiteGattSession(clientFactory.create(androidIdentifier), operationTimeoutMillis) {
                readStatus()
            }
        } catch (error: CancellationException) {
            if (error is TimeoutCancellationException) {
                raiseOperationFailure(TionLiteOperationTimeout("Tion Lite status request timed out", error))
            }
            raiseOperationFailure(error)
        } catch (error: TionLiteOperationFailure) {
            raiseOperationFailure(error)
        } catch (error: TionLiteProtocolException) {
            raiseOperationFailure(classify(error))
        } catch (error: SecurityException) {
            raiseOperationFailure(classify(error))
        } catch (error: IllegalStateException) {
            raiseOperationFailure(classify(error))
        }

    private fun matches(
        actual: TionLiteStatus,
        changes: TionLiteSettingChanges,
    ): Boolean =
        (changes.power == null || actual.power == changes.power) &&
            (changes.fanSpeed == null || (actual.fanSpeed == changes.fanSpeed && actual.power)) &&
            (
                changes.targetSupplyAirTemperatureC == null ||
                    actual.targetSupplyAirTemperatureC == changes.targetSupplyAirTemperatureC
            ) &&
            (changes.heaterEnabled == null || actual.heaterEnabled == changes.heaterEnabled) &&
            (changes.light == null || actual.light == changes.light) &&
            (changes.sound == null || actual.sound == changes.sound)

    private fun deterministicEntropy(): TionLiteProtocol.SetRequestEntropy =
        TionLiteProtocol.SetRequestEntropy(
            commandByte = entropySource.nextByte(),
            requestId = List(REQUEST_ID_LENGTH) { entropySource.nextByte() },
            commandId = List(REQUEST_ID_LENGTH) { entropySource.nextByte() },
        )

    private fun classify(error: Throwable): TionLiteOperationFailure =
        when (error) {
            is TionLiteOperationFailure -> error
            is TionLiteProtocolException -> TionLiteProtocolFailure(error.message ?: "Malformed Tion Lite response", error)
            is SecurityException -> TionLitePermissionFailure("Bluetooth permission is missing", error)
            is TimeoutCancellationException -> TionLiteOperationTimeout("Tion Lite operation timed out", error)
            else -> TionLiteUnavailable(error.message ?: "Tion Lite device is unavailable", error)
        }

    private enum class SetPhase { FRESH_STATUS, COMMAND_WRITE, COMMAND_RESPONSE, VERIFICATION }

    private companion object {
        const val REQUEST_ID_LENGTH = 4
        const val VERIFICATION_DELAY_MILLIS = 500L
        val STATUS_REQUEST_ID = byteArrayOf(0x0D, 0xD7.toByte(), 0x1F, 0x8F.toByte())
    }
}

private class SecureTionLiteEntropy : TionLiteEntropySource {
    private val random = SecureRandom()

    override fun nextByte(): Int = random.nextInt(RANDOM_BYTE_UPPER_BOUND_EXCLUSIVE)
}
