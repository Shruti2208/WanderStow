package com.shruti.wanderstow.trips.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.StringRes
import com.shruti.wanderstow.R
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.TripRepository
import com.shruti.wanderstow.ui.trips.tripOverviewIntent
import dagger.hilt.android.qualifiers.ApplicationContext
import com.shruti.wanderstow.trips.nextUpcomingTrip
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
internal class NextTripWidget @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val repository: TripRepository,
) {
    private val manager = AppWidgetManager.getInstance(context)
    private val provider = ComponentName(context, NextTripWidgetProvider::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val updateLock = Mutex()
    private var observation: Job? = null

    fun startObserving() {
        if (observation?.isActive == true || manager.getAppWidgetIds(provider).isEmpty()) return
        observation = scope.launch {
            repository.activeTrips
                .catch { refresh() }
                .collect { refresh() }
        }
    }

    fun stopObserving() {
        observation?.cancel()
        observation = null
    }

    suspend fun refresh() = updateLock.withLock {
        val widgetIds = manager.getAppWidgetIds(provider)
        if (widgetIds.isEmpty()) return@withLock

        // Read inside the lock so a periodic update and a trip edit cannot publish out of order.
        val views = try {
            val trip = nextUpcomingTrip(repository.activeTrips.first(), LocalDate.now())
            remoteViews(trip)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            remoteViews(null, R.string.next_trip_widget_unavailable)
        }
        manager.updateAppWidget(widgetIds, views)
    }

    private fun remoteViews(trip: Trip?, @StringRes emptyMessage: Int = R.string.next_trip_widget_empty) =
        RemoteViews(context.packageName, R.layout.next_trip_widget).apply {
            if (trip == null) {
                setTextViewText(R.id.next_trip_widget_name, context.getText(emptyMessage))
                setViewVisibility(R.id.next_trip_widget_details, View.GONE)
                setOnClickPendingIntent(android.R.id.background, null)
            } else {
                val locale = context.resources.configuration.locales[0]
                val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
                setTextViewText(R.id.next_trip_widget_name, trip.name)
                setTextViewText(
                    R.id.next_trip_widget_details,
                    context.getString(R.string.next_trip_widget_details, trip.startDate.format(date), trip.destination),
                )
                setViewVisibility(R.id.next_trip_widget_details, View.VISIBLE)
                setOnClickPendingIntent(
                    android.R.id.background,
                    PendingIntent.getActivity(context, 0, tripOverviewIntent(context, trip.id), PendingIntent.FLAG_IMMUTABLE),
                )
            }
        }

}
