package app.tionlite.controller.protocol

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class TionLiteProtocolTest {
    private val vectors =
        javaClass
            .getResourceAsStream("/tion-lite/reference-vectors.json")!!
            .bufferedReader()
            .use { Json.parseToJsonElement(it.readText()).jsonObject }

    @Test
    fun statusRequestMatchesPythonReferenceVector() {
        val expected =
            vectors
                .getValue("statusRequest")
                .jsonObject
                .getValue("hex")
                .jsonPrimitive.content
                .hexBytes()

        assertArrayEquals(expected, TionLiteProtocol.encodeStatusRequest())
    }

    @Test
    fun settingRequestMatchesPythonReferenceVector() {
        val vector = vectors.getValue("settingRequest").jsonObject
        val expected =
            vector
                .getValue("encodedBeforeFragmentationHex")
                .jsonPrimitive.content
                .hexBytes()
        val entropy =
            TionLiteProtocol.SetRequestEntropy(
                commandByte = 0x11,
                requestId = listOf(0x22, 0x33, 0x44, 0x55),
                commandId = listOf(0x22, 0x33, 0x44, 0x55),
            )

        val actual =
            TionLiteProtocol.encodeSetRequest(
                requested =
                    TionLiteProtocol.Settings(
                        power = true,
                        sound = false,
                        light = true,
                        heater = true,
                        targetTemperatureC = 20,
                        fanSpeed = 4,
                    ),
                currentHeaterTemperatureC = 0,
                currentFanSpeed = 0,
                entropy = entropy,
            )

        assertArrayEquals(expected, actual)
        assertEquals(0x15, actual[15].toInt() and 0xFF)
        assertEquals(0x01, actual[17].toInt() and 0xFF)
    }

    private fun String.hexBytes(): ByteArray =
        chunked(2)
            .map { it.toInt(16).toByte() }
            .toByteArray()
}
