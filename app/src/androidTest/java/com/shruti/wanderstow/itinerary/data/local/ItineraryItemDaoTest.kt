package com.shruti.wanderstow.itinerary.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.itinerary.data.ItineraryItemRepository
import com.shruti.wanderstow.itinerary.data.ItineraryItemRepositoryImpl
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.toEntity
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ItineraryItemDaoTest {
    private lateinit var database: WanderStowDatabase
    private lateinit var dao: ItineraryItemDao

    private val trip = Trip(
        id = UUID(0, 1),
        name = "Lake District weekend",
        destination = "Grasmere",
        startDate = LocalDate.of(2027, 7, 17),
        endDate = LocalDate.of(2027, 7, 19),
    )

    @Before
    fun openDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        dao = database.itineraryItemDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun returnsOnlyTheRequestedTripOrderedByDatePositionAndId() = runBlocking {
        val otherTrip = trip.copy(id = UUID(0, 2), name = "Second trip")
        database.tripDao().insert(trip.toEntity())
        database.tripDao().insert(otherTrip.toEntity())

        val first = item(id = 1, day = 17, position = 0).copy(notes = "Bring a map")
        val tied = item(id = 2, day = 17, position = 0)
        val laterPosition = item(id = 3, day = 17, position = 1)
        val laterDay = item(id = 4, day = 18, position = 0)
        val other = item(id = 5, day = 17, position = 0).copy(tripId = otherTrip.id)
        for (item in listOf(laterDay, other, laterPosition, tied, first)) {
            dao.insert(item.toEntity())
        }

        val repository: ItineraryItemRepository = ItineraryItemRepositoryImpl(dao)
        val observed = repository.observeItemsForTrip(trip.id).first()
        assertEquals(listOf(first, tied, laterPosition, laterDay), observed)
    }

    @Test
    fun appendsToTheSelectedDateAndKeepsRetriesIdempotent() = runBlocking {
        database.tripDao().insert(trip.toEntity())
        val existing = item(id = 1, day = 17, position = 4)
        val laterDate = item(id = 2, day = 18, position = 9)
        dao.insert(existing.toEntity())
        dao.insert(laterDate.toEntity())

        val repository = ItineraryItemRepositoryImpl(dao)
        val added = item(id = 3, day = 17, position = 5)
        repository.appendItem(added.id, trip.id, added.date, added.title, notes = null)
        repository.appendItem(added.id, trip.id, added.date, added.title, notes = null)

        assertEquals(listOf(existing, added, laterDate), repository.observeItemsForTrip(trip.id).first())
    }

    @Test
    fun editsOnlyMatchingTripItemsAndPreservesPositionOnTheSameDay() = runBlocking {
        val otherTrip = trip.copy(id = UUID(0, 2))
        database.tripDao().insert(trip.toEntity())
        database.tripDao().insert(otherTrip.toEntity())
        val original = item(id = 10, day = 17, position = 4)
        dao.insert(original.toEntity())

        val repository = ItineraryItemRepositoryImpl(dao)
        assertNull(repository.getItem(otherTrip.id, original.id))
        assertFalse(repository.updateItem(original.id, otherTrip.id, original.date, "Wrong trip", null))
        assertTrue(repository.updateItem(original.id, trip.id, trip.startDate, "Edited", "Bring water"))
        assertEquals(
            original.copy(title = "Edited", notes = "Bring water"),
            repository.getItem(trip.id, original.id),
        )
    }

    @Test
    fun rejectsOutOfTripDatesOnAddAndEdit() = runBlocking {
        database.tripDao().insert(trip.toEntity())
        val original = item(id = 10, day = 17, position = 0)
        dao.insert(original.toEntity())

        val repository = ItineraryItemRepositoryImpl(dao)
        val early = runCatching {
            repository.appendItem(UUID(0, 11), trip.id, trip.startDate.minusDays(1), "Too early", null)
        }.exceptionOrNull()
        val late = runCatching {
            repository.updateItem(original.id, trip.id, trip.endDate.plusDays(1), "Too late", null)
        }.exceptionOrNull()

        assertTrue(early is IllegalArgumentException)
        assertTrue(late is IllegalArgumentException)
        assertEquals(listOf(original), repository.observeItemsForTrip(trip.id).first())
    }

    @Test
    fun deletesOnlyTheRequestedItemFromItsActiveTrip() = runBlocking {
        val otherTrip = trip.copy(id = UUID(0, 2))
        database.tripDao().insert(trip.toEntity())
        database.tripDao().insert(otherTrip.toEntity())
        val removed = item(id = 10, day = 17, position = 0)
        val kept = item(id = 11, day = 17, position = 1)
        val otherItem = item(id = 12, day = 17, position = 0).copy(tripId = otherTrip.id)
        for (item in listOf(removed, kept, otherItem)) {
            dao.insert(item.toEntity())
        }

        val repository = ItineraryItemRepositoryImpl(dao)
        assertFalse(repository.deleteItem(otherTrip.id, removed.id))
        assertEquals(removed, repository.getItem(trip.id, removed.id))
        assertTrue(repository.deleteItem(trip.id, removed.id))
        assertFalse(repository.deleteItem(trip.id, removed.id))
        assertEquals(listOf(kept), repository.observeItemsForTrip(trip.id).first())
        assertEquals(listOf(otherItem), repository.observeItemsForTrip(otherTrip.id).first())
    }

    @Test
    fun reordersOnlyAdjacentItemsOnTheSelectedDateAndTrip() = runBlocking {
        val otherTrip = trip.copy(id = UUID(0, 2))
        database.tripDao().insert(trip.toEntity())
        database.tripDao().insert(otherTrip.toEntity())
        val first = item(id = 20, day = 17, position = 5)
        val second = item(id = 21, day = 17, position = 5)
        val third = item(id = 22, day = 17, position = 9)
        val otherDay = item(id = 23, day = 18, position = 7)
        val otherItem = item(id = 24, day = 17, position = 4).copy(tripId = otherTrip.id)
        listOf(third, second, first, otherDay, otherItem).forEach { dao.insert(it.toEntity()) }

        val repository = ItineraryItemRepositoryImpl(dao)
        assertFalse(repository.moveItemBefore(trip.id, first.date, otherDay.id, first.id))
        assertFalse(repository.moveItemBefore(trip.id, first.date, otherItem.id, first.id))
        assertFalse(repository.moveItemBefore(trip.id, first.date, third.id, first.id))
        assertTrue(repository.moveItemBefore(trip.id, first.date, second.id, first.id))
        assertFalse(repository.moveItemBefore(trip.id, first.date, second.id, first.id))
        assertEquals(
            listOf(second.copy(position = 0), first.copy(position = 1), third.copy(position = 2), otherDay),
            repository.observeItemsForTrip(trip.id).first(),
        )
        assertEquals(listOf(otherItem), repository.observeItemsForTrip(otherTrip.id).first())
    }

    @Test
    fun rejectsItemsForMissingTrips() = runBlocking {
        val orphan = item(id = 1, day = 17, position = 0)
        val failure = runCatching { dao.insert(orphan.toEntity()) }.exceptionOrNull()

        assertTrue(failure is SQLiteConstraintException)
        assertTrue(dao.observeItemsForTrip(trip.id.toString()).first().isEmpty())
    }

    private fun item(id: Long, day: Int, position: Int) = ItineraryItem(
        id = UUID(0, id),
        tripId = trip.id,
        date = LocalDate.of(2027, 7, day),
        title = "Activity $id",
        position = position,
    )
}
