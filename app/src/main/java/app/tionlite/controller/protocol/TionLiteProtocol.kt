package app.tionlite.controller.protocol

/** Pure JVM protocol encoder for Tion Lite request frames. */
object TionLiteProtocol {
    const val SERVICE_UUID = "98f00001-3788-83ea-453e-f52244709ddb"
    const val WRITE_UUID = "98f00002-3788-83ea-453e-f52244709ddb"
    const val NOTIFY_UUID = "98f00003-3788-83ea-453e-f52244709ddb"

    private const val MAGIC = 0x3A
    private const val SINGLE_PACKET = 0x80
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
            require(requestId.size == 4) { "requestId must contain four bytes" }
            require(commandId.size == 4) { "commandId must contain four bytes" }
            listOf(commandByte).plus(requestId).plus(commandId).forEach(::requireByte)
        }
    }

    /** Encodes the fixed status request emitted by tion_btle.TionLite. */
    fun encodeStatusRequest(): ByteArray = byteArrayOf(
        b(SINGLE_PACKET), b(0x10), b(0x00), b(MAGIC), b(0x02),
        b(0x32), b(0x12),
        *STATUS_REQUEST_ID.map(::b).toByteArray(),
        b(0x48), b(0xD3), b(0xC3), b(0x1A),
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
        require(requested.targetTemperatureC in 0..25) {
            "target temperature must be between 0 and 25 °C"
        }
        require(requested.fanSpeed in 0..6) { "fan speed must be between 0 and 6" }
        require(currentHeaterTemperatureC in 0..255) { "current temperature is not an unsigned byte" }
        require(currentFanSpeed in 0..255) { "current fan speed is not an unsigned byte" }

        val flags = (if (requested.power) 1 else 0) or
            (if (requested.sound) 1 shl 1 else 0) or
            (if (requested.light) 1 shl 2 else 0) or
            (if (requested.heater) 1 shl 4 else 0)
        val mode = if (currentHeaterTemperatureC > 0 || currentFanSpeed > 0) 0x02 else 0x01

        return byteArrayOf(
            b(0x00), b(0x1E), b(0x00), b(MAGIC), b(entropy.commandByte),
            b(0x30), b(0x12),
            *entropy.requestId.map(::b).toByteArray(),
            *entropy.commandId.map(::b).toByteArray(),
            b(flags), b(0x00), b(mode),
            b(requested.targetTemperatureC), b(requested.fanSpeed),
            b(0x0A), b(0x14), b(0x19), b(0x02), b(0x04), b(0x06),
            b(0x60), b(0x00), b(0x00),
            *TRAILER,
        )
    }

    private fun requireByte(value: Int) {
        require(value in 0..0xFF) { "value $value is outside unsigned byte range" }
    }

    private fun b(value: Int): Byte {
        requireByte(value)
        return value.toByte()
    }
}
