package com.shruti.wanderstow.trips.data

import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.TripDao
import com.shruti.wanderstow.trips.data.local.TripEntity
import com.shruti.wanderstow.trips.data.local.toEntity
import com.shruti.wanderstow.trips.data.local.toTrip
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class TripRepositoryImpl @Inject constructor(private val tripDao: TripDao) : TripRepository {
    override val activeTrips: Flow<List<Trip>> = tripDao.observeActiveTrips().map { trips ->
        trips.map(TripEntity::toTrip)
    }

    override val archivedTrips: Flow<List<Trip>> = tripDao.observeArchivedTrips().map { trips ->
        trips.map(TripEntity::toTrip)
    }

    override val tripLists: Flow<TripLists> = tripDao.observeTrips().map { rows ->
        val (active, archived) = rows.partition { it.archivedAtEpochSecond == null }
        TripLists(active.map(TripEntity::toTrip), archived.map(TripEntity::toTrip))
    }

    // Room re-runs this query on table changes. Emit only changes to the selected trip.
    override fun observeActiveTrip(id: UUID): Flow<Trip?> = tripDao.observeActiveTrip(id.toString())
        .map { it?.toTrip() }
        .distinctUntilChanged()

    override suspend fun archiveTrip(id: UUID, archivedAt: Instant): Boolean =
        tripDao.archiveActiveTrip(id.toString(), archivedAt.epochSecond, archivedAt.nano) == 1

    override suspend fun getActiveTrip(id: UUID): Trip? = tripDao.findById(id.toString())
        ?.takeIf { it.archivedAtEpochSecond == null }
        ?.toTrip()

    override suspend fun updateActiveTrip(trip: Trip): Boolean = tripDao.updateActiveTrip(
        id = trip.id.toString(),
        name = trip.name,
        destination = trip.destination,
        startDateEpochDay = trip.startDate.toEpochDay(),
        endDateEpochDay = trip.endDate.toEpochDay(),
    ) == 1

    override suspend fun createTrip(trip: Trip) {
        val entity = trip.toEntity()
        if (tripDao.insert(entity) == -1L) {
            check(tripDao.findById(entity.id) == entity) { "A different trip already uses this ID." }
        }
    }
}
