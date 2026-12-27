package com.shruti.wanderstow.offline.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.shruti.wanderstow.trips.data.local.TripEntity

@Entity(
    tableName = "places_packs",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class PlacesPackEntity(
    @PrimaryKey val tripId: String,
    val destination: String,
    val preparedAtMillis: Long,
    val destinationLatitude: Double? = null,
    val destinationLongitude: Double? = null,
)
