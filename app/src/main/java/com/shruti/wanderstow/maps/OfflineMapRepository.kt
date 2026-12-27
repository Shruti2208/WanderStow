package com.shruti.wanderstow.maps

import android.content.Context
import androidx.annotation.MainThread
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import org.maplibre.android.MapLibre
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineRegionError
import org.maplibre.android.offline.OfflineRegionStatus

@Singleton
@MainThread
internal class OfflineMapRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : OfflineMapDownloader {
    private val manager by lazy {
        MapNetwork.initialize(context)
        OfflineManager.getInstance(context)
    }
    private val mutableStatus = MutableStateFlow(OfflineMapStatus.Checking)
    override val status = mutableStatus.asStateFlow()
    private var hasLoaded = false
    private var region: OfflineRegion? = null
    private var downloadObserver: OfflineRegion.OfflineRegionObserver? = null
    private var pauseWhenLocated = false

    fun load() {
        if (hasLoaded) return
        hasLoaded = true
        findRegion(startDownload = false)
    }

    fun download() {
        if (!status.value.canDownload) return
        pauseWhenLocated = false
        mutableStatus.value = OfflineMapStatus.Starting
        findRegion(startDownload = true)
    }

    override suspend fun downloadForTrip() {
        load()
        status.first { it != OfflineMapStatus.Checking }
        val ownsDownload = status.value.canDownload
        if (ownsDownload) download()
        try {
            status.first { it != OfflineMapStatus.Starting && it != OfflineMapStatus.Downloading }
        } catch (cancelled: CancellationException) {
            if (ownsDownload) pause()
            throw cancelled
        }
    }

    fun pause() {
        if (status.value == OfflineMapStatus.Starting) pauseWhenLocated = true
        if (status.value == OfflineMapStatus.Downloading) stopDownload(OfflineMapStatus.Paused)
    }

    private fun findRegion(startDownload: Boolean) {
        manager.listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
            override fun onList(offlineRegions: Array<OfflineRegion>?) {
                val existing = offlineRegions?.firstOrNull { it.metadata.contentEquals(regionKey) }
                region = existing
                when {
                    existing != null -> readStatus(existing, startDownload)
                    !startDownload || pauseWhenLocated -> mutableStatus.value = OfflineMapStatus.NotSaved
                    MapLibre.isConnected() != true -> mutableStatus.value = OfflineMapStatus.Failed
                    else -> createRegion()
                }
            }

            override fun onError(error: String) {
                mutableStatus.value = OfflineMapStatus.Failed
            }
        })
    }

    private fun createRegion() {
        manager.createOfflineRegion(
            GrasmereRegion.definition(context.resources.displayMetrics.density),
            regionKey,
            object : OfflineManager.CreateOfflineRegionCallback {
                override fun onCreate(offlineRegion: OfflineRegion) {
                    region = offlineRegion
                    readStatus(offlineRegion, startDownload = true)
                }

                override fun onError(error: String) {
                    mutableStatus.value = OfflineMapStatus.Failed
                }
            },
        )
    }

    private fun readStatus(offlineRegion: OfflineRegion, startDownload: Boolean) {
        offlineRegion.getStatus(object : OfflineRegion.OfflineRegionStatusCallback {
            override fun onStatus(status: OfflineRegionStatus?) {
                mutableStatus.value = when {
                    status == null -> OfflineMapStatus.Failed
                    status.exceedsLimits -> OfflineMapStatus.LimitReached
                    status.isCompleteRegion -> OfflineMapStatus.Ready
                    !startDownload || pauseWhenLocated -> OfflineMapStatus.Paused
                    MapLibre.isConnected() != true -> OfflineMapStatus.Failed
                    else -> {
                        beginDownload(offlineRegion, status.completedResourceSize)
                        return
                    }
                }
            }

            override fun onError(error: String?) {
                mutableStatus.value = OfflineMapStatus.Failed
            }
        })
    }

    private fun beginDownload(offlineRegion: OfflineRegion, savedBytes: Long) {
        val observer = object : OfflineRegion.OfflineRegionObserver {
            override fun onStatusChanged(status: OfflineRegionStatus) {
                if (downloadObserver !== this) return
                when {
                    status.exceedsLimits -> stopDownload(OfflineMapStatus.LimitReached)
                    status.isCompleteRegion -> stopDownload(OfflineMapStatus.Ready)
                }
            }

            override fun onError(error: OfflineRegionError) {
                if (downloadObserver === this) stopDownload(OfflineMapStatus.Failed)
            }

            override fun mapboxTileCountLimitExceeded(limit: Long) {
                if (downloadObserver === this) stopDownload(OfflineMapStatus.LimitReached)
            }
        }
        downloadObserver = observer
        offlineRegion.setObserver(observer)
        MapNetwork.startDownload(GrasmereRegion.MAX_BYTES - savedBytes)
        mutableStatus.value = OfflineMapStatus.Downloading
        offlineRegion.setDownloadState(OfflineRegion.STATE_ACTIVE)
    }

    private fun stopDownload(nextStatus: OfflineMapStatus) {
        downloadObserver = null
        region?.setDownloadState(OfflineRegion.STATE_INACTIVE)
        region?.setObserver(null)
        MapNetwork.endDownload()
        mutableStatus.value = nextStatus
    }

    private val OfflineRegionStatus.exceedsLimits: Boolean
        get() = completedTileCount > GrasmereRegion.MAX_TILES ||
            completedResourceSize >= GrasmereRegion.MAX_BYTES

    private val OfflineRegionStatus.isCompleteRegion: Boolean
        get() = isComplete && isRequiredResourceCountPrecise && completedTileCount > 0

    private companion object {
        val regionKey = "wanderstow-grasmere-liberty-v1".encodeToByteArray()
    }
}
