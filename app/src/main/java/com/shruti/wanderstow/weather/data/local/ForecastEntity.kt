package com.shruti.wanderstow.weather.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import com.shruti.wanderstow.trips.data.local.TripEntity

@Entity(
    tableName = "trip_forecasts",
    primaryKeys = ["tripId", "epochDay"],
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class ForecastEntity(
    val tripId: String,
    val epochDay: Long,
    val destination: String,
    val resolvedPlace: String,
    val updatedAtMillis: Long,
    val highCelsius: Double,
    val lowCelsius: Double,
    val precipitationChance: Int?,
)
