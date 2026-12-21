package com.shruti.wanderstow.ui.trips

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.trips.cover.TripCoverRepository
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.TripRepositoryImpl
import com.shruti.wanderstow.trips.data.local.toEntity
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripsViewModelTest {
    @Test
    fun exposesLoadingEmptyAndUpdatedTripLists() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        val store = ViewModelStore()
        try {
            val dao = database.tripDao()
            val viewModel = withContext(Dispatchers.Main) {
                val covers = object : TripCoverRepository {
                    override suspend fun load(destination: String) = null
                }
                val factory = viewModelFactory { initializer { TripsViewModel(TripRepositoryImpl(dao), covers) } }
                ViewModelProvider.create(store, factory)[TripsViewModel::class]
            }
            assertEquals(TripsUiState.Loading, viewModel.uiState.value)
            assertEquals(
                TripsUiState.Content(emptyList(), emptyList()),
                withTimeout(5_000) { viewModel.uiState.filterIsInstance<TripsUiState.Content>().first() },
            )

            val active = Trip(
                id = UUID(0, 1),
                name = "Lake District weekend",
                destination = "Grasmere",
                startDate = LocalDate.of(2027, 7, 17),
                endDate = LocalDate.of(2027, 7, 19),
            )
            val archived = active.copy(
                id = UUID(0, 2),
                name = "Archived Lake District trip",
                archivedAt = Instant.parse("2027-07-21T12:00:00Z"),
            )
            val observed = async {
                viewModel.uiState.filterIsInstance<TripsUiState.Content>().first {
                    it.activeTrips.isNotEmpty() && it.archivedTrips.isNotEmpty()
                }
            }
            dao.insert(active.toEntity())
            dao.insert(archived.toEntity())

            assertEquals(
                TripsUiState.Content(listOf(active), listOf(archived)),
                withTimeout(5_000) { observed.await() },
            )
        } finally {
            withContext(Dispatchers.Main) { store.clear() }
            database.close()
        }
    }
}
