package com.shruti.wanderstow.trips.cover

import android.graphics.Bitmap

internal interface TripCoverRepository {
    suspend fun load(destination: String): TripCover?
}

internal data class TripCover(val bitmap: Bitmap, val credit: TripCoverCredit)

internal data class TripCoverCredit(
    val title: String,
    val creator: String,
    val sourceUrl: String,
    val licence: String,
    val licenceUrl: String,
)
