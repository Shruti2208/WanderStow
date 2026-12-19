package com.shruti.wanderstow.ui.places

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.places.data.SavedPlaceRepository
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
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
class SavedPlacesViewModelTest {
    private val store = ViewModelStore()

    @After
    fun clearStore() = runBlocking {
        withContext(Dispatchers.Main) { store.clear() }
    }

    @Test
    fun observesSelectedTripAndPublishesOrderedPlaces() = runBlocking {
        val selectedTripId = UUID(0, 1)
        val places = MutableStateFlow<List<SavedPlace>>(emptyList())
        val repository = object : SavedPlaceRepository {
            override suspend fun createPlace(place: SavedPlace): Nothing =
                error("This test only observes saved places")

            override suspend fun getPlace(tripId: UUID, id: UUID): Nothing =
                error("This test only observes saved places")

            override suspend fun updatePlace(place: SavedPlace): Nothing =
                error("This test only observes saved places")

            override suspend fun deletePlace(tripId: UUID, id: UUID): Nothing =
                error("This test only observes saved places")

            override fun observePlacesForTrip(tripId: UUID): MutableStateFlow<List<SavedPlace>> {
                assertEquals(selectedTripId, tripId)
                return places
            }
        }
        val handle = SavedStateHandle(mapOf(TRIP_ID_ARGUMENT to selectedTripId.toString()))
        val viewModel = createViewModel(repository, handle)

        assertEquals(SavedPlacesUiState.Loading, viewModel.uiState.value)
        val content = viewModel.uiState.filterIsInstance<SavedPlacesUiState.Content>()
        assertEquals(SavedPlacesUiState.Content(emptyList()), withTimeout(5_000) { content.first() })

        val first = SavedPlace(UUID(0, 3), selectedTripId, "Grasmere", latitude = 54.46, longitude = -3.02)
        val second = SavedPlace(UUID(0, 2), selectedTripId, "Ullswater", latitude = 54.57, longitude = -2.89)
        places.value = listOf(first, second)

        val updated = withTimeout(5_000) { content.first { it.places.isNotEmpty() } }
        assertEquals(SavedPlacesUiState.Content(listOf(first, second)), updated)
    }

    @Test
    fun malformedTripIdShowsUnavailableWithoutQueryingRepository() = runBlocking {
        val repository = object : SavedPlaceRepository {
            override suspend fun createPlace(place: SavedPlace): Nothing =
                error("This test only observes saved places")

            override suspend fun getPlace(tripId: UUID, id: UUID): Nothing =
                error("This test only observes saved places")

            override suspend fun updatePlace(place: SavedPlace): Nothing =
                error("This test only observes saved places")

            override suspend fun deletePlace(tripId: UUID, id: UUID): Nothing =
                error("This test only observes saved places")

            override fun observePlacesForTrip(tripId: UUID): Nothing =
                error("An invalid trip ID must never reach the repository")
        }
        val viewModel = createViewModel(repository, SavedStateHandle(mapOf(TRIP_ID_ARGUMENT to "invalid")))

        assertEquals(SavedPlacesUiState.Unavailable, viewModel.uiState.value)
    }

    private suspend fun createViewModel(
        repository: SavedPlaceRepository,
        handle: SavedStateHandle,
    ): SavedPlacesViewModel = withContext(Dispatchers.Main) {
        val factory = viewModelFactory { initializer { SavedPlacesViewModel(repository, handle) } }
        ViewModelProvider.create(store, factory)[SavedPlacesViewModel::class]
    }
}
