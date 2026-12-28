package com.shruti.wanderstow.ui.trips.overview

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.trips.Trip
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
internal fun TripOverviewItinerary(trip: Trip, items: List<ItineraryItem>, onOpen: (LocalDate?) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEMMMd"), locale)
    }
    val days = remember(items) { items.groupBy(ItineraryItem::date).entries.take(3) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = { onOpen(null) }),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.trip_itinerary),
                modifier = Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            ItineraryChevron()
        }
        if (days.isEmpty()) {
            HorizontalDivider()
            Text(
                stringResource(R.string.itinerary_empty),
                modifier = Modifier.padding(vertical = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
        days.forEachIndexed { index, (date, plans) ->
            val dateLabel = formatter.format(date)
            val dayLabel = if (date in trip.startDate..trip.endDate) {
                stringResource(R.string.trip_itinerary_day, ChronoUnit.DAYS.between(trip.startDate, date) + 1, dateLabel)
            } else dateLabel
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .heightIn(min = 48.dp)
                    .clickable(onClickLabel = stringResource(R.string.trip_itinerary_open_day, dateLabel)) { onOpen(date) },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.width(12.dp).fillMaxHeight()) {
                    val markerY = 19.dp.toPx()
                    val radius = 4.dp.toPx()
                    val stroke = 1.5.dp.toPx()
                    if (index > 0) {
                        drawLine(colors.tertiary, Offset(center.x, 0f), Offset(center.x, markerY - radius), stroke)
                    }
                    if (index < days.lastIndex) {
                        drawLine(colors.tertiary, Offset(center.x, markerY + radius), Offset(center.x, size.height), stroke)
                    }
                    drawCircle(colors.tertiary, radius, Offset(center.x, markerY), style = Stroke(stroke))
                }
                Column(
                    modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(dayLabel, style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = plans.joinToString(" · ", limit = 3) { it.title },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ItineraryChevron()
            }
        }
        if (days.isNotEmpty()) HorizontalDivider()
    }
}

@Composable
private fun ItineraryChevron() {
    Icon(
        painterResource(R.drawable.ic_trip_back), contentDescription = null,
        modifier = Modifier.padding(end = 4.dp).size(18.dp).rotate(180f),
        tint = MaterialTheme.colorScheme.tertiary,
    )
}
