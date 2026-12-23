package com.shruti.wanderstow.ui.trips

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.shruti.wanderstow.MainActivity
import java.util.UUID

internal const val TRIP_ID_ARGUMENT = "tripId"

private const val OPEN_TRIP_OVERVIEW = "com.shruti.wanderstow.OPEN_TRIP_OVERVIEW"

internal fun tripOverviewIntent(context: Context, tripId: UUID): Intent =
    Intent(context, MainActivity::class.java)
        .setAction(OPEN_TRIP_OVERVIEW)
        // PendingIntent identity includes the URI, so an older card still opens its own trip.
        .setData(Uri.parse("wanderstow://trip-overview/$tripId"))
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

internal fun Intent.tripOverviewId(): String? {
    if (action != OPEN_TRIP_OVERVIEW) return null
    val id = data?.lastPathSegment ?: return null
    return runCatching { UUID.fromString(id).toString() }.getOrNull()
}
