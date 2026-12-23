package com.shruti.wanderstow.trips.reminder

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.shruti.wanderstow.trips.data.TripRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal class TripReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString(TripReminderScheduler.TRIP_ID)
            ?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            ?: return Result.failure()
        val dependencies = EntryPointAccessors.fromApplication(
            applicationContext, TripReminderDependencies::class.java,
        )
        val trip = try {
            dependencies.trips().getActiveTrip(id)
        } catch (_: SQLiteException) {
            return Result.retry()
        } ?: return Result.success()

        currentCoroutineContext().ensureActive()
        if (!LocalDate.now().isAfter(trip.startDate)) dependencies.notifications().show(trip)
        return Result.success()
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface TripReminderDependencies {
    fun trips(): TripRepository
    fun notifications(): TripReminderNotifications
}
