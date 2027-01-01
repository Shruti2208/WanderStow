package com.shruti.wanderstow.ui.trips.overview.offline

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.itinerary.data.ItineraryItemRepositoryImpl
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.offline.TripPreparationCoordinator
import com.shruti.wanderstow.offline.TripPreparationState
import com.shruti.wanderstow.offline.TripPreparationStatus
import com.shruti.wanderstow.offline.data.PlacesPackRepository
import com.shruti.wanderstow.offline.data.PreparationCheckpointRepository
import com.shruti.wanderstow.offline.data.PreparationCheckpointStatus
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
import com.shruti.wanderstow.trips.cover.TripCoverRepository
import com.shruti.wanderstow.trips.data.TripRepositoryImpl
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import com.shruti.wanderstow.ui.trips.overview.TripOverviewUiState
import com.shruti.wanderstow.ui.trips.overview.TripOverviewViewModel
import com.shruti.wanderstow.ui.trips.readiness.MapCoverage
import com.shruti.wanderstow.ui.trips.readiness.Readiness
import com.shruti.wanderstow.ui.trips.readiness.TripOfflineReadinessUiState
import com.shruti.wanderstow.weather.DailyForecast
import com.shruti.wanderstow.weather.data.CachedForecast
import com.shruti.wanderstow.weather.data.ForecastRefreshResult
import com.shruti.wanderstow.weather.data.OpenMeteoForecast
import com.shruti.wanderstow.weather.data.WeatherRepository
import com.shruti.wanderstow.weather.data.WeatherRepositoryImpl
import com.shruti.wanderstow.weather.data.local.ForecastEntity
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripPreparationTest {
    @Test
    fun downloadsAllApplicableComponentsAndResumesOnlyTheMapAfterFailureAndCancellation() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        val store = ViewModelStore()
        try {
            val date = LocalDate.of(2027, 7, 17)
            val trip = Trip(UUID.randomUUID(), "Lake District", "Grasmere", date, date)
            val trips = TripRepositoryImpl(db.tripDao())
            trips.createTrip(trip)
            val allowWeather = CompletableDeferred<Unit>()
            val allowPlaces = CompletableDeferred<Unit>()
            val allowMapFailure = CompletableDeferred<Unit>()
            var weatherCalls = 0
            var placesCalls = 0
            val map = FakeOfflineMapDownloader(OfflineMapStatus.NotSaved).apply {
                onDownload = {
                    when (attempts) {
                        1 -> {
                            allowMapFailure.await()
                            OfflineMapStatus.Failed
                        }
                        2 -> awaitCancellation()
                        else -> OfflineMapStatus.Ready
                    }
                }
            }
            val forecast = MutableStateFlow<CachedForecast?>(null)
            val weather = object : WeatherRepository {
                override fun observeForecast(tripId: UUID) = forecast
                override suspend fun refresh(trip: Trip): ForecastRefreshResult {
                    weatherCalls++
                    allowWeather.await()
                    forecast.value = CachedForecast(
                        trip.destination, "Grasmere", Instant.now(), listOf(DailyForecast(date, 20.0, 10.0, 20)),
                    )
                    return ForecastRefreshResult.Updated
                }
            }
            val campsite = NearbyAmenity(AmenityType.Campsite, "Rydal Hall", 54.45, -2.98, 3_200f)
            val placeSearch = object : PlaceSearch {
                override suspend fun search(query: String) = listOf(PlaceSearchResult("Grasmere", null, 54.46, -3.02))
            }
            val amenities = object : AmenityDiscovery {
                override suspend fun findNear(destination: PlaceSearchResult): List<NearbyAmenity> {
                    placesCalls++
                    allowPlaces.await()
                    return listOf(campsite)
                }
            }
            val placesPacks = PlacesPackRepository(db.placesPackDao(), placeSearch, amenities)
            val checkpoints = PreparationCheckpointRepository(db.preparationCheckpointDao())
            val factory = viewModelFactory {
                initializer {
                    TripOverviewViewModel(
                        trips,
                        ItineraryItemRepositoryImpl(db.itineraryItemDao()),
                        PackingListItemRepositoryImpl(db.packingListItemDao()),
                        SavedPlaceRepositoryImpl(db.savedPlaceDao()),
                        weather,
                        placesPacks,
                        TripPreparationCoordinator(weather, placesPacks, checkpoints, map),
                        EmptyTripCoverRepository,
                        SavedStateHandle(mapOf(TRIP_ID_ARGUMENT to trip.id.toString())),
                    )
                }
            }
            val viewModel = withContext(Dispatchers.Main) {
                ViewModelProvider.create(store, factory)[TripOverviewViewModel::class]
            }
            val content = viewModel.uiState.filterIsInstance<TripOverviewUiState.Content>()

            withTimeout(5_000) {
                content.first()
                withContext(Dispatchers.Main) { viewModel.prepareTrip() }
                content.first { it.preparation.status == TripPreparationStatus.DownloadingWeather }
                allowWeather.complete(Unit)
                content.first { it.preparation.status == TripPreparationStatus.DownloadingPlaces }
                allowPlaces.complete(Unit)
                content.first { it.preparation.status == TripPreparationStatus.DownloadingMap }
                allowMapFailure.complete(Unit)
                val ready = content.first {
                    it.preparation.status == TripPreparationStatus.Complete &&
                        it.offlineReadiness == TripOfflineReadinessUiState(
                            Readiness.Ready, Readiness.Ready, MapCoverage.Inside, savedPlacesOutsideMap = 0,
                            mapStatus = OfflineMapStatus.Failed,
                        )
                }
                assertEquals(TripPreparationState(TripPreparationStatus.Complete, true, true), ready.preparation)
                assertEquals(listOf(campsite), ready.downloadedPlaces?.amenities)
                assertEquals(OfflineMapStatus.Failed, map.status.value)
                withContext(Dispatchers.Main) { viewModel.prepareTrip() }
                map.status.first { it == OfflineMapStatus.Downloading }
                withContext(Dispatchers.Main) { viewModel.cancelPreparation() }
                content.first { it.preparation.status == TripPreparationStatus.Cancelled }
                assertEquals(OfflineMapStatus.Paused, map.status.value)
                withContext(Dispatchers.Main) { viewModel.prepareTrip() }
                map.status.first { it == OfflineMapStatus.Ready }
                assertEquals(3, map.attempts)
                assertEquals(1, weatherCalls)
                assertEquals(1, placesCalls)
            }
        } finally {
            withContext(Dispatchers.Main) { store.clear() }
            db.close()
        }
    }

    @Test
    fun resumesAfterRoomReopensAndKeepsWeatherCommittedBeforeCheckpoint() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "preparation-recovery-${UUID.randomUUID()}.db"
        val tripDate = LocalDate.of(2027, 7, 17)
        val trip = Trip(UUID.randomUUID(), "Lake District", "Windermere", tripDate, tripDate)
        val id = trip.id.toString()
        val store = ViewModelStore()
        val originalPlace = DownloadedAmenityEntity(id, 0, AmenityType.Campsite, "Old campsite", 54.46, -3.02, 90f)
        val refreshedPlace = NearbyAmenity(AmenityType.Campsite, "New campsite", 54.45, -2.98, 3_200f)
        val storedForecast = ForecastEntity(
            id, tripDate.toEpochDay(), trip.destination, trip.destination, Instant.now().toEpochMilli(), 20.0, 10.0, 20,
        )

        try {
            val original = Room.databaseBuilder(context, WanderStowDatabase::class.java, databaseName).build()
            try {
                TripRepositoryImpl(original.tripDao()).createTrip(trip)
                original.placesPackDao().replace(
                    PlacesPackEntity(id, trip.destination, storedForecast.updatedAtMillis - 60_000),
                    listOf(originalPlace),
                )
                val checkpoints = PreparationCheckpointRepository(original.preparationCheckpointDao())
                checkpoints.start(trip, weatherDownloaded = false, placesDownloaded = false)
                val start = checkNotNull(checkpoints.observe(trip.id).first()).startedAt.toEpochMilli()
                original.forecastDao().replace(id, listOf(storedForecast.copy(updatedAtMillis = start)))
                // Simulate an exit after Weather was written but before the attempt recorded that success.
            } finally {
                original.close()
            }

            val reopened = Room.databaseBuilder(context, WanderStowDatabase::class.java, databaseName).build()
            try {
                val search = object : PlaceSearch {
                    override suspend fun search(query: String) =
                        listOf(PlaceSearchResult("Windermere", null, 54.38, -2.91))
                }
                val reader = WeatherRepositoryImpl(reopened.forecastDao(), search, OpenMeteoForecast())
                var weatherCalls = 0
                val weather = object : WeatherRepository by reader {
                    override suspend fun refresh(trip: Trip): ForecastRefreshResult {
                        weatherCalls++
                        return ForecastRefreshResult.OutsideForecastWindow
                    }
                }
                val places = object : AmenityDiscovery {
                    override suspend fun findNear(destination: PlaceSearchResult) = listOf(refreshedPlace)
                }
                val placesPacks = PlacesPackRepository(reopened.placesPackDao(), search, places)
                val checkpoints = PreparationCheckpointRepository(reopened.preparationCheckpointDao())
                val map = FakeOfflineMapDownloader(OfflineMapStatus.NotSaved)
                val factory = viewModelFactory {
                    initializer {
                        TripOverviewViewModel(
                            TripRepositoryImpl(reopened.tripDao()), ItineraryItemRepositoryImpl(reopened.itineraryItemDao()),
                            PackingListItemRepositoryImpl(reopened.packingListItemDao()),
                            SavedPlaceRepositoryImpl(reopened.savedPlaceDao()), weather,
                            placesPacks, TripPreparationCoordinator(weather, placesPacks, checkpoints, map),
                            EmptyTripCoverRepository,
                            SavedStateHandle(mapOf(TRIP_ID_ARGUMENT to id)),
                        )
                    }
                }
                val viewModel = withContext(Dispatchers.Main) {
                    ViewModelProvider.create(store, factory)[TripOverviewViewModel::class]
                }
                withTimeout(5_000) {
                    val content = viewModel.uiState.filterIsInstance<TripOverviewUiState.Content>()
                    val recovered = content.first()
                    assertEquals(
                        TripPreparationState(TripPreparationStatus.Interrupted, weatherDownloaded = true),
                        recovered.preparation,
                    )
                    assertEquals(listOf(originalPlace.name), recovered.downloadedPlaces?.amenities?.map { it.name })
                    val before = reopened.forecastDao().observeForTrip(id).first()

                    withContext(Dispatchers.Main) { viewModel.prepareTrip() }
                    // Room's cache flow and the coordinator's progress flow publish independently.
                    val completed = content.first {
                        it.preparation.status == TripPreparationStatus.Complete &&
                            it.downloadedPlaces?.amenities == listOf(refreshedPlace)
                    }
                    assertEquals(TripPreparationState(TripPreparationStatus.Complete, true, true), completed.preparation)
                    assertEquals(listOf(refreshedPlace), completed.downloadedPlaces?.amenities)
                    assertEquals(before, reopened.forecastDao().observeForTrip(id).first())
                    assertEquals(0, weatherCalls)
                    assertEquals(1, map.attempts)
                    assertEquals(PlaceSearchResult("Windermere", null, 54.38, -2.91), map.lastDestination)
                    assertEquals(PreparationCheckpointStatus.Complete, checkpoints.observe(trip.id).first()?.status)
                }
            } finally {
                withContext(Dispatchers.Main) { store.clear() }
                reopened.close()
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }
}


internal object EmptyTripCoverRepository : TripCoverRepository {
    override suspend fun load(destination: String) = null
}
