package com.shruti.wanderstow.places.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.places.amenity.AmenityType
import com.shruti.wanderstow.trips.data.local.TripEntity
import java.util.UUID

@Entity(
    tableName = "saved_places",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["trip_id"],
        ),
    ],
    indices = [Index(value = ["trip_id"])],
)
internal data class SavedPlaceEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "trip_id") val tripId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    @ColumnInfo(name = "amenity_type") val amenityType: AmenityType? = null,
)

internal fun SavedPlace.toEntity(): SavedPlaceEntity = SavedPlaceEntity(
    id = id.toString(),
    tripId = tripId.toString(),
    name = name,
    latitude = if (latitude == 0.0) 0.0 else latitude,
    longitude = if (longitude == 0.0) 0.0 else longitude,
    amenityType = amenityType,
)

internal fun SavedPlaceEntity.toSavedPlace(): SavedPlace = SavedPlace(
    id = UUID.fromString(id),
    tripId = UUID.fromString(tripId),
    name = name,
    latitude = latitude,
    longitude = longitude,
    amenityType = amenityType,
)
