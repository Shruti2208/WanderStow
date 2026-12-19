package com.shruti.wanderstow.itinerary.data

import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.itinerary.data.local.ItineraryItemDao
import com.shruti.wanderstow.itinerary.data.local.ItineraryItemEntity
import com.shruti.wanderstow.itinerary.data.local.toEntity
import com.shruti.wanderstow.itinerary.data.local.toItineraryItem
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class ItineraryItemRepositoryImpl @Inject constructor(
    private val itineraryItemDao: ItineraryItemDao,
) : ItineraryItemRepository {
    override fun observeItemsForTrip(tripId: UUID): Flow<List<ItineraryItem>> =
        itineraryItemDao.observeItemsForTrip(tripId.toString()).map { items ->
            items.map(ItineraryItemEntity::toItineraryItem)
        }

    override suspend fun appendItem(id: UUID, tripId: UUID, date: LocalDate, title: String, notes: String?) {
        itineraryItemDao.append(ItineraryItem(id, tripId, date, title, position = 0, notes = notes).toEntity())
    }

    override suspend fun getItem(tripId: UUID, id: UUID): ItineraryItem? =
        itineraryItemDao.findForTrip(tripId.toString(), id.toString())?.toItineraryItem()

    override suspend fun updateItem(id: UUID, tripId: UUID, date: LocalDate, title: String, notes: String?): Boolean =
        itineraryItemDao.updateForTrip(ItineraryItem(id, tripId, date, title, position = 0, notes = notes).toEntity())

    override suspend fun deleteItem(tripId: UUID, id: UUID): Boolean =
        itineraryItemDao.deleteForTrip(tripId.toString(), id.toString()) == 1

    override suspend fun moveItemBefore(tripId: UUID, date: LocalDate, id: UUID, beforeId: UUID): Boolean =
        itineraryItemDao.moveItemBefore(tripId.toString(), date.toEpochDay(), id.toString(), beforeId.toString())
}
