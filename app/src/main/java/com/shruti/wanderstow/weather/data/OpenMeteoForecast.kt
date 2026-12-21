package com.shruti.wanderstow.weather.data

import android.net.Uri
import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.weather.DailyForecast
import java.io.IOException
import java.net.URL
import java.time.LocalDate
import javax.inject.Inject
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal class OpenMeteoForecast @Inject constructor() {
    suspend fun fetch(place: PlaceSearchResult): List<DailyForecast> = withContext(Dispatchers.IO) {
        val url = Uri.parse("https://api.open-meteo.com/v1/forecast").buildUpon()
            .appendQueryParameter("latitude", place.latitude.toString())
            .appendQueryParameter("longitude", place.longitude.toString())
            .appendQueryParameter("daily", "temperature_2m_max,temperature_2m_min,precipitation_probability_max")
            .appendQueryParameter("forecast_days", "16")
            .appendQueryParameter("timezone", "auto")
            .build()
        val connection = URL(url.toString()).openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            if (connection.responseCode != 200) throw IOException("Forecast request failed")
            val response = connection.inputStream.bufferedReader().use { it.readText() }
            parseDailyForecast(JSONObject(response).getJSONObject("daily"))
        } finally {
            connection.disconnect()
        }
    }

    private fun parseDailyForecast(daily: JSONObject): List<DailyForecast> {
        val dates = daily.getJSONArray("time")
        val highs = daily.getJSONArray("temperature_2m_max")
        val lows = daily.getJSONArray("temperature_2m_min")
        val chances = daily.getJSONArray("precipitation_probability_max")

        return List(dates.length()) { index ->
            val high = highs.getDouble(index)
            val low = lows.getDouble(index)
            require(high.isFinite() && low.isFinite() && high >= low)
            DailyForecast(
                date = LocalDate.parse(dates.getString(index)),
                highCelsius = high,
                lowCelsius = low,
                // Some days and locations have temperatures but no probability estimate.
                precipitationChance = chances.optInt(index, -1).takeIf { it in 0..100 },
            )
        }.also { days ->
            require(days.isNotEmpty() && days.zipWithNext().all { (first, second) -> first.date < second.date })
        }
    }
}
