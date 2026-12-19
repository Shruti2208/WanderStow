package com.shruti.wanderstow.ui.itinerary

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.itinerary.data.ItineraryItemRepository
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ItineraryViewModelTest {
    private val store = ViewModelStore()

    @After
    fun clearStore() = runBlocking {
        withContext(Dispatchers.Main) { store.clear() }
    }

    @Test
    fun observesSelectedTripAndPublishesOrderedUpdates() = runBlocking {
        val selectedTripId = UUID(0, 1)
        val items = MutableStateFlow<List<ItineraryItem>>(emptyList())
        val repository = object : ItineraryItemRepository {
            override suspend fun appendItem(
                id: UUID, tripId: UUID, date: LocalDate, title: String, notes: String?,
            ): Nothing = error("The itinerary list does not write items")

            override suspend fun getItem(tripId: UUID, id: UUID): Nothing =
                error("The itinerary list does not load individual items")

            override suspend fun updateItem(
                id: UUID, tripId: UUID, date: LocalDate, title: String, notes: String?,
            ): Nothing = error("The itinerary list does not write items")

            override suspend fun deleteItem(tripId: UUID, id: UUID): Nothing =
                error("The itinerary list does not delete items")

            override suspend fun moveItemBefore(tripId: UUID, date: LocalDate, id: UUID, beforeId: UUID): Nothing =
                error("This test does not reorder items")

            override fun observeItemsForTrip(tripId: UUID): MutableStateFlow<List<ItineraryItem>> {
                assertEquals(selectedTripId, tripId)
                return items
            }
        }
        val handle = SavedStateHandle(mapOf(TRIP_ID_ARGUMENT to selectedTripId.toString()))
        val viewModel = createViewModel(repository, handle)

        assertEquals(ItineraryUiState.Loading, viewModel.uiState.value)
        assertEquals(
            ItineraryUiState.Content(emptyList()),
            withTimeout(5_000) { viewModel.uiState.filterIsInstance<ItineraryUiState.Content>().first() },
        )

        val first = ItineraryItem(
            id = UUID(0, 3),
            tripId = selectedTripId,
            date = LocalDate.of(2027, 7, 17),
            title = "Set up camp",
            position = 0,
        )
        val second = first.copy(id = UUID(0, 2), title = "Riverside walk", position = 1)
        items.value = listOf(first, second)

        val updated = withTimeout(5_000) {
            viewModel.uiState.filterIsInstance<ItineraryUiState.Content>().first { it.items.isNotEmpty() }
        }
        assertEquals(ItineraryUiState.Content(listOf(first, second)), updated)
    }

    @Test
    fun malformedTripIdShowsUnavailableWithoutQueryingRepository() = runBlocking {
        val repository = object : ItineraryItemRepository {
            override suspend fun appendItem(
                id: UUID, tripId: UUID, date: LocalDate, title: String, notes: String?,
            ): Nothing = error("The itinerary list does not write items")

            override suspend fun getItem(tripId: UUID, id: UUID): Nothing =
                error("The itinerary list does not load individual items")

            override suspend fun updateItem(
                id: UUID, tripId: UUID, date: LocalDate, title: String, notes: String?,
            ): Nothing = error("The itinerary list does not write items")

            override suspend fun deleteItem(tripId: UUID, id: UUID): Nothing =
                error("The itinerary list does not delete items")

            override suspend fun moveItemBefore(tripId: UUID, date: LocalDate, id: UUID, beforeId: UUID): Nothing =
                error("This test does not reorder items")

            override fun observeItemsForTrip(tripId: UUID): Nothing =
                error("An invalid trip ID must never reach the repository")
        }
        val handle = SavedStateHandle(mapOf(TRIP_ID_ARGUMENT to "invalid"))
        val viewModel = createViewModel(repository, handle)

        assertEquals(ItineraryUiState.Unavailable, viewModel.uiState.value)
    }

    private suspend fun createViewModel(
        repository: ItineraryItemRepository,
        handle: SavedStateHandle,
    ): ItineraryViewModel = withContext(Dispatchers.Main) {
        val factory = viewModelFactory { initializer { ItineraryViewModel(repository, handle) } }
        ViewModelProvider.create(store, factory)[ItineraryViewModel::class]
    }
}
