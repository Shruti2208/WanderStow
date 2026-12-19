package com.shruti.wanderstow.places.data

import com.shruti.wanderstow.places.SavedPlace
import java.util.UUID
import kotlinx.coroutines.flow.Flow

internal interface SavedPlaceRepository {
    fun observePlacesForTrip(tripId: UUID): Flow<List<SavedPlace>>

    suspend fun createPlace(place: SavedPlace)

    suspend fun getPlace(tripId: UUID, id: UUID): SavedPlace?

    suspend fun updatePlace(place: SavedPlace): Boolean

    suspend fun deletePlace(tripId: UUID, id: UUID): Boolean
}
