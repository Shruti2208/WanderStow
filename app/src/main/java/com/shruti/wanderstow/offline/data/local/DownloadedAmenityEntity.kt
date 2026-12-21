package com.shruti.wanderstow.offline.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import com.shruti.wanderstow.places.amenity.AmenityType

@Entity(
    tableName = "downloaded_amenities",
    primaryKeys = ["tripId", "position"],
    foreignKeys = [
        ForeignKey(
            entity = PlacesPackEntity::class,
            parentColumns = ["tripId"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class DownloadedAmenityEntity(
    val tripId: String,
    val position: Int,
    val type: AmenityType,
    val name: String?,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Float,
)
