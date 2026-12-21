package com.shruti.wanderstow.weather.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shruti.wanderstow.weather.DailyForecast
import java.time.LocalDate
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OpenMeteoForecastTest {
    @Test
    fun keepsValidForecastDaysWhenSomeTemperaturesAreMissing() {
        val response = JSONObject("""
            {
                "time": ["2026-12-22", "2026-12-23", "2026-12-24"],
                "temperature_2m_max": [6.6, 10.6, null],
                "temperature_2m_min": [2.2, 3.3, null],
                "precipitation_probability_max": [35, null, null]
            }
        """.trimIndent())

        assertEquals(
            listOf(
                DailyForecast(LocalDate.of(2026, 12, 22), 6.6, 2.2, 35),
                DailyForecast(LocalDate.of(2026, 12, 23), 10.6, 3.3, null),
            ),
            OpenMeteoForecast().parseDailyForecast(response),
        )
    }
}
