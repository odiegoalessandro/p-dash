package dev.personaldashboard.core.database.converter

import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.model.NewsFeedFormat
import dev.personaldashboard.core.model.WeatherAlertType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class IntegrationEnumConvertersTest {
    private val converters = IntegrationEnumConverters()

    @Test
    fun weatherAlertTypeRoundTripsByName() {
        assertEquals(
            WeatherAlertType.THUNDERSTORM,
            converters.nameToWeatherAlertType(
                converters.weatherAlertTypeToName(WeatherAlertType.THUNDERSTORM),
            ),
        )
    }

    @Test
    fun newsCategoryRoundTripsByName() {
        assertEquals(
            NewsCategory.BRAZIL,
            converters.nameToNewsCategory(converters.newsCategoryToName(NewsCategory.BRAZIL)),
        )
    }

    @Test
    fun newsFeedFormatRoundTripsByName() {
        assertEquals(
            NewsFeedFormat.ATOM,
            converters.nameToNewsFeedFormat(converters.newsFeedFormatToName(NewsFeedFormat.ATOM)),
        )
    }

    @Test
    fun unknownNamesFailLoudly() {
        assertThrows(IllegalArgumentException::class.java) {
            converters.nameToNewsCategory("SPORTS")
        }
    }
}
