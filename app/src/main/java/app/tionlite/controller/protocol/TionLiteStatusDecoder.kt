package app.tionlite.controller.protocol

/** Decoded Tion Lite data fields; day values mirror the Python library's seconds-to-days conversion. */
data class TionLiteStatus(
    val power: Boolean,
    val sound: Boolean,
    val light: Boolean,
    val filterReplacementRequired: Boolean,
    val co2AutoControl: Boolean,
    val heaterEnabled: Boolean,
    val heaterPresent: Boolean,
    val modeCode: Int,
    val targetSupplyAirTemperatureC: Int,
    val fanSpeed: Int,
    val intakeAirTemperatureC: Int,
    val outletAirTemperatureC: Int,
    val electronicsTemperatureC: Int,
    val electronicsOperatingSeconds: Long,
    val filterCounterSeconds: Long,
    val deviceOperatingSeconds: Long,
    val rawDeviceErrorField: Int,
) {
    val mode: String
        get() = when (modeCode) {
            0 -> "recirculation"
            1 -> "mixed"
            else -> "outside"
        }

    val estimatedHeatingActivity: Boolean
        get() = heaterEnabled &&
            targetSupplyAirTemperatureC - intakeAirTemperatureC > 3 &&
            outletAirTemperatureC > intakeAirTemperatureC

    val electronicsOperatingDays: Double get() = electronicsOperatingSeconds / SECONDS_PER_DAY
    val remainingFilterCounterDays: Double get() = filterCounterSeconds / SECONDS_PER_DAY
    val deviceOperatingDays: Double get() = deviceOperatingSeconds / SECONDS_PER_DAY

    private companion object {
        const val SECONDS_PER_DAY = 86_400.0
    }
}

/** Nullable fields represent settings the user did not change. */
data class TionLiteSettingChanges(
    val power: Boolean? = null,
    val fanSpeed: Int? = null,
    val targetSupplyAirTemperatureC: Int? = null,
    val heaterEnabled: Boolean? = null,
    val light: Boolean? = null,
    val sound: Boolean? = null,
)

object TionLiteStatusDecoder {
    private const val MIN_STATUS_PAYLOAD_SIZE = 29

    /** Decodes the status payload after transport header and trailer removal. */
    fun decode(payload: ByteArray): TionLiteStatus {
        if (payload.size < MIN_STATUS_PAYLOAD_SIZE) {
            throw TionLiteProtocolException(
                "status payload is ${payload.size} bytes; at least $MIN_STATUS_PAYLOAD_SIZE are required",
            )
        }

        val flags = payload.u8(0)
        val status = TionLiteStatus(
            power = flags.bit(0),
            sound = flags.bit(1),
            light = flags.bit(2),
            filterReplacementRequired = flags.bit(4),
            co2AutoControl = flags.bit(5),
            heaterEnabled = flags.bit(6),
            heaterPresent = flags.bit(7),
            modeCode = payload.u8(2),
            targetSupplyAirTemperatureC = payload.u8(3),
            fanSpeed = payload.u8(4),
            intakeAirTemperatureC = payload.signed8(5),
            outletAirTemperatureC = payload.signed8(6),
            electronicsTemperatureC = payload.u8(7),
            electronicsOperatingSeconds = payload.unsignedLittleEndian(8, 3),
            filterCounterSeconds = payload.unsignedLittleEndian(16, 4),
            deviceOperatingSeconds = payload.unsignedLittleEndian(20, 4),
            rawDeviceErrorField = payload.u8(28),
        )

        if (status.targetSupplyAirTemperatureC !in 0..25) {
            throw TionLiteProtocolException("target temperature ${status.targetSupplyAirTemperatureC} is outside 0..25 °C")
        }
        if (status.fanSpeed !in 0..6) {
            throw TionLiteProtocolException("fan speed ${status.fanSpeed} is outside 0..6")
        }
        return status
    }

    /** Merges a requested setting change over fresh status while preserving all other controls. */
    fun merge(current: TionLiteStatus, changes: TionLiteSettingChanges): TionLiteProtocol.Settings {
        changes.fanSpeed?.let { require(it in 1..6) { "requested fan speed must be between 1 and 6" } }
        changes.targetSupplyAirTemperatureC?.let {
            require(it in 0..25) { "requested target temperature must be between 0 and 25 °C" }
        }

        return TionLiteProtocol.Settings(
            power = changes.power ?: if (changes.fanSpeed != null) true else current.power,
            sound = changes.sound ?: current.sound,
            light = changes.light ?: current.light,
            heater = changes.heaterEnabled ?: current.heaterEnabled,
            targetTemperatureC = changes.targetSupplyAirTemperatureC ?: current.targetSupplyAirTemperatureC,
            fanSpeed = changes.fanSpeed ?: current.fanSpeed,
        )
    }

    private fun ByteArray.u8(index: Int): Int = this[index].toInt() and 0xFF
    private fun ByteArray.signed8(index: Int): Int {
        val value = u8(index)
        return if (value < 0x80) value else value - 0x100
    }

    private fun ByteArray.unsignedLittleEndian(offset: Int, width: Int): Long {
        var value = 0L
        repeat(width) { index ->
            value = value or (u8(offset + index).toLong() shl (index * 8))
        }
        return value
    }

    private fun Int.bit(index: Int): Boolean = (this and (1 shl index)) != 0
}
