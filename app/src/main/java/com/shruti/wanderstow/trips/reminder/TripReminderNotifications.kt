package com.shruti.wanderstow.trips.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.shruti.wanderstow.R
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.ui.trips.tripOverviewIntent
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID
import javax.inject.Inject

internal class TripReminderNotifications @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    fun canPost(): Boolean = manager.areNotificationsEnabled() &&
        manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE

    fun show(trip: Trip) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        if (!canPost()) return

        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.trip_reminders_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val locale = context.resources.configuration.locales[0]
        val date = trip.startDate.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
        val openTrip = PendingIntent.getActivity(context, 0, tripOverviewIntent(context, trip.id), PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_trip_calendar)
            .setContentTitle(trip.name)
            .setContentText(context.getString(R.string.trip_reminder_notification, trip.destination, date))
            .setContentIntent(openTrip)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .build()
        manager.notify(trip.id.toString(), NOTIFICATION_ID, notification)
    }

    fun dismiss(tripId: UUID) = manager.cancel(tripId.toString(), NOTIFICATION_ID)

    private companion object {
        const val CHANNEL = "trip_reminders"
        const val NOTIFICATION_ID = 1
    }
}
