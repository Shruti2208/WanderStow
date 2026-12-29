package com.shruti.wanderstow.trips.data

import com.shruti.wanderstow.trips.Trip
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.flow.Flow

internal data class TripLists(val active: List<Trip>, val archived: List<Trip>)

internal interface TripRepository {
    val activeTrips: Flow<List<Trip>>
    val archivedTrips: Flow<List<Trip>>
    val tripLists: Flow<TripLists>

    fun observeActiveTrip(id: UUID): Flow<Trip?>
    suspend fun createTrip(trip: Trip)
    suspend fun getActiveTrip(id: UUID): Trip?
    suspend fun updateActiveTrip(trip: Trip): Boolean
    suspend fun archiveTrip(id: UUID, archivedAt: Instant): Boolean
}
