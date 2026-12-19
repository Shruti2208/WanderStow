package com.shruti.wanderstow.packing.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.packing.data.PackingListItemRepository
import com.shruti.wanderstow.packing.data.PackingListItemRepositoryImpl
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
class PackingListItemDaoTest {
    private lateinit var database: WanderStowDatabase
    private lateinit var dao: PackingListItemDao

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
        dao = database.packingListItemDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun readsOnlyTheRequestedTripAndOrdersItemsByName() = runBlocking {
        val otherTrip = trip.copy(id = UUID(0, 2))
        database.tripDao().insert(trip.toEntity())
        database.tripDao().insert(otherTrip.toEntity())
        val first = PackingListItem(UUID(0, 3), trip.id, "headlamp", quantity = 2, isPacked = true)
        val second = PackingListItem(UUID(0, 4), trip.id, "Tent")
        val other = PackingListItem(UUID(0, 5), otherTrip.id, "Camping stove")
        val repository: PackingListItemRepository = PackingListItemRepositoryImpl(dao)
        val initialEmission = CompletableDeferred<Unit>()
        val items = async {
            repository.observeItemsForTrip(trip.id)
                .onEach { if (it.isEmpty()) initialEmission.complete(Unit) }
                .first { it.size >= 2 }
        }
        withTimeout(5_000) { initialEmission.await() }
        for (item in listOf(second, other, first)) {
            dao.insert(item.toEntity())
        }

        assertEquals(listOf(first, second), withTimeout(5_000) { items.await() })
        assertEquals(first, dao.findForTrip(trip.id.toString(), first.id.toString())?.toPackingListItem())
        assertNull(dao.findForTrip(otherTrip.id.toString(), first.id.toString()))
    }

    @Test
    fun retryingTheSamePackingItemSaveDoesNotDuplicateIt() = runBlocking {
        database.tripDao().insert(trip.toEntity())
        val item = PackingListItem(UUID(0, 3), trip.id, "Water bottle", quantity = 3)
        val repository = PackingListItemRepositoryImpl(dao)

        repository.createItem(item)
        repository.createItem(item)
        assertEquals(listOf(item), repository.observeItemsForTrip(trip.id).first())
    }

    @Test
    fun updatingItemRequiresItsTripAndPreservesPackedStatus() = runBlocking {
        val otherTrip = trip.copy(id = UUID(0, 2))
        database.tripDao().insert(trip.toEntity())
        database.tripDao().insert(otherTrip.toEntity())
        val item = PackingListItem(UUID(0, 3), trip.id, "Headlamp", isPacked = true)
        val repository = PackingListItemRepositoryImpl(dao)
        repository.createItem(item)

        assertNull(repository.getItem(otherTrip.id, item.id))
        assertFalse(repository.updateItem(otherTrip.id, item.id, "Wrong trip", 2))
        assertEquals(item, repository.getItem(trip.id, item.id))
        assertTrue(repository.updateItem(trip.id, item.id, "Rechargeable headlamp", 4))
        assertEquals(item.copy(name = "Rechargeable headlamp", quantity = 4), repository.getItem(trip.id, item.id))
    }

    @Test
    fun packingAndDeletingItemsRequiresTheOwningTrip() = runBlocking {
        val otherTrip = trip.copy(id = UUID(0, 2))
        database.tripDao().insert(trip.toEntity())
        database.tripDao().insert(otherTrip.toEntity())
        val item = PackingListItem(UUID(0, 3), trip.id, "Headlamp", quantity = 2)
        val other = PackingListItem(UUID(0, 4), otherTrip.id, "Tent")
        val repository = PackingListItemRepositoryImpl(dao)
        repository.createItem(item)
        repository.createItem(other)

        assertFalse(repository.setPacked(otherTrip.id, item.id, true))
        assertFalse(repository.deleteItem(otherTrip.id, item.id))
        assertEquals(item, repository.getItem(trip.id, item.id))
        assertTrue(repository.setPacked(trip.id, item.id, true))
        assertEquals(item.copy(isPacked = true), repository.getItem(trip.id, item.id))
        assertTrue(repository.deleteItem(trip.id, item.id))
        assertTrue(repository.observeItemsForTrip(trip.id).first().isEmpty())
        assertEquals(listOf(other), repository.observeItemsForTrip(otherTrip.id).first())
    }

    @Test
    fun rejectsPackingItemsForMissingTrips() = runBlocking {
        val orphan = PackingListItem(UUID(0, 3), trip.id, "Tent")
        val failure = runCatching { dao.insert(orphan.toEntity()) }.exceptionOrNull()

        assertTrue(failure is SQLiteConstraintException)
        assertTrue(dao.observeItemsForTrip(trip.id.toString()).first().isEmpty())
    }
}
