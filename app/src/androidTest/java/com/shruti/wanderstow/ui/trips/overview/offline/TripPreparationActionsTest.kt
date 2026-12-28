package com.shruti.wanderstow.ui.trips.overview.offline

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.R
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.itinerary.data.ItineraryItemRepositoryImpl
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.offline.TripPreparationCoordinator
import com.shruti.wanderstow.offline.TripPreparationStatus
import com.shruti.wanderstow.offline.data.PlacesPackRepository
import com.shruti.wanderstow.offline.data.PreparationCheckpointRepository
import com.shruti.wanderstow.offline.data.local.DownloadedAmenityEntity
import com.shruti.wanderstow.offline.data.local.PlacesPackEntity
import com.shruti.wanderstow.packing.data.PackingListItemRepositoryImpl
import com.shruti.wanderstow.places.amenity.AmenityDiscovery
import com.shruti.wanderstow.places.amenity.AmenityType
import com.shruti.wanderstow.places.amenity.NearbyAmenity
import com.shruti.wanderstow.places.data.SavedPlaceRepositoryImpl
import com.shruti.wanderstow.places.search.PlaceSearch
import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.TripRepositoryImpl
import com.shruti.wanderstow.ui.theme.WanderStowTheme
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import com.shruti.wanderstow.ui.trips.overview.TripOverviewUiState
import com.shruti.wanderstow.ui.trips.overview.TripOverviewViewModel
import com.shruti.wanderstow.weather.data.ForecastRefreshResult
import com.shruti.wanderstow.weather.data.OpenMeteoForecast
import com.shruti.wanderstow.weather.data.WeatherRepository
import com.shruti.wanderstow.weather.data.WeatherRepositoryImpl
import com.shruti.wanderstow.weather.data.local.ForecastEntity
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripPreparationActionsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun cancellationAndFailedRetryKeepSavedDownloadsAndRetrySkipsFinishedWeather() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        val store = ViewModelStore()
        val trip = Trip(UUID.randomUUID(), "Lake District", "Grasmere", LocalDate.of(2027, 7, 17), LocalDate.of(2027, 7, 17))
        val tripId = trip.id.toString()
        val now = Instant.now().toEpochMilli()
        val originalForecast = ForecastEntity(tripId, trip.startDate.toEpochDay(), trip.destination, trip.destination,
            now, 15.0, 7.0, 10)
        val updatedForecast = originalForecast.copy(highCelsius = 20.0)
        val originalPlace = DownloadedAmenityEntity(tripId, 0, AmenityType.Campsite, "Original campsite", 54.45, -2.98, 3_200f)
        val updatedPlace = NearbyAmenity(AmenityType.Campsite, "New campsite", 54.45, -2.98, 3_200f)
        val trips = TripRepositoryImpl(db.tripDao())
        val forecastDao = db.forecastDao()
        val placesDao = db.placesPackDao()
        var weatherAttempts = 0
        var placesAttempts = 0
        val search = object : PlaceSearch {
            override suspend fun search(query: String) = listOf(PlaceSearchResult("Grasmere", null, 54.46, -3.02))
        }
        val weatherReader = WeatherRepositoryImpl(forecastDao, search, OpenMeteoForecast())
        val weather = object : WeatherRepository {
            override fun observeForecast(tripId: UUID) = weatherReader.observeForecast(tripId)
            override suspend fun refresh(trip: Trip): ForecastRefreshResult {
                if (++weatherAttempts == 1) awaitCancellation()
                forecastDao.replace(tripId, listOf(updatedForecast))
                return ForecastRefreshResult.Updated
            }
        }
        val amenities = object : AmenityDiscovery {
            override suspend fun findNear(destination: PlaceSearchResult): List<NearbyAmenity> =
                when (++placesAttempts) {
                    1 -> awaitCancellation()
                    2 -> throw IOException("Provider unavailable")
                    else -> listOf(updatedPlace)
                }
        }

        try {
            runBlocking {
                trips.createTrip(trip)
                forecastDao.replace(tripId, listOf(originalForecast))
                placesDao.replace(PlacesPackEntity(tripId, trip.destination, now), listOf(originalPlace))
            }
            val placesPacks = PlacesPackRepository(placesDao, search, amenities)
            val checkpoints = PreparationCheckpointRepository(db.preparationCheckpointDao())
            val factory = viewModelFactory {
                initializer {
                    TripOverviewViewModel(
                        trips, ItineraryItemRepositoryImpl(db.itineraryItemDao()),
                        PackingListItemRepositoryImpl(db.packingListItemDao()),
                        SavedPlaceRepositoryImpl(db.savedPlaceDao()), weather,
                        placesPacks,
                        TripPreparationCoordinator(
                            weather, placesPacks, checkpoints, FakeOfflineMapDownloader(OfflineMapStatus.Ready),
                        ),
                        EmptyTripCoverRepository,
                        SavedStateHandle(mapOf(TRIP_ID_ARGUMENT to tripId)),
                    )
                }
            }
            val viewModel = compose.runOnIdle {
                ViewModelProvider.create(store, factory)[TripOverviewViewModel::class]
            }
            compose.setContent {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val content = state as? TripOverviewUiState.Content
                WanderStowTheme {
                    if (content != null) {
                        Column {
                            TripDownloadAction(
                                content.preparation, OfflineMapStatus.Ready, content.usesGrasmereMap,
                                viewModel::prepareTrip, viewModel::cancelPreparation,
                            )
                        }
                    }
                }
            }
            fun tap(label: Int) = compose.onNodeWithText(context.getString(label)).performClick()
            fun waitForStatus(status: TripPreparationStatus) {
                compose.waitUntil(5_000) {
                    (viewModel.uiState.value as? TripOverviewUiState.Content)?.preparation?.status == status
                }
            }

            compose.waitUntil(5_000) { viewModel.uiState.value is TripOverviewUiState.Content }
            tap(R.string.trip_pack_prepare)
            waitForStatus(TripPreparationStatus.DownloadingWeather)
            tap(android.R.string.cancel)
            waitForStatus(TripPreparationStatus.Cancelled)
            runBlocking {
                assertEquals(listOf(originalForecast), forecastDao.observeForTrip(tripId).first())
                assertEquals(listOf(originalPlace), placesDao.observe(tripId).first()?.amenities)
            }

            tap(R.string.trip_pack_retry)
            waitForStatus(TripPreparationStatus.DownloadingPlaces)
            tap(android.R.string.cancel)
            waitForStatus(TripPreparationStatus.Cancelled)

            tap(R.string.trip_pack_retry)
            waitForStatus(TripPreparationStatus.Complete)
            runBlocking {
                assertEquals(listOf(updatedForecast), forecastDao.observeForTrip(tripId).first())
                assertEquals(listOf(originalPlace), placesDao.observe(tripId).first()?.amenities)
            }

            tap(R.string.trip_pack_retry)
            compose.waitUntil(5_000) {
                val state = viewModel.uiState.value as? TripOverviewUiState.Content
                state?.preparation?.placesDownloaded == true && state.downloadedPlaces?.amenities == listOf(updatedPlace)
            }
            assertEquals(2, weatherAttempts)
            assertEquals(3, placesAttempts)
            runBlocking { assertEquals(listOf(updatedForecast), forecastDao.observeForTrip(tripId).first()) }
        } finally {
            compose.runOnIdle { store.clear() }
            db.close()
        }
    }
}
