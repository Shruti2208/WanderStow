package com.shruti.wanderstow.maps

import android.content.Context
import androidx.annotation.MainThread
import com.shruti.wanderstow.places.search.PlaceSearch
import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.trips.Trip
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineRegionError
import org.maplibre.android.offline.OfflineRegionStatus

@Singleton
@MainThread
internal class OfflineMapRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val placeSearch: PlaceSearch,
) : OfflineMapDownloader {
    private data class Entry(val native: OfflineRegion, val region: TripMapRegion)

    private val manager by lazy {
        MapNetwork.initialize(context)
        OfflineManager.getInstance(context)
    }
    private val indexStatus = MutableStateFlow(OfflineMapStatus.Checking)
    private val states = MutableStateFlow<Map<TripMapKey, OfflineMapState>>(emptyMap())
    private val legacyState = MutableStateFlow<OfflineMapState?>(null)
    private val entries = mutableMapOf<TripMapKey, Entry>()
    private val downloadLock = Mutex()
    private var loadingIndex = false
    private var activeKey: TripMapKey? = null
    private var activeObserver: OfflineRegion.OfflineRegionObserver? = null

    override fun observe(trip: Trip) = combine(indexStatus, states, legacyState) { status, maps, legacy ->
        val key = TripMapKey(trip)
        (maps[key] ?: legacy?.takeIf { key.destination == "grasmere" } ?: OfflineMapState(status)).copy(key = key)
    }.distinctUntilChanged().onStart { load() }

    override suspend fun downloadForTrip(trip: Trip, destination: PlaceSearchResult?) {
        val key = TripMapKey(trip)
        if (indexStatus.value == OfflineMapStatus.Failed) load()
        observe(trip).first { it.status != OfflineMapStatus.Checking }
        downloadLock.withLock {
            val current = observe(trip).first()
            if (!current.status.canDownload) return@withLock
            setState(key, OfflineMapStatus.Starting, entries[key]?.region)
            try {
                if (indexStatus.value == OfflineMapStatus.Failed || MapLibre.isConnected() != true) {
                    throw IOException("Offline map download unavailable")
                }
                val entry = entries[key] ?: createEntry(trip, key, destination)
                val status = readStatus(entry.native)
                when (status.toMapStatus()) {
                    OfflineMapStatus.Ready -> setState(key, OfflineMapStatus.Ready, entry.region)
                    OfflineMapStatus.LimitReached -> setState(key, OfflineMapStatus.LimitReached, entry.region)
                    else -> {
                        startDownload(key, entry, status.completedResourceSize)
                        observe(trip).first { it.status != OfflineMapStatus.Downloading }
                    }
                }
            } catch (cancelled: CancellationException) {
                pause(trip)
                if (states.value[key]?.status == OfflineMapStatus.Starting) {
                    setState(key, if (key in entries) OfflineMapStatus.Paused else OfflineMapStatus.NotSaved, entries[key]?.region)
                }
                throw cancelled
            } catch (_: Exception) {
                if (activeKey == key) stopDownload(key, OfflineMapStatus.Failed)
                else setState(key, OfflineMapStatus.Failed, entries[key]?.region)
            }
        }
    }

    fun pause(trip: Trip) {
        val key = TripMapKey(trip)
        if (activeKey == key) stopDownload(key, OfflineMapStatus.Paused)
    }

    private fun load() {
        if (loadingIndex || indexStatus.value == OfflineMapStatus.NotSaved) return
        loadingIndex = true
        indexStatus.value = OfflineMapStatus.Checking
        manager.listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
            override fun onList(offlineRegions: Array<OfflineRegion>?) {
                offlineRegions.orEmpty().forEach { native ->
                    if (native.metadata.decodeToString() == LEGACY_KEY) {
                        legacyState.value = OfflineMapState(region = TripMapRegion.legacyGrasmere)
                        readIndexedStatus(native) { status ->
                            legacyState.value = when (status) {
                                OfflineMapStatus.Ready -> OfflineMapState(status, TripMapRegion.legacyGrasmere)
                                else -> null
                            }
                        }
                    } else {
                        decodeMetadata(native.metadata)?.let { (key, region) ->
                            entries[key] = Entry(native, region)
                            setState(key, OfflineMapStatus.Checking, region)
                            readIndexedStatus(native) { setState(key, it, region) }
                        }
                    }
                }
                loadingIndex = false
                indexStatus.value = OfflineMapStatus.NotSaved
            }

            override fun onError(error: String) {
                loadingIndex = false
                indexStatus.value = OfflineMapStatus.Failed
            }
        })
    }

    private fun readIndexedStatus(region: OfflineRegion, onStatus: (OfflineMapStatus) -> Unit) {
        region.getStatus(object : OfflineRegion.OfflineRegionStatusCallback {
            override fun onStatus(status: OfflineRegionStatus?) {
                onStatus(status?.toMapStatus() ?: OfflineMapStatus.Failed)
            }
            override fun onError(error: String?) { onStatus(OfflineMapStatus.Failed) }
        })
    }

    private suspend fun createEntry(trip: Trip, key: TripMapKey, destination: PlaceSearchResult?): Entry {
        val location = destination ?: placeSearch.search(trip.destination).firstOrNull()
        val region = location?.let { TripMapRegion.around(it.latitude, it.longitude) }
            ?: throw IOException("Map destination could not be found")
        // Native creation can finish after cancellation. Register the resulting region so it can be resumed.
        return withContext(NonCancellable) {
            val native = suspendCancellableCoroutine<OfflineRegion> { continuation ->
                manager.createOfflineRegion(
                    region.definition(context.resources.displayMetrics.density),
                    encodeMetadata(key, region),
                    object : OfflineManager.CreateOfflineRegionCallback {
                        override fun onCreate(offlineRegion: OfflineRegion) { continuation.resume(offlineRegion) }
                        override fun onError(error: String) { continuation.resumeWithException(IOException(error)) }
                    },
                )
            }
            Entry(native, region).also { entries[key] = it }
        }
    }

    private suspend fun readStatus(region: OfflineRegion): OfflineRegionStatus =
        suspendCancellableCoroutine { continuation ->
            region.getStatus(object : OfflineRegion.OfflineRegionStatusCallback {
                override fun onStatus(status: OfflineRegionStatus?) {
                    if (status != null) continuation.resume(status)
                    else continuation.resumeWithException(IOException("Offline region status unavailable"))
                }
                override fun onError(error: String?) { continuation.resumeWithException(IOException(error)) }
            })
        }

    private fun startDownload(key: TripMapKey, entry: Entry, savedBytes: Long) {
        activeKey = key
        val observer = object : OfflineRegion.OfflineRegionObserver {
            override fun onStatusChanged(status: OfflineRegionStatus) {
                if (activeObserver !== this) return
                val result = status.toMapStatus()
                if (result != OfflineMapStatus.Paused) stopDownload(key, result)
            }
            override fun onError(error: OfflineRegionError) {
                if (activeObserver === this) stopDownload(key, OfflineMapStatus.Failed)
            }
            override fun mapboxTileCountLimitExceeded(limit: Long) {
                if (activeObserver === this) stopDownload(key, OfflineMapStatus.LimitReached)
            }
        }
        activeObserver = observer
        entry.native.setObserver(observer)
        MapNetwork.startDownload(TripMapRegion.MAX_BYTES - savedBytes)
        setState(key, OfflineMapStatus.Downloading, entry.region)
        entry.native.setDownloadState(OfflineRegion.STATE_ACTIVE)
    }

    private fun stopDownload(key: TripMapKey, status: OfflineMapStatus) {
        activeKey = null
        activeObserver = null
        val entry = entries.getValue(key)
        entry.native.setDownloadState(OfflineRegion.STATE_INACTIVE)
        entry.native.setObserver(null)
        MapNetwork.endDownload()
        setState(key, status, entry.region)
    }

    private fun setState(key: TripMapKey, status: OfflineMapStatus, region: TripMapRegion?) {
        states.update { it + (key to OfflineMapState(status, region)) }
    }

    private fun OfflineRegionStatus.toMapStatus(): OfflineMapStatus = when {
        completedTileCount > TripMapRegion.MAX_TILES || completedResourceSize >= TripMapRegion.MAX_BYTES ->
            OfflineMapStatus.LimitReached
        isComplete && isRequiredResourceCountPrecise && completedTileCount > 0 -> OfflineMapStatus.Ready
        else -> OfflineMapStatus.Paused
    }

    private companion object {
        const val LEGACY_KEY = "wanderstow-grasmere-liberty-v1"

        fun encodeMetadata(key: TripMapKey, region: TripMapRegion) = JSONObject()
            .put("version", 1)
            .put("trip", key.tripId.toString())
            .put("destination", key.destination)
            .put("latitude", region.latitude)
            .put("longitude", region.longitude)
            .toString().encodeToByteArray()

        fun decodeMetadata(bytes: ByteArray): Pair<TripMapKey, TripMapRegion>? = runCatching {
            val metadata = JSONObject(bytes.decodeToString())
            if (metadata.getInt("version") != 1) return null
            val key = TripMapKey(UUID.fromString(metadata.getString("trip")), metadata.getString("destination"))
            val region = TripMapRegion.around(metadata.getDouble("latitude"), metadata.getDouble("longitude"))
                ?: return null
            key to region
        }.getOrNull()
    }
}
