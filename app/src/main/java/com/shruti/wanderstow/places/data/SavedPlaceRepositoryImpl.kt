package com.shruti.wanderstow.places.data

import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.places.data.local.SavedPlaceDao
import com.shruti.wanderstow.places.data.local.SavedPlaceEntity
import com.shruti.wanderstow.places.data.local.toEntity
import com.shruti.wanderstow.places.data.local.toSavedPlace
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class SavedPlaceRepositoryImpl @Inject constructor(
    private val savedPlaceDao: SavedPlaceDao,
) : SavedPlaceRepository {
    override fun observePlacesForTrip(tripId: UUID): Flow<List<SavedPlace>> =
        savedPlaceDao.observePlacesForTrip(tripId.toString()).map { places ->
            places.map(SavedPlaceEntity::toSavedPlace)
        }

    override suspend fun createPlace(place: SavedPlace) {
        val entity = place.toEntity()
        if (savedPlaceDao.insert(entity) == -1L) {
            check(savedPlaceDao.findForTrip(entity.tripId, entity.id) == entity) {
                "A different saved place already uses this ID."
            }
        }
    }

    override suspend fun getPlace(tripId: UUID, id: UUID): SavedPlace? =
        savedPlaceDao.findForTrip(tripId.toString(), id.toString())?.toSavedPlace()

    override suspend fun updatePlace(place: SavedPlace): Boolean {
        val entity = place.toEntity()
        return savedPlaceDao.updateForTrip(entity.tripId, entity.id, entity.name, entity.latitude, entity.longitude) == 1
    }

    override suspend fun deletePlace(tripId: UUID, id: UUID): Boolean =
        savedPlaceDao.deleteForTrip(tripId.toString(), id.toString()) == 1
}
