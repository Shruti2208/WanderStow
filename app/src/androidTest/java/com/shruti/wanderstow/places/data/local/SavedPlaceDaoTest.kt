package com.shruti.wanderstow.places.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.places.data.SavedPlaceRepository
import com.shruti.wanderstow.places.data.SavedPlaceRepositoryImpl
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.toEntity
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SavedPlaceDaoTest {
    private lateinit var database: WanderStowDatabase
    private lateinit var dao: SavedPlaceDao

    private val trip = Trip(
        id = UUID(0, 1),
        name = "Lake District weekend",
        destination = "Grasmere",
        startDate = LocalDate.of(2027, 7, 17),
        endDate = LocalDate.of(2027, 7, 19),
    )
    private val place = SavedPlace(
        id = UUID(0, 3),
        tripId = trip.id,
        name = "grasmere",
        latitude = 54.46051,
        longitude = -3.02217,
    )

    @Before
    fun openDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        dao = database.savedPlaceDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun observesOnlyTheRequestedTripsPlacesInNameOrderAfterInserts() = runBlocking {
        val otherTrip = trip.copy(id = UUID(0, 2))
        database.tripDao().insert(trip.toEntity())
        database.tripDao().insert(otherTrip.toEntity())
        val second = place.copy(id = UUID(0, 4), name = "Ullswater", latitude = 54.57751, longitude = -2.89831)
        val other = place.copy(id = UUID(0, 5), tripId = otherTrip.id, name = "Ambleside")
        val repository: SavedPlaceRepository = SavedPlaceRepositoryImpl(dao)
        val initialEmission = CompletableDeferred<Unit>()
        val places = async {
            repository.observePlacesForTrip(trip.id)
                .onEach { if (it.isEmpty()) initialEmission.complete(Unit) }
                .first { it.size >= 2 }
        }
        withTimeout(5_000) { initialEmission.await() }
        for (savedPlace in listOf(second, other, place)) {
            dao.insert(savedPlace.toEntity())
        }

        assertEquals(listOf(place, second), withTimeout(5_000) { places.await() })
        assertEquals(place, dao.findForTrip(trip.id.toString(), place.id.toString())?.toSavedPlace())
        assertNull(dao.findForTrip(otherTrip.id.toString(), place.id.toString()))
    }

    @Test
    fun retryingTheSameSavedPlaceDoesNotDuplicateIt() = runBlocking {
        database.tripDao().insert(trip.toEntity())
        val repository = SavedPlaceRepositoryImpl(dao)

        repository.createPlace(place)
        repository.createPlace(place)
        assertEquals(listOf(place), repository.observePlacesForTrip(trip.id).first())
    }

    @Test
    fun updatesAndDeletesOnlyPlacesOwnedByTheSelectedTrip() = runBlocking {
        val otherTrip = trip.copy(id = UUID(0, 2))
        database.tripDao().insert(trip.toEntity())
        database.tripDao().insert(otherTrip.toEntity())
        val repository = SavedPlaceRepositoryImpl(dao)
        repository.createPlace(place)

        val edited = place.copy(name = "Trailhead", latitude = 54.2, longitude = -3.1)
        assertFalse(repository.updatePlace(edited.copy(tripId = otherTrip.id)))
        assertFalse(repository.deletePlace(otherTrip.id, place.id))
        assertEquals(place, repository.getPlace(trip.id, place.id))
        assertTrue(repository.updatePlace(edited))
        assertEquals(edited, repository.getPlace(trip.id, place.id))
        assertTrue(repository.deletePlace(trip.id, place.id))
        assertTrue(repository.observePlacesForTrip(trip.id).first().isEmpty())
    }

    @Test
    fun rejectsSavedPlacesForMissingTrips() = runBlocking {
        val failure = runCatching { dao.insert(place.toEntity()) }.exceptionOrNull()

        assertTrue(failure is SQLiteConstraintException)
        assertTrue(dao.observePlacesForTrip(trip.id.toString()).first().isEmpty())
    }
}
