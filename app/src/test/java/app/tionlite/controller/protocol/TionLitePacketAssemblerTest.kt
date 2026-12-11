package app.tionlite.controller.protocol

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class TionLitePacketAssemblerTest {
    private val responsePayload =
        javaClass
            .getResourceAsStream("/tion-lite/reference-vectors.json")!!
            .bufferedReader()
            .use {
                Json
                    .parseToJsonElement(it.readText())
                    .jsonObject
                    .getValue("syntheticStatusResponse")
                    .jsonObject
                    .getValue("payloadHex")
                    .jsonPrimitive.content
                    .hexBytes()
            }
    private val requestId = byteArrayOf(0x0D, 0xD7.toByte(), 0x1F, 0x8F.toByte())

    @Test
    fun assemblesFirstMiddleAndEndPackets() {
        val frame = responseFrame(responsePayload, requestId)
        val assembler = TionLitePacketAssembler(requestId)
        val packets = fragment(frame)

        assertEquals(3, packets.size)
        assertEquals(20, packets.first().size)
        assertTrue(packets.all { it.size <= 20 })
        assertNull(assembler.accept(packets[0]))
        assertNull(assembler.accept(packets[1]))
        val result = assembler.accept(packets[2])!!

        assertArrayEquals(responsePayload, result.payload)
        assertArrayEquals(requestId, result.requestId)
        assertArrayEquals(frame, result.frame)
    }

    @Test
    fun acceptsSinglePacketResponse() {
        val frame = responseFrame(byteArrayOf(), requestId)
        frame[0] = 0x80.toByte()
        val result = TionLitePacketAssembler(requestId).accept(frame)!!

        assertArrayEquals(byteArrayOf(), result.payload)
    }

    @Test
    fun fragmentsSetRequestLikePythonReference() {
        val vector =
            javaClass
                .getResourceAsStream("/tion-lite/reference-vectors.json")!!
                .bufferedReader()
                .use {
                    Json
                        .parseToJsonElement(it.readText())
                        .jsonObject
                        .getValue("settingRequest")
                        .jsonObject
                        .getValue("encodedBeforeFragmentationHex")
                        .jsonPrimitive.content
                        .hexBytes()
                }
        val expected =
            javaClass
                .getResourceAsStream("/tion-lite/reference-vectors.json")!!
                .bufferedReader()
                .use {
                    Json
                        .parseToJsonElement(it.readText())
                        .jsonObject
                        .getValue("settingRequest")
                        .jsonObject
                        .getValue("fragmentsHex")
                        .jsonArray
                        .map { value -> value.jsonPrimitive.content.hexBytes() }
                }

        assertEquals(31, vector.size)
        assertEquals(2, expected.size)
        val actual = TionLitePacketFragmenter.fragment(vector)
        assertEquals(expected.size, actual.size)
        actual.zip(expected).forEach { (actualPacket, expectedPacket) ->
            assertArrayEquals(expectedPacket, actualPacket)
        }
    }

    @Test
    fun fragmentsAtSinglePacketBoundary() {
        val twenty = ByteArray(20) { it.toByte() }
        val single = TionLitePacketFragmenter.fragment(twenty).single()
        assertEquals(20, single.size)
        assertEquals(0x80, single[0].toInt() and 0xFF)

        val twentyOne = ByteArray(21) { it.toByte() }
        val split = TionLitePacketFragmenter.fragment(twentyOne)
        assertEquals(listOf(20, 2), split.map { it.size })
        assertEquals(0x00, split.first()[0].toInt() and 0xFF)
        assertEquals(0xC0, split.last()[0].toInt() and 0xFF)
    }

    @Test
    fun rejectsMiddlePacketBeforeFirst() =
        assertProtocolError("continuation received") {
            TionLitePacketAssembler().accept(byteArrayOf(0x40, 0x01))
        }

    @Test
    fun rejectsNotificationLargerThanTwentyBytes() =
        assertProtocolError("exceeds 20 bytes") {
            TionLitePacketAssembler().accept(ByteArray(21))
        }

    @Test
    fun rejectsTruncatedFinalFrame() =
        assertProtocolError("does not match declared length") {
            val frame = responseFrame(responsePayload, requestId).copyOfRange(0, 30)
            val packets = fragment(frame)
            val assembler = TionLitePacketAssembler(requestId)
            packets.dropLast(1).forEach(assembler::accept)
            assembler.accept(packets.last())
        }

    @Test
    fun rejectsWrongMagic() =
        assertProtocolError("magic byte") {
            val frame = responseFrame(byteArrayOf(), requestId)
            frame[0] = 0x80.toByte()
            frame[3] = 0x00
            TionLitePacketAssembler(requestId).accept(frame)
        }

    @Test
    fun rejectsResponseForDifferentRequest() =
        assertProtocolError("does not match") {
            val frame = responseFrame(byteArrayOf(), requestId)
            frame[0] = 0x80.toByte()
            val otherId = byteArrayOf(0x01, 0x02, 0x03, 0x04)
            TionLitePacketAssembler(otherId).accept(frame)
        }

    @Test
    fun rejectsOutOfOrderEndAfterReset() =
        assertProtocolError("without a first") {
            val assembler = TionLitePacketAssembler()
            assembler.accept(byteArrayOf(0x00, 0x2D, 0x00))
            assembler.reset()
            assembler.accept(byteArrayOf(0xC0.toByte(), 0x01))
        }

    private fun responseFrame(
        payload: ByteArray,
        id: ByteArray,
    ): ByteArray {
        val body = ByteArray(15 + payload.size + 2)
        body[0] = 0x00
        body[1] = (body.size - 1).toByte()
        body[2] = 0x00
        body[3] = 0x3A
        body[4] = 0x02
        body[5] = 0x32
        body[6] = 0x12
        id.copyInto(body, 7)
        body[11] = 0x48
        body[12] = 0xD3.toByte()
        body[13] = 0xC3.toByte()
        body[14] = 0x1A
        payload.copyInto(body, 15)
        body[body.lastIndex - 1] = 0xBB.toByte()
        body[body.lastIndex] = 0xAA.toByte()
        return body
    }

    private fun fragment(frame: ByteArray): List<ByteArray> {
        val data = frame.copyOfRange(1, frame.size)
        val chunks = data.toList().chunked(19).map { it.toByteArray() }
        return chunks.mapIndexed { index, chunk ->
            val marker =
                when (index) {
                    0 -> 0x00
                    chunks.lastIndex -> 0xC0
                    else -> 0x40
                }
            byteArrayOf(marker.toByte()) + chunk
        }
    }

    private fun assertProtocolError(
        message: String,
        block: () -> Unit,
    ) {
        try {
            block()
            fail("Expected TionLiteProtocolException")
        } catch (error: TionLiteProtocolException) {
            org.junit.Assert.assertTrue(error.message.orEmpty(), error.message.orEmpty().contains(message))
        }
    }

    private fun String.hexBytes(): ByteArray =
        chunked(2)
            .map { it.toInt(16).toByte() }
            .toByteArray()
}
