package com.shruti.wanderstow.packing.data

import com.shruti.wanderstow.packing.PackingListItem
import java.util.UUID
import kotlinx.coroutines.flow.Flow

internal interface PackingListItemRepository {
    fun observeItemsForTrip(tripId: UUID): Flow<List<PackingListItem>>

    suspend fun createItem(item: PackingListItem)

    suspend fun getItem(tripId: UUID, id: UUID): PackingListItem?

    suspend fun updateItem(tripId: UUID, id: UUID, name: String, quantity: Int): Boolean

    suspend fun deleteItem(tripId: UUID, id: UUID): Boolean

    suspend fun setPacked(tripId: UUID, id: UUID, isPacked: Boolean): Boolean
}
