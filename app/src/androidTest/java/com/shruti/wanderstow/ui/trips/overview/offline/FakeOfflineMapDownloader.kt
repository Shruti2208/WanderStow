package com.shruti.wanderstow.ui.trips.overview.offline

import com.shruti.wanderstow.maps.OfflineMapDownloader
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.maps.OfflineMapState
import com.shruti.wanderstow.maps.TripMapRegion
import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.trips.Trip
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeOfflineMapDownloader(initialStatus: OfflineMapStatus) : OfflineMapDownloader {
    val status = MutableStateFlow(initialStatus)
    var attempts = 0
        private set
    var lastDestination: PlaceSearchResult? = null
        private set
    var onDownload: suspend () -> OfflineMapStatus = { OfflineMapStatus.Ready }

    override fun observe(trip: Trip) = status.map { status ->
        val region = lastDestination?.let { TripMapRegion.around(it.latitude, it.longitude) }
            ?: TripMapRegion.legacyGrasmere
        OfflineMapState(status, region)
    }

    override suspend fun downloadForTrip(trip: Trip, destination: PlaceSearchResult?) {
        attempts++
        lastDestination = destination ?: lastDestination
        status.value = OfflineMapStatus.Downloading
        try {
            status.value = onDownload()
        } catch (cancelled: CancellationException) {
            status.value = OfflineMapStatus.Paused
            throw cancelled
        }
    }
}
