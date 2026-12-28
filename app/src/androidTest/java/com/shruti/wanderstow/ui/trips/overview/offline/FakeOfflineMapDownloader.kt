package com.shruti.wanderstow.ui.trips.overview.offline

import com.shruti.wanderstow.maps.OfflineMapDownloader
import com.shruti.wanderstow.maps.OfflineMapStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeOfflineMapDownloader(initialStatus: OfflineMapStatus) : OfflineMapDownloader {
    override val status = MutableStateFlow(initialStatus)
    var attempts = 0
        private set
    var onDownload: suspend () -> OfflineMapStatus = { OfflineMapStatus.Ready }

    override suspend fun downloadForTrip() {
        attempts++
        status.value = OfflineMapStatus.Downloading
        try {
            status.value = onDownload()
        } catch (cancelled: CancellationException) {
            status.value = OfflineMapStatus.Paused
            throw cancelled
        }
    }
}
