package com.shruti.wanderstow.weather.data

import com.shruti.wanderstow.places.search.PlaceSearch
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.weather.DailyForecast
import com.shruti.wanderstow.weather.data.local.ForecastDao
import com.shruti.wanderstow.weather.data.local.ForecastEntity
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class WeatherRepositoryImpl @Inject constructor(
    private val forecasts: ForecastDao,
    private val placeSearch: PlaceSearch,
    private val forecastApi: OpenMeteoForecast,
) : WeatherRepository {
    override fun observeForecast(tripId: UUID): Flow<CachedForecast?> =
        forecasts.observeForTrip(tripId.toString()).map { rows ->
            rows.firstOrNull()?.let { first ->
                CachedForecast(
                    destination = first.destination,
                    resolvedPlace = first.resolvedPlace,
                    updatedAt = Instant.ofEpochMilli(first.updatedAtMillis),
                    days = rows.map { row ->
                        DailyForecast(
                            LocalDate.ofEpochDay(row.epochDay),
                            row.highCelsius,
                            row.lowCelsius,
                            row.precipitationChance,
                        )
                    },
                )
            }
        }

    override suspend fun refresh(trip: Trip): ForecastRefreshResult {
        val place = placeSearch.search(trip.destination).firstOrNull()
            ?: return ForecastRefreshResult.DestinationNotFound
        // The provider returns dates in the destination's time zone.
        val days = forecastApi.fetch(place).filter { it.date in trip.startDate..trip.endDate }
        if (days.isEmpty()) return ForecastRefreshResult.OutsideForecastWindow

        currentCoroutineContext().ensureActive()
        val updatedAt = Instant.now().toEpochMilli()
        val tripId = trip.id.toString()
        forecasts.replace(tripId, days.map { day ->
            ForecastEntity(
                tripId = tripId,
                epochDay = day.date.toEpochDay(),
                destination = trip.destination,
                resolvedPlace = place.address ?: place.name,
                updatedAtMillis = updatedAt,
                highCelsius = day.highCelsius,
                lowCelsius = day.lowCelsius,
                precipitationChance = day.precipitationChance,
            )
        })
        return ForecastRefreshResult.Updated
    }
}
