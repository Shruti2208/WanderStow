package com.shruti.wanderstow.ui.trips.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.TripLists
import com.shruti.wanderstow.trips.data.TripRepositoryImpl
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripFormViewModelTest {
    private lateinit var database: WanderStowDatabase
    private lateinit var repository: TripRepositoryImpl
    private val store = ViewModelStore()

    @Before
    fun openDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        repository = TripRepositoryImpl(database.tripDao())
    }

    @After
    fun closeDatabase() = runBlocking {
        withContext(Dispatchers.Main) { store.clear() }
        database.close()
    }

    @Test
    fun missingFieldsPastStartAndNonIncreasingDatesDoNotSave() = runBlocking {
        val viewModel = createViewModel(SavedStateHandle())
        withContext(Dispatchers.Main) { viewModel.save() }
        assertTrue(viewModel.uiState.value.showValidation)
        assertEquals(TripFormStatus.Editing, viewModel.uiState.value.status)
        assertTrue(repository.activeTrips.first().isEmpty())

        val today = LocalDate.now()
        withContext(Dispatchers.Main) {
            viewModel.setName("Weekend walk")
            viewModel.setDestination("Grasmere")
            viewModel.setStartDate(today.minusDays(1))
            viewModel.setEndDate(today.plusDays(1))
            viewModel.save()
        }
        assertEquals(TripFormStatus.Editing, viewModel.uiState.value.status)
        assertTrue(repository.activeTrips.first().isEmpty())

        val start = today.plusDays(2)
        for (end in listOf(start.minusDays(1), start)) {
            withContext(Dispatchers.Main) {
                viewModel.setStartDate(start)
                viewModel.setEndDate(end)
                viewModel.save()
            }
            assertTrue(viewModel.uiState.value.datesOutOfOrder)
            assertEquals(TripFormStatus.Editing, viewModel.uiState.value.status)
            assertTrue(repository.activeTrips.first().isEmpty())
        }
    }

    @Test
    fun savesATripStartingTodayAndRetriesARestoredDraftWithoutDuplicatingIt() = runBlocking {
        val handle = SavedStateHandle()
        val viewModel = createViewModel(handle)
        val day = LocalDate.now()
        val end = day.plusDays(1)
        withContext(Dispatchers.Main) {
            viewModel.setName(" Weekend walk ")
            viewModel.setDestination(" Grasmere ")
            viewModel.setStartDate(day)
            viewModel.setEndDate(end)
            viewModel.save()
            viewModel.save()
        }
        withTimeout(5_000) { viewModel.uiState.first { it.status == TripFormStatus.Saved } }

        val saved = repository.activeTrips.first().single()
        assertEquals("Weekend walk", saved.name)
        assertEquals("Grasmere", saved.destination)
        assertEquals(day, saved.startDate)
        assertEquals(end, saved.endDate)

        withContext(Dispatchers.Main) { store.clear() }
        val restored = createViewModel(handle)
        withContext(Dispatchers.Main) { restored.save() }
        withTimeout(5_000) { restored.uiState.first { it.status == TripFormStatus.Saved } }
        assertEquals(listOf(saved), repository.activeTrips.first())
    }

    @Test
    fun editPrefillsValidatesAndUpdatesTheSameTripAfterDraftRestoration() = runBlocking {
        val trip = lakeDistrictTrip()
        repository.createTrip(trip)
        val handle = SavedStateHandle(mapOf(TRIP_ID_ARGUMENT to trip.id.toString()))
        val editor = createViewModel(handle)
        val loaded = withTimeout(5_000) { editor.uiState.first { it.status == TripFormStatus.Editing } }
        assertTrue(loaded.isEditing)
        assertEquals(trip.name, loaded.name)
        assertEquals(trip.destination, loaded.destination)
        assertEquals(trip.startDate, loaded.startDate)
        assertEquals(trip.endDate, loaded.endDate)

        withContext(Dispatchers.Main) { editor.setStartDate(trip.endDate.minusDays(1)) }
        assertEquals(trip.endDate, editor.uiState.value.endDate)

        val newStart = trip.endDate.plusDays(1)
        withContext(Dispatchers.Main) {
            editor.setName("Grasmere walk")
            editor.setDestination("Rydal")
            editor.setStartDate(newStart)
            editor.save()
        }
        assertNull(editor.uiState.value.endDate)
        assertTrue(editor.uiState.value.showValidation)
        assertEquals(listOf(trip), repository.activeTrips.first())

        withContext(Dispatchers.Main) { store.clear() }
        val restored = createViewModel(handle)
        assertEquals("Grasmere walk", restored.uiState.value.name)
        assertEquals(newStart, restored.uiState.value.startDate)
        assertNull(restored.uiState.value.endDate)
        withContext(Dispatchers.Main) {
            restored.setEndDate(newStart)
            restored.save()
        }
        assertTrue(restored.uiState.value.showValidation)
        assertEquals(TripFormStatus.Editing, restored.uiState.value.status)
        assertEquals(listOf(trip), repository.activeTrips.first())

        val newEnd = newStart.plusDays(1)
        withContext(Dispatchers.Main) {
            restored.setEndDate(newEnd)
            restored.save()
        }
        withTimeout(5_000) { restored.uiState.first { it.status == TripFormStatus.Saved } }
        assertEquals(
            listOf(trip.copy(name = "Grasmere walk", destination = "Rydal", startDate = newStart, endDate = newEnd)),
            repository.activeTrips.first(),
        )
    }

    @Test
    fun archivedTripsAreUnavailableAndCannotBeUpdated() = runBlocking {
        val archived = lakeDistrictTrip().copy(archivedAt = Instant.parse("2027-07-21T12:00:00Z"))
        repository.createTrip(archived)
        val editor = createViewModel(SavedStateHandle(mapOf(TRIP_ID_ARGUMENT to archived.id.toString())))
        val state = withTimeout(5_000) { editor.uiState.first { it.status == TripFormStatus.Unavailable } }

        assertFalse(state.canEdit)
        assertFalse(repository.updateActiveTrip(archived.copy(name = "Updated name")))
        assertEquals(listOf(archived), repository.archivedTrips.first())
        assertTrue(repository.activeTrips.first().isEmpty())
    }

    @Test
    fun archivesTheSavedTripAndMovesItBetweenListsInOneEmission() = runBlocking {
        val trip = lakeDistrictTrip()
        repository.createTrip(trip)
        val form = createViewModel(SavedStateHandle(mapOf(TRIP_ID_ARGUMENT to trip.id.toString())))
        withTimeout(5_000) { form.uiState.first { it.status == TripFormStatus.Editing } }

        val initial = CompletableDeferred<Unit>()
        val snapshots = async {
            repository.tripLists.onEach { initial.complete(Unit) }.take(2).toList()
        }
        withTimeout(5_000) { initial.await() }

        withContext(Dispatchers.Main) {
            form.setName("Unsaved name")
            form.archive()
            form.archive()
        }
        withTimeout(5_000) { form.uiState.first { it.status == TripFormStatus.Archived } }

        val archived = repository.archivedTrips.first().single()
        assertNotNull(archived.archivedAt)
        assertEquals(trip, archived.copy(archivedAt = null))
        assertEquals(
            listOf(TripLists(listOf(trip), emptyList()), TripLists(emptyList(), listOf(archived))),
            withTimeout(5_000) { snapshots.await() },
        )
        assertFalse(repository.archiveTrip(trip.id, Instant.MAX))
        assertEquals(listOf(archived), repository.archivedTrips.first())
    }

    private fun lakeDistrictTrip() = Trip(
        id = UUID(0, 1),
        name = "Weekend walk",
        destination = "Grasmere",
        startDate = LocalDate.of(2027, 7, 17),
        endDate = LocalDate.of(2027, 7, 19),
    )

    private suspend fun createViewModel(handle: SavedStateHandle): TripFormViewModel =
        withContext(Dispatchers.Main) {
            val factory = viewModelFactory { initializer { TripFormViewModel(repository, handle) } }
            ViewModelProvider.create(store, factory)[TripFormViewModel::class]
        }
}
