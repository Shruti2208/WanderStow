package com.shruti.wanderstow.ui.trips

import android.content.res.Configuration
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.ui.theme.WanderStowTheme

private enum class Readiness {
    Ready,
    Stale,
    NotSaved,
}

private data class OfflineItem(val name: String, val detail: String, val readiness: Readiness)

private data class ItineraryDay(val date: String, val title: String, val detail: String)

@Composable
internal fun SampleTripSummary(packReady: Boolean = false) {
    val offlineItems = listOf(
        OfflineItem(
            stringResource(R.string.trip_maps),
            stringResource(R.string.trip_maps_detail),
            if (packReady) Readiness.Ready else Readiness.NotSaved,
        ),
        OfflineItem(
            stringResource(R.string.trip_places),
            stringResource(R.string.trip_places_detail),
            Readiness.Ready,
        ),
        OfflineItem(
            stringResource(R.string.trip_weather),
            stringResource(R.string.trip_weather_detail),
            if (packReady) Readiness.Ready else Readiness.Stale,
        ),
    )
    val itinerary = listOf(
        ItineraryDay(
            stringResource(R.string.trip_day_one_date),
            stringResource(R.string.trip_day_one_title),
            stringResource(R.string.trip_day_one_detail),
        ),
        ItineraryDay(
            stringResource(R.string.trip_day_two_date),
            stringResource(R.string.trip_day_two_title),
            stringResource(R.string.trip_day_two_detail),
        ),
        ItineraryDay(
            stringResource(R.string.trip_day_three_date),
            stringResource(R.string.trip_day_three_title),
            stringResource(R.string.trip_day_three_detail),
        ),
    )

    TripSummary(
        name = stringResource(R.string.trip_lake_district),
        dates = stringResource(R.string.trip_lake_district_dates),
        offlineItems = offlineItems,
        itinerary = itinerary,
    )
}

@Composable
private fun TripSummary(
    name: String,
    dates: String,
    offlineItems: List<OfflineItem>,
    itinerary: List<ItineraryDay>,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.trip_sample_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = name,
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.displaySmall,
            )
            Text(
                text = dates,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OfflineReadiness(offlineItems)
        ItineraryTimeline(itinerary)
    }
}

@Composable
private fun OfflineReadiness(items: List<OfflineItem>) {
    Column {
        Text(
            text = stringResource(R.string.trip_offline_readiness),
            modifier = Modifier
                .padding(bottom = 8.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        items.forEach { item ->
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = item.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ReadinessLabel(item.readiness, modifier = Modifier.weight(0.5f, fill = false))
            }
        }
        HorizontalDivider()
    }
}

@Composable
private fun ReadinessLabel(readiness: Readiness, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (label, background, foreground) = when (readiness) {
        Readiness.Ready -> Triple(R.string.trip_status_ready, colors.primaryContainer, colors.onPrimaryContainer)
        Readiness.Stale -> Triple(R.string.trip_status_stale, colors.tertiaryContainer, colors.onTertiaryContainer)
        Readiness.NotSaved -> Triple(R.string.trip_status_not_saved, colors.surfaceContainerHigh, colors.onSurface)
    }

    Text(
        text = stringResource(label),
        color = foreground,
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier
            .background(background, MaterialTheme.shapes.small)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun ItineraryTimeline(days: List<ItineraryDay>) {
    val markerColor = MaterialTheme.colorScheme.primary
    val lineColor = MaterialTheme.colorScheme.outline
    Column {
        Text(
            text = stringResource(R.string.trip_itinerary),
            modifier = Modifier
                .padding(bottom = 8.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        days.forEachIndexed { index, day ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Canvas(
                    modifier = Modifier
                        .width(12.dp)
                        .fillMaxHeight(),
                ) {
                    val markerY = 16.dp.toPx()
                    drawLine(
                        color = lineColor,
                        start = Offset(center.x, if (index == 0) markerY else 0f),
                        end = Offset(center.x, if (index == days.lastIndex) markerY else size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                    drawCircle(markerColor, radius = 4.dp.toPx(), center = Offset(center.x, markerY))
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 7.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = day.date,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(day.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = day.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(name = "All items ready", widthDp = 393, heightDp = 800)
@Composable
private fun ReadyTripPreview() {
    WanderStowTheme {
        Surface {
            SampleTripSummary(packReady = true)
        }
    }
}

@Preview(name = "Incomplete pack", widthDp = 393, heightDp = 800)
@Preview(
    name = "Incomplete pack · Dark · 150% text",
    widthDp = 360,
    heightDp = 800,
    fontScale = 1.5f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun IncompleteTripPreview() {
    WanderStowTheme {
        Surface {
            SampleTripSummary()
        }
    }
}
