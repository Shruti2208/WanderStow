package com.shruti.wanderstow.journey

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.shruti.wanderstow.MainActivity
import com.shruti.wanderstow.R

internal class JourneyNotification(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.field_title), NotificationManager.IMPORTANCE_LOW),
        )
    }

    fun build(paused: Boolean = false): Notification {
        val openField = Intent(context, MainActivity::class.java)
            .setAction(JourneyRecorder.OPEN_FIELD_ACTION)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val contentIntent = PendingIntent.getActivity(
            context, 0, openField, PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_journey_recording)
            .setContentTitle(context.getString(if (paused) R.string.field_paused else R.string.field_recording))
            .setContentText(context.getString(R.string.field_notification_open))
            .setContentIntent(contentIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    fun update(paused: Boolean) {
        manager.notify(ID, build(paused))
    }

    companion object {
        const val ID = 8
        private const val CHANNEL = "journey_recording"
    }
}
