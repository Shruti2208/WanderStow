package com.shruti.wanderstow.journey

import android.Manifest
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.ServiceCompat
import com.shruti.wanderstow.journey.data.JourneyPointEntity
import com.shruti.wanderstow.journey.data.JourneyRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@AndroidEntryPoint
internal class JourneyRecordingService : Service() {
    @Inject lateinit var repository: JourneyRepository
    @Inject lateinit var recorder: JourneyRecorder

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val operations = Mutex()
    private val locations by lazy { getSystemService(LocationManager::class.java) }
    private val notification by lazy { JourneyNotification(this) }
    private var listener: LocationListener? = null
    private var ending = false
    private var failed = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = RecordingAction.entries.firstOrNull { it.name == intent?.action }
        if (action == null) {
            endService()
            return START_NOT_STICKY
        }

        if (action == RecordingAction.Begin) {
            try {
                val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                } else {
                    0
                }
                ServiceCompat.startForeground(
                    this,
                    JourneyNotification.ID,
                    notification.build(),
                    serviceType,
                )
            } catch (_: RuntimeException) {
                endService(error = true)
                return START_NOT_STICKY
            }
        }

        val expectedId = intent?.getLongExtra(JourneyRecorder.EXTRA_JOURNEY_ID, 0L)
            ?.takeIf { it != 0L }
        runOperation {
            val active = recorder.runtime.value.active
            if (action == RecordingAction.Begin && active == null) {
                begin(expectedId)
            } else if (active != null && expectedId == active.id) {
                when (action) {
                    RecordingAction.Begin -> Unit
                    RecordingAction.Pause -> pause(active)
                    RecordingAction.Resume -> if (active.segmentStart == null) begin(active.id)
                    RecordingAction.Stop -> stop(active)
                }
            } else if (active == null) {
                endService()
            }
            if (!ending) recorder.update(recorder.runtime.value.copy(busy = false))
        }
        return START_NOT_STICKY
    }

    private suspend fun begin(expectedId: Long?) {
        if (!hasPreciseLocation() || LocationManager.GPS_PROVIDER !in locations.allProviders) {
            endService(error = true)
            return
        }

        val journey = repository.startOrResume(expectedId)
        if (journey == null) {
            endService(error = true)
            return
        }
        val active = ActiveJourney(
            id = journey.id,
            segment = journey.segment,
            elapsedBeforeSegment = journey.elapsedMillis,
            segmentStart = SystemClock.elapsedRealtime(),
            gps = if (locations.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                GpsStatus.Waiting
            } else {
                GpsStatus.Disabled
            },
        )
        recorder.update(RecordingRuntime(active = active, busy = true))
        subscribe(active)
        if (!ending) notification.update(paused = false)
    }

    private suspend fun pause(active: ActiveJourney) {
        if (active.segmentStart == null) return
        val elapsed = active.elapsed()
        unsubscribe()
        repository.checkpoint(active.id, elapsed)
        recorder.update(RecordingRuntime(
            active = active.copy(segmentStart = null, elapsedBeforeSegment = elapsed),
            busy = true,
        ))
        notification.update(paused = true)
    }

    private suspend fun stop(active: ActiveJourney) {
        val elapsed = active.elapsed()
        unsubscribe()
        repository.stop(active.id, elapsed)
        endService()
    }

    private fun subscribe(active: ActiveJourney) {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            endService(error = true)
            return
        }
        val start = requireNotNull(active.segmentStart)
        val updates = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (location.elapsedRealtimeNanos / 1_000_000 < start) return
                runOperation {
                    if (listener !== this) return@runOperation
                    repository.savePoint(
                        JourneyPointEntity(
                            journeyId = active.id,
                            segment = active.segment,
                            recordedAtMillis = location.time,
                            latitude = location.latitude,
                            longitude = location.longitude,
                        ),
                        elapsed = active.elapsed(),
                    )
                    if (locations.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                        updateGps(
                            GpsStatus.Receiving,
                            GpsFixStats(
                                accuracyMeters = location.accuracy.takeIf { location.hasAccuracy() && it.isFinite() && it >= 0f },
                                altitudeMeters = location.altitude.takeIf { location.hasAltitude() && it.isFinite() },
                            ),
                        )
                    }
                }
            }

            override fun onProviderEnabled(provider: String) {
                if (listener === this) updateGps(GpsStatus.Waiting)
            }

            override fun onProviderDisabled(provider: String) {
                if (listener === this) updateGps(GpsStatus.Disabled)
            }
        }
        listener = updates
        locations.requestLocationUpdates(LocationManager.GPS_PROVIDER, 3_000L, 0f, updates, Looper.getMainLooper())
    }

    private fun updateGps(gps: GpsStatus, fixStats: GpsFixStats? = null) {
        val current = recorder.runtime.value
        recorder.update(current.copy(active = current.active?.copy(gps = gps, fixStats = fixStats)))
    }

    private fun unsubscribe() {
        val current = listener ?: return
        listener = null
        locations.removeUpdates(current)
    }

    private fun runOperation(block: suspend () -> Unit) {
        scope.launch {
            operations.withLock {
                if (ending) return@withLock
                try {
                    block()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: RuntimeException) {
                    endService(error = true)
                }
            }
        }
    }

    private fun endService(error: Boolean = false) {
        ending = true
        failed = error
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        unsubscribe()
        stopForeground(STOP_FOREGROUND_REMOVE)
        recorder.update(RecordingRuntime(failed = failed))
        super.onDestroy()
    }
}
