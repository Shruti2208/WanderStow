package com.shruti.wanderstow.trips.reminder

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class TripReminderScheduler @Inject constructor(
    @ApplicationContext context: Context,
    private val notifications: TripReminderNotifications,
) {
    private val workManager = WorkManager.getInstance(context)

    fun observe(tripId: UUID) = workManager.getWorkInfosForUniqueWorkFlow(workName(tripId))
        .map { work ->
            work.firstOrNull { !it.state.isFinished }?.tags
                ?.firstOrNull { it.startsWith(TIME_TAG) }
                ?.removePrefix(TIME_TAG)
                ?.toLongOrNull()
                ?.let(Instant::ofEpochMilli)
        }
        .distinctUntilChanged()

    suspend fun schedule(tripId: UUID, at: Instant) {
        val delay = Duration.between(Instant.now(), at)
        require(!delay.isNegative && !delay.isZero)
        val work = OneTimeWorkRequestBuilder<TripReminderWorker>()
            .setInputData(workDataOf(TRIP_ID to tripId.toString()))
            .addTag("$TIME_TAG${at.toEpochMilli()}")
            .setInitialDelay(delay)
            .build()
        notifications.dismiss(tripId)
        workManager.enqueueUniqueWork(workName(tripId), ExistingWorkPolicy.REPLACE, work).await()
    }

    suspend fun cancel(tripId: UUID) {
        workManager.cancelUniqueWork(workName(tripId)).await()
        notifications.dismiss(tripId)
    }

    private fun workName(tripId: UUID) = "trip-reminder-$tripId"

    companion object {
        const val TRIP_ID = "trip_id"
        private const val TIME_TAG = "trip-reminder-time:"
    }
}
