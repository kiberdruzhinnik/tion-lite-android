package app.tionlite.controller.protocol

/** Pure JVM protocol encoder for Tion Lite request frames. */
object TionLiteProtocol {
    const val SERVICE_UUID = "98f00001-3788-83ea-453e-f52244709ddb"
    const val WRITE_UUID = "98f00002-3788-83ea-453e-f52244709ddb"
    const val NOTIFY_UUID = "98f00003-3788-83ea-453e-f52244709ddb"

    private const val MAGIC = 0x3A
    private const val SINGLE_PACKET = 0x80
    private const val STATUS_REQUEST_SIZE = 4
    private const val COMMAND_STATUS_REQUEST = 0x10
    private const val RESERVED_STATUS_BYTE = 0x00
    private const val PROTOCOL_VERSION = 0x02
    private const val STATUS_REQUEST_COMMAND = 0x32
    private const val STATUS_REQUEST_TYPE = 0x12
    private const val STATUS_REQUEST_TRAILER_1 = 0x48
    private const val STATUS_REQUEST_TRAILER_2 = 0xD3
    private const val STATUS_REQUEST_TRAILER_3 = 0xC3
    private const val STATUS_REQUEST_TRAILER_4 = 0x1A
    private const val MIN_TARGET_TEMPERATURE = 0
    private const val MAX_TARGET_TEMPERATURE = 25
    private const val MIN_FAN_SPEED = 0
    private const val MAX_FAN_SPEED = 6
    private const val MIN_UNSIGNED_BYTE = 0
    private const val MAX_UNSIGNED_BYTE = 0xFF
    private const val FLAG_POWER = 1
    private const val FLAG_SOUND = 1 shl 1
    private const val FLAG_LIGHT = 1 shl 2
    private const val FLAG_HEATER = 1 shl 4
    private const val MODE_ACTIVE = 0x02
    private const val MODE_IDLE = 0x01
    private const val SET_REQUEST_LENGTH = 0x1E
    private const val SET_REQUEST_COMMAND = 0x30
    private const val SET_REQUEST_TYPE = 0x12
    private const val SET_REQUEST_RESERVED_BYTE = 0x00
    private const val SET_REQUEST_DELAY = 0x0A
    private const val SET_REQUEST_TEMP_LIMIT = 0x14
    private const val SET_REQUEST_MAX_TEMP = 0x19
    private const val SET_REQUEST_FAN_STEP = 0x04
    private const val SET_REQUEST_FAN_LIMIT = 0x06
    private const val SET_REQUEST_OPTIONS = 0x60
    private val TRAILER = byteArrayOf(0xBB.toByte(), 0xAA.toByte())
    private val STATUS_REQUEST_ID = intArrayOf(0x0D, 0xD7, 0x1F, 0x8F)

    data class Settings(
        val power: Boolean,
        val sound: Boolean,
        val light: Boolean,
        val heater: Boolean,
        val targetTemperatureC: Int,
        val fanSpeed: Int,
    )

    /** Random bytes used in set frames; injectable so the codec is deterministic in tests. */
    data class SetRequestEntropy(
        val commandByte: Int,
        val requestId: List<Int>,
        val commandId: List<Int>,
    ) {
        init {
            require(requestId.size == STATUS_REQUEST_SIZE) { "requestId must contain four bytes" }
            require(commandId.size == STATUS_REQUEST_SIZE) { "commandId must contain four bytes" }
            listOf(commandByte).plus(requestId).plus(commandId).forEach(::requireByte)
        }
    }

    /** Encodes the fixed status request emitted by tion_btle.TionLite. */
    fun encodeStatusRequest(): ByteArray =
        byteArrayOf(
            b(SINGLE_PACKET),
            b(COMMAND_STATUS_REQUEST),
            b(RESERVED_STATUS_BYTE),
            b(MAGIC),
            b(PROTOCOL_VERSION),
            b(STATUS_REQUEST_COMMAND),
            b(STATUS_REQUEST_TYPE),
            *STATUS_REQUEST_ID.map(::b).toByteArray(),
            b(STATUS_REQUEST_TRAILER_1),
            b(STATUS_REQUEST_TRAILER_2),
            b(STATUS_REQUEST_TRAILER_3),
            b(STATUS_REQUEST_TRAILER_4),
            *TRAILER,
        )

    /**
     * Encodes a set request before packet fragmentation. `currentHeaterTemperatureC` and
     * `currentFanSpeed` reproduce the Python library's mode-byte decision based on the
     * freshly decoded current status, not the requested values.
     */
    fun encodeSetRequest(
        requested: Settings,
        currentHeaterTemperatureC: Int,
        currentFanSpeed: Int,
        entropy: SetRequestEntropy,
    ): ByteArray {
        require(requested.targetTemperatureC in MIN_TARGET_TEMPERATURE..MAX_TARGET_TEMPERATURE) {
            "target temperature must be between 0 and 25 °C"
        }
        require(requested.fanSpeed in MIN_FAN_SPEED..MAX_FAN_SPEED) { "fan speed must be between 0 and 6" }
        require(currentHeaterTemperatureC in MIN_UNSIGNED_BYTE..MAX_UNSIGNED_BYTE) { "current temperature is not an unsigned byte" }
        require(currentFanSpeed in MIN_UNSIGNED_BYTE..MAX_UNSIGNED_BYTE) { "current fan speed is not an unsigned byte" }

        val flags =
            (if (requested.power) FLAG_POWER else 0) or
                (if (requested.sound) FLAG_SOUND else 0) or
                (if (requested.light) FLAG_LIGHT else 0) or
                (if (requested.heater) FLAG_HEATER else 0)
        val mode = if (currentHeaterTemperatureC > 0 || currentFanSpeed > 0) MODE_ACTIVE else MODE_IDLE

        return byteArrayOf(
            b(0x00),
            b(SET_REQUEST_LENGTH),
            b(0x00),
            b(MAGIC),
            b(entropy.commandByte),
            b(SET_REQUEST_COMMAND),
            b(SET_REQUEST_TYPE),
            *entropy.requestId.map(::b).toByteArray(),
            *entropy.commandId.map(::b).toByteArray(),
            b(flags),
            b(SET_REQUEST_RESERVED_BYTE),
            b(mode),
            b(requested.targetTemperatureC),
            b(requested.fanSpeed),
            b(SET_REQUEST_DELAY),
            b(SET_REQUEST_TEMP_LIMIT),
            b(SET_REQUEST_MAX_TEMP),
            b(PROTOCOL_VERSION),
            b(SET_REQUEST_FAN_STEP),
            b(SET_REQUEST_FAN_LIMIT),
            b(SET_REQUEST_OPTIONS),
            b(SET_REQUEST_RESERVED_BYTE),
            b(SET_REQUEST_RESERVED_BYTE),
            *TRAILER,
        )
    }

    private fun requireByte(value: Int) {
        require(value in MIN_UNSIGNED_BYTE..MAX_UNSIGNED_BYTE) { "value $value is outside unsigned byte range" }
    }

    private fun b(value: Int): Byte {
        requireByte(value)
        return value.toByte()
    }
}
