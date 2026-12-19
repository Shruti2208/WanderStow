package com.shruti.wanderstow.itinerary.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.trips.data.local.TripEntity
import java.time.LocalDate
import java.util.UUID

@Entity(
    tableName = "itinerary_items",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["trip_id"],
        ),
    ],
    indices = [Index(value = ["trip_id", "date_epoch_day", "position"])],
)
internal data class ItineraryItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "trip_id") val tripId: String,
    @ColumnInfo(name = "date_epoch_day") val dateEpochDay: Long,
    val title: String,
    val position: Int,
    val notes: String?,
)

internal fun ItineraryItem.toEntity(): ItineraryItemEntity = ItineraryItemEntity(
    id = id.toString(),
    tripId = tripId.toString(),
    dateEpochDay = date.toEpochDay(),
    title = title,
    position = position,
    notes = notes,
)

internal fun ItineraryItemEntity.toItineraryItem(): ItineraryItem = ItineraryItem(
    id = UUID.fromString(id),
    tripId = UUID.fromString(tripId),
    date = LocalDate.ofEpochDay(dateEpochDay),
    title = title,
    position = position,
    notes = notes,
)
