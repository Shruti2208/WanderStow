package com.shruti.wanderstow.trips.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.TripRepositoryImpl
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripDaoTest {
    private lateinit var database: WanderStowDatabase
    private lateinit var dao: TripDao

    @Before
    fun openDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        dao = database.tripDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun separatesActiveAndArchivedTripsAndOrdersEachList() = runBlocking {
        val firstActive = trip(id = 1, startDay = 17)
        val secondActive = trip(id = 2, startDay = 19)
        val olderArchive = trip(id = 3, startDay = 15).copy(
            archivedAt = Instant.parse("2027-07-21T12:00:00.000000001Z"),
        )
        val newerArchive = trip(id = 4, startDay = 16).copy(
            archivedAt = Instant.parse("2027-07-21T12:00:00.000000002Z"),
        )
        for (trip in listOf(secondActive, olderArchive, firstActive, newerArchive)) {
            dao.insert(trip.toEntity())
        }

        assertEquals(
            listOf(firstActive, secondActive),
            dao.observeActiveTrips().first().map(TripEntity::toTrip),
        )
        assertEquals(
            listOf(newerArchive, olderArchive),
            dao.observeArchivedTrips().first().map(TripEntity::toTrip),
        )
    }

    @Test
    fun repositoryFlowsEmitDomainTripsAfterInserts() = runBlocking {
        val repository = TripRepositoryImpl(dao)
        val initialEmission = CompletableDeferred<Unit>()
        val observed = async {
            repository.activeTrips
                .combine(repository.archivedTrips) { active, archived -> active to archived }
                .onEach { (active, archived) ->
                    if (active.isEmpty() && archived.isEmpty()) initialEmission.complete(Unit)
                }
                .first { (active, archived) -> active.isNotEmpty() && archived.isNotEmpty() }
        }
        withTimeout(5_000) { initialEmission.await() }

        val active = trip(id = 1, startDay = 17)
        val archived = trip(id = 2, startDay = 19).copy(
            archivedAt = Instant.parse("2027-07-21T12:00:00.123456789Z"),
        )
        dao.insert(active.toEntity())
        dao.insert(archived.toEntity())

        assertEquals(listOf(active) to listOf(archived), withTimeout(5_000) { observed.await() })
    }

    @Test
    fun selectedTripFlowEmitsEditsAndBecomesNullWhenArchived() = runBlocking {
        val repository = TripRepositoryImpl(dao)
        val selected = trip(id = 1, startDay = 17)
        val other = trip(id = 2, startDay = 19)
        repository.createTrip(selected)
        repository.createTrip(other)
        val observed = Channel<Trip?>(Channel.UNLIMITED)

        withTimeout(5_000) {
            launch { repository.observeActiveTrip(selected.id).take(3).collect { observed.send(it) } }
            assertEquals(selected, observed.receive())
            repository.updateActiveTrip(other.copy(name = "Other trip edit"))
            val edited = selected.copy(name = "Selected trip edit")
            repository.updateActiveTrip(edited)
            assertEquals(edited, observed.receive())
            repository.archiveTrip(selected.id, Instant.parse("2027-07-20T12:00:00Z"))
            assertEquals(null, observed.receive())
        }
    }

    private fun trip(id: Long, startDay: Int) = Trip(
        id = UUID(0, id),
        name = "Lake District trip",
        destination = "Grasmere",
        startDate = LocalDate.of(2027, 7, startDay),
        endDate = LocalDate.of(2027, 7, startDay + 1),
    )
}
