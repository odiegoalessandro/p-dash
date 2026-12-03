package dev.personaldashboard.core.weather.alerts

/**
 * WMO weather-code descriptions in Brazilian Portuguese, exactly as listed in
 * the integration spec. Unknown or null codes fall back to a neutral label;
 * no official severity is invented.
 */
object WmoWeatherCodes {
    const val UNKNOWN_DESCRIPTION = "Condição desconhecida"

    private const val CLEAR_SKY = 0
    private const val MAINLY_CLEAR = 1
    private const val PARTLY_CLOUDY = 2
    private const val OVERCAST = 3
    private const val FOG = 45
    private const val DEPOSITING_RIME_FOG = 48
    private const val DRIZZLE_LIGHT = 51
    private const val DRIZZLE_MODERATE = 53
    private const val DRIZZLE_DENSE = 55
    private const val FREEZING_DRIZZLE_LIGHT = 56
    private const val FREEZING_DRIZZLE_DENSE = 57
    private const val RAIN_SLIGHT = 61
    private const val RAIN_MODERATE = 63
    private const val RAIN_HEAVY = 65
    private const val FREEZING_RAIN_LIGHT = 66
    private const val FREEZING_RAIN_HEAVY = 67
    private const val SNOW_SLIGHT = 71
    private const val SNOW_MODERATE = 73
    private const val SNOW_HEAVY = 75
    private const val SNOW_GRAINS = 77
    private const val RAIN_SHOWERS_SLIGHT = 80
    private const val RAIN_SHOWERS_MODERATE = 81
    private const val RAIN_SHOWERS_VIOLENT = 82
    private const val SNOW_SHOWERS_SLIGHT = 85
    private const val SNOW_SHOWERS_HEAVY = 86
    private const val THUNDERSTORM = 95
    private const val THUNDERSTORM_HAIL_SLIGHT = 96
    private const val THUNDERSTORM_HAIL_HEAVY = 99

    private val descriptionsPtBr: Map<Int, String> = mapOf(
        CLEAR_SKY to "Céu limpo",
        MAINLY_CLEAR to "Predominantemente limpo",
        PARTLY_CLOUDY to "Parcialmente nublado",
        OVERCAST to "Nublado",
        FOG to "Nevoeiro",
        DEPOSITING_RIME_FOG to "Nevoeiro com geada",
        DRIZZLE_LIGHT to "Garoa leve",
        DRIZZLE_MODERATE to "Garoa moderada",
        DRIZZLE_DENSE to "Garoa densa",
        FREEZING_DRIZZLE_LIGHT to "Garoa congelante leve",
        FREEZING_DRIZZLE_DENSE to "Garoa congelante densa",
        RAIN_SLIGHT to "Chuva leve",
        RAIN_MODERATE to "Chuva moderada",
        RAIN_HEAVY to "Chuva forte",
        FREEZING_RAIN_LIGHT to "Chuva congelante leve",
        FREEZING_RAIN_HEAVY to "Chuva congelante forte",
        SNOW_SLIGHT to "Neve leve",
        SNOW_MODERATE to "Neve moderada",
        SNOW_HEAVY to "Neve forte",
        SNOW_GRAINS to "Grãos de neve",
        RAIN_SHOWERS_SLIGHT to "Pancadas de chuva leves",
        RAIN_SHOWERS_MODERATE to "Pancadas de chuva moderadas",
        RAIN_SHOWERS_VIOLENT to "Pancadas de chuva violentas",
        SNOW_SHOWERS_SLIGHT to "Pancadas de neve leves",
        SNOW_SHOWERS_HEAVY to "Pancadas de neve fortes",
        THUNDERSTORM to "Tempestade leve ou moderada",
        THUNDERSTORM_HAIL_SLIGHT to "Tempestade com granizo leve",
        THUNDERSTORM_HAIL_HEAVY to "Tempestade com granizo forte",
    )

    fun descriptionPtBr(code: Int?): String = code?.let(descriptionsPtBr::get) ?: UNKNOWN_DESCRIPTION

    fun isThunderstorm(code: Int?): Boolean = when (code) {
        THUNDERSTORM, THUNDERSTORM_HAIL_SLIGHT, THUNDERSTORM_HAIL_HEAVY -> true
        else -> false
    }
}
