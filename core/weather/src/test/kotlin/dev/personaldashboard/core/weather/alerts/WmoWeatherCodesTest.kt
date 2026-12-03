package dev.personaldashboard.core.weather.alerts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WmoWeatherCodesTest {
    @Test
    fun mapsRepresentativeCodesToPortugueseDescriptions() {
        assertEquals("Céu limpo", WmoWeatherCodes.descriptionPtBr(0))
        assertEquals("Parcialmente nublado", WmoWeatherCodes.descriptionPtBr(2))
        assertEquals("Nublado", WmoWeatherCodes.descriptionPtBr(3))
        assertEquals("Chuva moderada", WmoWeatherCodes.descriptionPtBr(63))
        assertEquals("Pancadas de chuva violentas", WmoWeatherCodes.descriptionPtBr(82))
        assertEquals("Tempestade leve ou moderada", WmoWeatherCodes.descriptionPtBr(95))
        assertEquals("Tempestade com granizo forte", WmoWeatherCodes.descriptionPtBr(99))
    }

    @Test
    fun unknownAndNullCodesFallBackToNeutralText() {
        assertEquals(WmoWeatherCodes.UNKNOWN_DESCRIPTION, WmoWeatherCodes.descriptionPtBr(123))
        assertEquals(WmoWeatherCodes.UNKNOWN_DESCRIPTION, WmoWeatherCodes.descriptionPtBr(null))
    }

    @Test
    fun thunderstormCodesAreRecognised() {
        assertTrue(WmoWeatherCodes.isThunderstorm(95))
        assertTrue(WmoWeatherCodes.isThunderstorm(96))
        assertTrue(WmoWeatherCodes.isThunderstorm(99))
    }

    @Test
    fun otherCodesAreNotThunderstorms() {
        assertFalse(WmoWeatherCodes.isThunderstorm(61))
        assertFalse(WmoWeatherCodes.isThunderstorm(0))
        assertFalse(WmoWeatherCodes.isThunderstorm(null))
    }
}
