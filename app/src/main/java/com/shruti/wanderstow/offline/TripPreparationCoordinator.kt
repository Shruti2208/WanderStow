package com.shruti.wanderstow.offline

import com.shruti.wanderstow.maps.OfflineMapDownloader
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.offline.data.PlacesPackRepository
import com.shruti.wanderstow.offline.data.PreparationCheckpointRepository
import com.shruti.wanderstow.offline.data.PreparationCheckpointStatus
import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.weather.TripWeatherStatus
import com.shruti.wanderstow.weather.data.ForecastRefreshResult
import com.shruti.wanderstow.weather.data.WeatherRepository
import dagger.hilt.android.scopes.ViewModelScoped
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@ViewModelScoped
internal class TripPreparationCoordinator @Inject constructor(
    private val weatherRepository: WeatherRepository,
    private val placesPackRepository: PlacesPackRepository,
    private val preparationCheckpoints: PreparationCheckpointRepository,
    private val offlineMap: OfflineMapDownloader,
) {
    private var preparationJob: Job? = null
    private val livePreparation = MutableStateFlow<Pair<Trip, TripPreparationState>?>(null)
    private val mutableWeatherRefresh = MutableStateFlow<Pair<Trip, TripWeatherStatus>?>(null)
    val weatherRefresh = mutableWeatherRefresh.asStateFlow()
    fun observeMap(trip: Trip) = offlineMap.observe(trip)

    fun observe(tripId: UUID): Flow<TripPreparationSnapshot> = combine(
        livePreparation,
        preparationCheckpoints.observe(tripId).catch { emit(null) },
    ) { live, saved -> TripPreparationSnapshot(live, saved) }

    fun prepareTrip(
        scope: CoroutineScope,
        trip: Trip,
        state: TripPreparationState,
        resumeMap: Boolean,
    ) {
        if (isDownloadRunning()) return

        val previous = state.takeIf { it.canRetry || resumeMap }
        var progress = TripPreparationState(
            weatherDownloaded = previous?.weatherDownloaded == true,
            placesDownloaded = previous?.placesDownloaded == true,
        )
        livePreparation.value = trip to progress.copy(
            status = when {
                !progress.weatherDownloaded -> TripPreparationStatus.DownloadingWeather
                !progress.placesDownloaded -> TripPreparationStatus.DownloadingPlaces
                else -> TripPreparationStatus.DownloadingMap
            },
        )
        // Finish cancellation before allowing a retry, so an old attempt cannot update a newer one.
        preparationJob = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            var attemptId: UUID? = null
            var resolvedDestination: PlaceSearchResult? = null
            try {
                attemptId = preparationCheckpoints.start(trip, progress.weatherDownloaded, progress.placesDownloaded)
                if (!progress.weatherDownloaded) {
                    val downloaded = downloadWeather(trip) == TripWeatherStatus.Idle
                    ensureActive()
                    progress = progress.copy(weatherDownloaded = downloaded)
                    preparationCheckpoints.saveProgress(
                        trip.id, attemptId, progress.weatherDownloaded, progress.placesDownloaded,
                        PreparationCheckpointStatus.InProgress,
                    )
                }
                if (!progress.placesDownloaded) {
                    livePreparation.value = trip to progress.copy(status = TripPreparationStatus.DownloadingPlaces)
                    val downloaded = downloadPlaces(trip) { resolvedDestination = it }
                    ensureActive()
                    progress = progress.copy(placesDownloaded = downloaded)
                }
                preparationCheckpoints.saveProgress(
                    trip.id, attemptId, progress.weatherDownloaded, progress.placesDownloaded,
                    PreparationCheckpointStatus.Complete,
                )
                val map = offlineMap.observe(trip).first { it.status != OfflineMapStatus.Checking }
                if (map.status.canDownload) {
                    val cachedDestination = if (resolvedDestination == null && map.region == null) {
                        placesPackRepository.observe(trip.id).first()
                            ?.takeIf { it.destination == trip.destination }
                            ?.let { pack ->
                                val latitude = pack.destinationLatitude ?: return@let null
                                val longitude = pack.destinationLongitude ?: return@let null
                                PlaceSearchResult(pack.destination, null, latitude, longitude)
                            }
                    } else null
                    livePreparation.value = trip to progress.copy(status = TripPreparationStatus.DownloadingMap)
                    offlineMap.downloadForTrip(trip, resolvedDestination ?: cachedDestination)
                    ensureActive()
                }
                livePreparation.value = trip to progress.copy(status = TripPreparationStatus.Complete)
            } catch (cancelled: CancellationException) {
                if (livePreparation.value?.second?.status == TripPreparationStatus.Cancelling) {
                    if (attemptId != null) withContext(NonCancellable) {
                        runCatching {
                            preparationCheckpoints.saveProgress(
                                trip.id, attemptId, progress.weatherDownloaded, progress.placesDownloaded,
                                PreparationCheckpointStatus.Cancelled,
                            )
                        }
                    }
                    livePreparation.value = trip to progress.copy(status = TripPreparationStatus.Cancelled)
                }
                throw cancelled
            } catch (_: Exception) {
                // Keep whatever was already committed, even if checkpoint storage fails.
                livePreparation.value = trip to progress.copy(status = TripPreparationStatus.Interrupted)
            }
        }
    }

    fun cancelPreparation() {
        val (trip, progress) = livePreparation.value ?: return
        if (!progress.isRunning || progress.status == TripPreparationStatus.Cancelling) return

        livePreparation.value = trip to progress.copy(status = TripPreparationStatus.Cancelling)
        preparationJob?.cancel()
    }

    private suspend fun downloadPlaces(trip: Trip, onDestinationResolved: (PlaceSearchResult) -> Unit): Boolean = try {
        placesPackRepository.refresh(trip, onDestinationResolved)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        false
    }

    private fun isDownloadRunning(): Boolean =
        livePreparation.value?.second?.isRunning == true

    private suspend fun downloadWeather(trip: Trip): TripWeatherStatus {
        mutableWeatherRefresh.value = trip to TripWeatherStatus.Refreshing
        val status = try {
            when (weatherRepository.refresh(trip)) {
                ForecastRefreshResult.Updated -> TripWeatherStatus.Idle
                ForecastRefreshResult.DestinationNotFound -> TripWeatherStatus.DestinationNotFound
                ForecastRefreshResult.OutsideForecastWindow -> TripWeatherStatus.OutsideForecastWindow
            }
        } catch (cancelled: CancellationException) {
            mutableWeatherRefresh.value = trip to TripWeatherStatus.Idle
            throw cancelled
        } catch (_: Exception) {
            TripWeatherStatus.Failed
        }
        mutableWeatherRefresh.value = trip to status
        return status
    }
}
