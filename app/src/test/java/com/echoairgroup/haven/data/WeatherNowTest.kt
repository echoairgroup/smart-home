package com.echoairgroup.haven.data

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherNowTest {
    @Test
    fun mapsClearWeatherCode() {
        val weather = WeatherNow(
            temperature = 18,
            feelsLike = 17,
            humidity = 55,
            wind = 12,
            code = 0,
            high = 20,
            low = 11,
            updatedAt = "12:30"
        )

        assertEquals("Clear sky", weather.description)
        assertEquals("☀", weather.symbol)
    }

    @Test
    fun mapsThunderstormWeatherCode() {
        val weather = WeatherNow(
            temperature = 18,
            feelsLike = 17,
            humidity = 55,
            wind = 12,
            code = 95,
            high = 20,
            low = 11,
            updatedAt = "12:30"
        )

        assertEquals("Thunderstorm", weather.description)
    }
}
