package com.shruti.wanderstow.ui.packing

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.packing.data.PackingListItemRepository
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
class PackingListViewModelTest {
    private val store = ViewModelStore()

    @After
    fun clearStore() = runBlocking {
        withContext(Dispatchers.Main) { store.clear() }
    }

    @Test
    fun observesSelectedTripAndPublishesPackingListUpdates() = runBlocking {
        val selectedTripId = UUID(0, 1)
        val items = MutableStateFlow<List<PackingListItem>>(emptyList())
        val repository = object : PackingListItemRepository {
            override suspend fun createItem(item: PackingListItem): Nothing =
                error("This test only observes packing items")

            override suspend fun getItem(tripId: UUID, id: UUID): Nothing =
                error("This test only observes packing items")

            override suspend fun updateItem(tripId: UUID, id: UUID, name: String, quantity: Int): Nothing =
                error("This test only observes packing items")

            override suspend fun deleteItem(tripId: UUID, id: UUID): Nothing =
                error("This test only observes packing items")

            override suspend fun setPacked(tripId: UUID, id: UUID, isPacked: Boolean): Nothing =
                error("This test only observes packing items")

            override fun observeItemsForTrip(tripId: UUID): MutableStateFlow<List<PackingListItem>> {
                assertEquals(selectedTripId, tripId)
                return items
            }
        }
        val viewModel = createViewModel(repository, SavedStateHandle(mapOf(TRIP_ID_ARGUMENT to selectedTripId.toString())))

        assertEquals(PackingListUiState.Loading, viewModel.uiState.value)
        val content = viewModel.uiState.filterIsInstance<PackingListUiState.Content>()
        assertEquals(PackingListUiState.Content(emptyList()), withTimeout(5_000) { content.first() })

        val headlamp = PackingListItem(UUID(0, 3), selectedTripId, "Headlamp", quantity = 2, isPacked = true)
        val tent = PackingListItem(UUID(0, 2), selectedTripId, "Tent")
        items.value = listOf(headlamp, tent)

        val updated = withTimeout(5_000) { content.first { it.items.isNotEmpty() } }
        assertEquals(PackingListUiState.Content(listOf(headlamp, tent)), updated)
    }

    @Test
    fun malformedTripIdShowsUnavailableWithoutQueryingRepository() = runBlocking {
        val repository = object : PackingListItemRepository {
            override suspend fun createItem(item: PackingListItem): Nothing =
                error("This test only observes packing items")

            override suspend fun getItem(tripId: UUID, id: UUID): Nothing =
                error("This test only observes packing items")

            override suspend fun updateItem(tripId: UUID, id: UUID, name: String, quantity: Int): Nothing =
                error("This test only observes packing items")

            override suspend fun deleteItem(tripId: UUID, id: UUID): Nothing =
                error("This test only observes packing items")

            override suspend fun setPacked(tripId: UUID, id: UUID, isPacked: Boolean): Nothing =
                error("This test only observes packing items")

            override fun observeItemsForTrip(tripId: UUID): Nothing =
                error("An invalid trip ID must never reach the repository")
        }
        val viewModel = createViewModel(repository, SavedStateHandle(mapOf(TRIP_ID_ARGUMENT to "invalid")))

        assertEquals(PackingListUiState.Unavailable, viewModel.uiState.value)
    }

    private suspend fun createViewModel(
        repository: PackingListItemRepository,
        handle: SavedStateHandle,
    ): PackingListViewModel = withContext(Dispatchers.Main) {
        val factory = viewModelFactory { initializer { PackingListViewModel(repository, handle) } }
        ViewModelProvider.create(store, factory)[PackingListViewModel::class]
    }
}
