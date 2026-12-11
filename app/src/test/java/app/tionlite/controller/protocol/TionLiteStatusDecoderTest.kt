package app.tionlite.controller.protocol

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TionLiteStatusDecoderTest {
    private val payload =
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

    @Test
    fun decodesPythonReferencePayloadFields() {
        val actual = TionLiteStatusDecoder.decode(payload)

        assertTrue(actual.power)
        assertTrue(actual.sound)
        assertTrue(actual.light)
        assertTrue(actual.heaterEnabled)
        assertTrue(actual.heaterPresent)
        assertFalse(actual.filterReplacementRequired)
        assertFalse(actual.co2AutoControl)
        assertEquals("mixed", actual.mode)
        assertEquals(20, actual.targetSupplyAirTemperatureC)
        assertEquals(4, actual.fanSpeed)
        assertEquals(-2, actual.intakeAirTemperatureC)
        assertEquals(16, actual.outletAirTemperatureC)
        assertEquals(42, actual.electronicsTemperatureC)
        assertEquals(864_000L, actual.electronicsOperatingSeconds)
        assertEquals(2_592_000L, actual.filterCounterSeconds)
        assertEquals(43_200_000L, actual.deviceOperatingSeconds)
        assertEquals(7, actual.rawDeviceErrorField)
        assertTrue(actual.estimatedHeatingActivity)
        assertEquals(10.0, actual.electronicsOperatingDays, 0.0)
        assertEquals(30.0, actual.remainingFilterCounterDays, 0.0)
        assertEquals(500.0, actual.deviceOperatingDays, 0.0)
    }

    @Test
    fun decodesSignedTemperatureBoundaries() {
        val copy = payload.copyOf()
        copy[5] = 0x80.toByte()
        copy[6] = 0x7F
        val result = TionLiteStatusDecoder.decode(copy)

        assertEquals(-128, result.intakeAirTemperatureC)
        assertEquals(127, result.outletAirTemperatureC)
    }

    @Test
    fun rejectsTruncatedAndUnsupportedStatusValues() {
        expectProtocolFailure { TionLiteStatusDecoder.decode(payload.copyOf(28)) }

        val badTemperature = payload.copyOf().also { it[3] = 26 }
        expectProtocolFailure { TionLiteStatusDecoder.decode(badTemperature) }

        val badSpeed = payload.copyOf().also { it[4] = 7 }
        expectProtocolFailure { TionLiteStatusDecoder.decode(badSpeed) }
    }

    @Test
    fun settingMergePreservesUnrelatedStateAndTurnsOnForFanChange() {
        val current = TionLiteStatusDecoder.decode(payload)
        val merged = TionLiteStatusDecoder.merge(current, TionLiteSettingChanges(light = false))

        assertEquals(current.power, merged.power)
        assertEquals(current.sound, merged.sound)
        assertEquals(current.heaterEnabled, merged.heater)
        assertEquals(current.targetSupplyAirTemperatureC, merged.targetTemperatureC)
        assertEquals(current.fanSpeed, merged.fanSpeed)
        assertFalse(merged.light)

        val speed = TionLiteStatusDecoder.merge(current, TionLiteSettingChanges(fanSpeed = 6))
        assertTrue(speed.power)
        assertEquals(6, speed.fanSpeed)
    }

    @Test
    fun rejectsInvalidRequestedValuesBeforeEncoding() {
        val current = TionLiteStatusDecoder.decode(payload)
        expectIllegalArgument { TionLiteStatusDecoder.merge(current, TionLiteSettingChanges(fanSpeed = 0)) }
        expectIllegalArgument {
            TionLiteStatusDecoder.merge(current, TionLiteSettingChanges(targetSupplyAirTemperatureC = 26))
        }
    }

    private fun expectProtocolFailure(block: () -> Unit) {
        try {
            block()
            throw AssertionError("Expected TionLiteProtocolException")
        } catch (_: TionLiteProtocolException) {
            // expected
        }
    }

    private fun expectIllegalArgument(block: () -> Unit) {
        try {
            block()
            throw AssertionError("Expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
            // expected
        }
    }

    private fun String.hexBytes(): ByteArray =
        chunked(2)
            .map { it.toInt(16).toByte() }
            .toByteArray()
}
