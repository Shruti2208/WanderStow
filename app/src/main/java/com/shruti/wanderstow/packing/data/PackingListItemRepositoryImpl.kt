package com.shruti.wanderstow.packing.data

import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.packing.data.local.PackingListItemDao
import com.shruti.wanderstow.packing.data.local.PackingListItemEntity
import com.shruti.wanderstow.packing.data.local.toEntity
import com.shruti.wanderstow.packing.data.local.toPackingListItem
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class PackingListItemRepositoryImpl @Inject constructor(
    private val packingListItemDao: PackingListItemDao,
) : PackingListItemRepository {
    override fun observeItemsForTrip(tripId: UUID): Flow<List<PackingListItem>> =
        packingListItemDao.observeItemsForTrip(tripId.toString()).map { items ->
            items.map(PackingListItemEntity::toPackingListItem)
        }

    override suspend fun createItem(item: PackingListItem) {
        val entity = item.toEntity()
        if (packingListItemDao.insert(entity) == -1L) {
            check(packingListItemDao.findForTrip(entity.tripId, entity.id) == entity) {
                "A different packing item already uses this ID."
            }
        }
    }

    override suspend fun getItem(tripId: UUID, id: UUID): PackingListItem? =
        packingListItemDao.findForTrip(tripId.toString(), id.toString())?.toPackingListItem()

    override suspend fun updateItem(tripId: UUID, id: UUID, name: String, quantity: Int): Boolean {
        require(name.isNotBlank()) { "Packing list item name must not be blank." }
        require(quantity >= 1) { "Packing list item quantity must be at least 1." }
        return packingListItemDao.updateForTrip(tripId.toString(), id.toString(), name, quantity) == 1
    }

    override suspend fun deleteItem(tripId: UUID, id: UUID): Boolean =
        packingListItemDao.deleteForTrip(tripId.toString(), id.toString()) == 1

    override suspend fun setPacked(tripId: UUID, id: UUID, isPacked: Boolean): Boolean =
        packingListItemDao.setPackedForTrip(tripId.toString(), id.toString(), isPacked) == 1
}
