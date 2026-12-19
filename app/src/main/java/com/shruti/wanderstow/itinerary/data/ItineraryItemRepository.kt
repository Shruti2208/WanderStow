package com.shruti.wanderstow.itinerary.data

import com.shruti.wanderstow.itinerary.ItineraryItem
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.Flow

internal interface ItineraryItemRepository {
    fun observeItemsForTrip(tripId: UUID): Flow<List<ItineraryItem>>

    suspend fun appendItem(id: UUID, tripId: UUID, date: LocalDate, title: String, notes: String?)

    suspend fun getItem(tripId: UUID, id: UUID): ItineraryItem?

    suspend fun updateItem(id: UUID, tripId: UUID, date: LocalDate, title: String, notes: String?): Boolean

    suspend fun deleteItem(tripId: UUID, id: UUID): Boolean

    suspend fun moveItemBefore(tripId: UUID, date: LocalDate, id: UUID, beforeId: UUID): Boolean
}
