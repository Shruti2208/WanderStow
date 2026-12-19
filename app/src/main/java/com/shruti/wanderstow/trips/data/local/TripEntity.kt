package com.shruti.wanderstow.trips.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.shruti.wanderstow.trips.Trip
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity(tableName = "trips")
internal data class TripEntity(
    @PrimaryKey val id: String,
    val name: String,
    val destination: String,
    @ColumnInfo(name = "start_date_epoch_day") val startDateEpochDay: Long,
    @ColumnInfo(name = "end_date_epoch_day") val endDateEpochDay: Long,
    @ColumnInfo(name = "archived_at_epoch_second") val archivedAtEpochSecond: Long?,
    @ColumnInfo(name = "archived_at_nano") val archivedAtNano: Int,
)

internal fun Trip.toEntity(): TripEntity = TripEntity(
    id = id.toString(),
    name = name,
    destination = destination,
    startDateEpochDay = startDate.toEpochDay(),
    endDateEpochDay = endDate.toEpochDay(),
    archivedAtEpochSecond = archivedAt?.epochSecond,
    archivedAtNano = archivedAt?.nano ?: 0,
)

internal fun TripEntity.toTrip(): Trip = Trip(
    id = UUID.fromString(id),
    name = name,
    destination = destination,
    startDate = LocalDate.ofEpochDay(startDateEpochDay),
    endDate = LocalDate.ofEpochDay(endDateEpochDay),
    archivedAt = archivedAtEpochSecond?.let { Instant.ofEpochSecond(it, archivedAtNano.toLong()) },
)
