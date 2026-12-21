package com.shruti.wanderstow.offline.data.local

import androidx.room.Embedded
import androidx.room.Relation

internal data class PlacesPackSnapshot(
    @Embedded val pack: PlacesPackEntity,
    @Relation(parentColumn = "tripId", entityColumn = "tripId")
    val amenities: List<DownloadedAmenityEntity>,
)
