package com.shruti.wanderstow.packing.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.trips.data.local.TripEntity
import java.util.UUID

@Entity(
    tableName = "packing_list_items",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["trip_id"],
        ),
    ],
    indices = [Index(value = ["trip_id"])],
)
internal data class PackingListItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "trip_id") val tripId: String,
    val name: String,
    val quantity: Int,
    @ColumnInfo(name = "is_packed") val isPacked: Boolean,
)

internal fun PackingListItem.toEntity(): PackingListItemEntity = PackingListItemEntity(
    id = id.toString(),
    tripId = tripId.toString(),
    name = name,
    quantity = quantity,
    isPacked = isPacked,
)

internal fun PackingListItemEntity.toPackingListItem(): PackingListItem = PackingListItem(
    id = UUID.fromString(id),
    tripId = UUID.fromString(tripId),
    name = name,
    quantity = quantity,
    isPacked = isPacked,
)
