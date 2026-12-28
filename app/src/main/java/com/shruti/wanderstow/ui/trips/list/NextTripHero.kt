package com.shruti.wanderstow.ui.trips.list

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.itinerary.ItineraryItem
import java.time.format.DateTimeFormatter

@Composable
internal fun NextTripHeadline() {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.trips_next_escape),
            modifier = Modifier.semantics { heading() },
            color = colors.primary,
            style = MaterialTheme.typography.displaySmall,
        )
        Canvas(Modifier.width(76.dp).height(4.dp)) {
            drawLine(
                colors.tertiary,
                start = Offset(2.dp.toPx(), center.y),
                end = Offset(size.width - 2.dp.toPx(), center.y),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
internal fun NextTripTimeline(itinerary: Result<List<ItineraryItem>>?) {
    val items = itinerary?.getOrNull()
    val message = when {
        itinerary == null -> R.string.itinerary_loading
        items == null -> R.string.itinerary_unavailable
        items.isEmpty() -> R.string.itinerary_empty
        else -> null
    }
    Column(modifier = Modifier.padding(top = 12.dp)) {
        if (message != null) {
            Text(
                stringResource(message),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else if (items != null) {
            ScheduledDays(items)
        }
    }
}

@Composable
private fun ScheduledDays(items: List<ItineraryItem>) {
    val colors = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEMMMd"), locale)
    }
    // The card previews three planned dates. The trip overview leads to the full itinerary.
    val dateStyle = MaterialTheme.typography.labelLarge
    val stackDate = LocalDensity.current.fontScale >= 1.3f
    val days = remember(items) { items.groupBy { it.date }.entries.take(3) }
    days.forEachIndexed { index, (date, plans) ->
        HorizontalDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Canvas(Modifier.width(12.dp).fillMaxHeight()) {
                val markerY = 9.dp.toPx() + dateStyle.lineHeight.toPx() / 2
                val radius = 4.dp.toPx()
                if (index > 0) {
                    drawLine(colors.tertiary, Offset(center.x, 0f), Offset(center.x, markerY - radius))
                }
                if (index < days.lastIndex) {
                    drawLine(colors.tertiary, Offset(center.x, markerY + radius), Offset(center.x, size.height))
                }
                drawCircle(
                    color = colors.tertiary,
                    radius = radius,
                    center = Offset(center.x, markerY),
                    style = Stroke(1.5.dp.toPx()),
                )
            }
            val dateLabel: @Composable (Modifier) -> Unit = { modifier ->
                Text(formatter.format(date), modifier = modifier, style = dateStyle)
            }
            val summary: @Composable (Modifier) -> Unit = { modifier ->
                Text(
                    text = plans.joinToString(" · ") { it.title },
                    modifier = modifier,
                    color = colors.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            val textModifier = Modifier.weight(1f).padding(vertical = 9.dp)
            if (stackDate) {
                Column(textModifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    dateLabel(Modifier)
                    summary(Modifier)
                }
            } else {
                Row(textModifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    dateLabel(Modifier.weight(1f))
                    summary(Modifier.weight(2f))
                }
            }
        }
    }
}
