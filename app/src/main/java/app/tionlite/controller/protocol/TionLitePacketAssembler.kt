package app.tionlite.controller.protocol

/** A complete protocol response with the transport header and opaque trailer removed. */
data class TionLiteResponse(
    val requestId: ByteArray,
    val payload: ByteArray,
    val frame: ByteArray,
)

class TionLiteProtocolException(
    message: String,
) : IllegalArgumentException(message)

private fun protocolError(message: String): Nothing = throw TionLiteProtocolException(message)

/** Splits encoded frames using the Python library's marker plus 19-byte payload convention. */
object TionLitePacketFragmenter {
    fun fragment(frame: ByteArray): List<ByteArray> {
        if (frame.isEmpty()) throw TionLiteProtocolException("cannot fragment an empty frame")
        if (frame.size <= MAX_PACKET_SIZE) {
            val packet = frame.copyOf()
            packet[0] = SINGLE.toByte()
            return listOf(packet)
        }

        val body = frame.copyOfRange(1, frame.size)
        val chunks = body.asList().chunked(MAX_PACKET_SIZE - 1)
        return chunks.mapIndexed { index, chunk ->
            val marker =
                when (index) {
                    0 -> FIRST
                    chunks.lastIndex -> END
                    else -> MIDDLE
                }
            byteArrayOf(marker.toByte()) + chunk.toByteArray()
        }
    }

    private const val SINGLE = 0x80
    private const val FIRST = 0x00
    private const val MIDDLE = 0x40
    private const val END = 0xC0
    private const val MAX_PACKET_SIZE = 20
}

/** Reassembles the marker-based 20-byte BLE notifications used by Tion Lite. */
class TionLitePacketAssembler(
    private val expectedRequestId: ByteArray? = null,
) {
    private var assembled: MutableList<Byte>? = null

    init {
        require(expectedRequestId == null || expectedRequestId.size == REQUEST_ID_LENGTH) {
            "expected request identifier must contain four bytes"
        }
    }

    /** Adds one BLE notification. Returns a response only when a complete frame is validated. */
    fun accept(packet: ByteArray): TionLiteResponse? {
        if (packet.isEmpty()) protocolError("empty BLE packet")
        if (packet.size > MAX_BLE_PACKET_SIZE) {
            protocolError("BLE packet exceeds $MAX_BLE_PACKET_SIZE bytes")
        }

        return when (packet[PACKET_MARKER_OFFSET].toInt() and UNSIGNED_BYTE_MASK) {
            SINGLE -> acceptSingle(packet)
            FIRST -> acceptFirst(packet)
            MIDDLE -> acceptContinuation(packet, isFinal = false)
            END -> acceptContinuation(packet, isFinal = true)
            else -> protocolError("unknown packet marker 0x${packet[PACKET_MARKER_OFFSET].hexByte()}")
        }
    }

    fun reset() {
        assembled = null
    }

    private fun acceptSingle(packet: ByteArray): TionLiteResponse {
        if (assembled != null) protocolError("single packet interrupted a fragmented frame")
        if (packet.size < LENGTH_FIELD_SIZE) protocolError("single packet is missing its length byte")
        return validateFrame(packet)
    }

    private fun acceptFirst(packet: ByteArray): TionLiteResponse? {
        if (assembled != null) protocolError("new frame started before prior frame completed")
        if (packet.size < LENGTH_FIELD_SIZE) protocolError("first packet is missing its length byte")
        assembled = packet.toMutableList()
        validateDeclaredLengthIfComplete()
        return null
    }

    private fun acceptContinuation(
        packet: ByteArray,
        isFinal: Boolean,
    ): TionLiteResponse? {
        val target = assembled ?: protocolError("continuation received without a first packet")
        if (packet.size < LENGTH_FIELD_SIZE) protocolError("continuation packet contains no frame data")
        target.addAll(packet.drop(PACKET_MARKER_LENGTH))
        validateDeclaredLengthIfComplete()

        if (!isFinal) {
            val expectedLength = declaredFrameLength(target)
            if (target.size >= expectedLength) {
                protocolError("frame reached declared length before end marker")
            }
            return null
        }

        assembled = null
        return validateFrame(target.toByteArray())
    }

    private fun validateDeclaredLengthIfComplete() {
        val target = assembled ?: return
        val expected = declaredFrameLength(target)
        if (target.size > expected) {
            protocolError("assembled frame exceeds its declared length")
        }
    }

    private fun declaredFrameLength(frame: List<Byte>): Int {
        if (frame.size < LENGTH_FIELD_SIZE) protocolError("frame is missing its length byte")
        // The Python library's size field counts every frame byte after the initial marker.
        return (frame[FRAME_LENGTH_OFFSET].toInt() and UNSIGNED_BYTE_MASK) + LENGTH_FIELD_BYTES
    }

    private fun validateFrame(frame: ByteArray): TionLiteResponse {
        if (frame.size < MIN_FRAME_SIZE) protocolError("frame is shorter than header and trailer")
        if ((frame[PACKET_MARKER_OFFSET].toInt() and UNSIGNED_BYTE_MASK) !in setOf(SINGLE, FIRST)) {
            protocolError("assembled frame has an invalid starting marker")
        }

        val expectedLength = declaredFrameLength(frame.asList())
        if (frame.size != expectedLength) {
            protocolError("frame length ${frame.size} does not match declared length $expectedLength")
        }
        if ((frame[MAGIC_OFFSET].toInt() and UNSIGNED_BYTE_MASK) != MAGIC) {
            protocolError("invalid Tion Lite magic byte")
        }

        val requestId = frame.copyOfRange(REQUEST_ID_OFFSET, REQUEST_ID_OFFSET + REQUEST_ID_LENGTH)
        if (expectedRequestId != null && !requestId.contentEquals(expectedRequestId)) {
            protocolError("response request identifier does not match the active request")
        }

        // The final two bytes are retained in frame but remain opaque; their CRC meaning is unknown.
        return TionLiteResponse(
            requestId = requestId,
            payload = frame.copyOfRange(HEADER_LENGTH, frame.size - TRAILER_LENGTH),
            frame = frame,
        )
    }

    private fun Byte.hexByte(): String = "%02x".format(toInt() and UNSIGNED_BYTE_MASK)

    private companion object {
        const val SINGLE = 0x80
        const val FIRST = 0x00
        const val MIDDLE = 0x40
        const val END = 0xC0
        const val MAGIC = 0x3A
        const val LENGTH_FIELD_SIZE = 2
        const val PACKET_MARKER_LENGTH = 1
        const val LENGTH_FIELD_BYTES = 1
        const val FRAME_LENGTH_OFFSET = 1
        const val PACKET_MARKER_OFFSET = 0
        const val MAGIC_OFFSET = 3
        const val UNSIGNED_BYTE_MASK = 0xFF
        const val HEADER_LENGTH = 15
        const val REQUEST_ID_OFFSET = 7
        const val REQUEST_ID_LENGTH = 4
        const val TRAILER_LENGTH = 2
        const val MIN_FRAME_SIZE = HEADER_LENGTH + TRAILER_LENGTH
        const val MAX_BLE_PACKET_SIZE = 20
    }
}
