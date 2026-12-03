package dev.personaldashboard.core.database.converter

import androidx.room.TypeConverter
import dev.personaldashboard.core.model.NewsCategory
import dev.personaldashboard.core.model.NewsFeedFormat
import dev.personaldashboard.core.model.WeatherAlertType

/** Enums introduced by the integration tables, persisted by name. */
class IntegrationEnumConverters {
    @TypeConverter
    fun weatherAlertTypeToName(value: WeatherAlertType): String = value.name

    @TypeConverter
    fun nameToWeatherAlertType(value: String): WeatherAlertType = WeatherAlertType.valueOf(value)

    @TypeConverter
    fun newsCategoryToName(value: NewsCategory): String = value.name

    @TypeConverter
    fun nameToNewsCategory(value: String): NewsCategory = NewsCategory.valueOf(value)

    @TypeConverter
    fun newsFeedFormatToName(value: NewsFeedFormat): String = value.name

    @TypeConverter
    fun nameToNewsFeedFormat(value: String): NewsFeedFormat = NewsFeedFormat.valueOf(value)
}
