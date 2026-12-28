package com.shruti.wanderstow.journey

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.annotation.MainThread
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal enum class RecordingAction { Begin, Pause, Resume, Stop }

internal enum class GpsStatus { Waiting, Receiving, Disabled }

internal data class GpsFixStats(val accuracyMeters: Float?, val altitudeMeters: Double?)

internal data class ActiveJourney(
    val id: Long,
    val segment: Int,
    val elapsedBeforeSegment: Long,
    val segmentStart: Long?,
    val gps: GpsStatus = GpsStatus.Waiting,
    val fixStats: GpsFixStats? = null,
) {
    fun elapsed(now: Long = SystemClock.elapsedRealtime()): Long =
        elapsedBeforeSegment + (segmentStart?.let { (now - it).coerceAtLeast(0) } ?: 0)
}

internal data class RecordingRuntime(
    val active: ActiveJourney? = null,
    val busy: Boolean = false,
    val failed: Boolean = false,
)

@Singleton
internal class JourneyRecorder @Inject constructor(@param:ApplicationContext private val context: Context) {
    private val _runtime = MutableStateFlow(RecordingRuntime())
    val runtime = _runtime.asStateFlow()

    @MainThread
    fun request(action: RecordingAction, journeyId: Long?) {
        if (!beginAction()) return
        val intent = Intent(context, JourneyRecordingService::class.java)
            .setAction(action.name)
            .putExtra(EXTRA_JOURNEY_ID, journeyId ?: 0L)
        try {
            if (action == RecordingAction.Begin) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        } catch (_: IllegalStateException) {
            update(runtime.value.copy(busy = false, failed = true))
        } catch (_: SecurityException) {
            update(runtime.value.copy(busy = false, failed = true))
        }
    }

    @MainThread
    fun beginAction(): Boolean {
        if (runtime.value.busy) return false
        update(runtime.value.copy(busy = true, failed = false))
        return true
    }

    @MainThread
    fun update(runtime: RecordingRuntime) {
        _runtime.value = runtime
    }

    companion object {
        const val EXTRA_JOURNEY_ID = "journey_id"
        const val OPEN_FIELD_ACTION = "com.shruti.wanderstow.OPEN_FIELD"
    }
}

internal fun Context.hasPreciseLocation(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
