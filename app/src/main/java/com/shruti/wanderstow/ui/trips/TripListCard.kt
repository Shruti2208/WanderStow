package com.shruti.wanderstow.ui.trips

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.trips.Trip
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun ActiveTripCard(
    trip: Trip,
    onEdit: () -> Unit,
    onOverview: () -> Unit,
    onItinerary: () -> Unit,
    onPacking: () -> Unit,
    onPlaces: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val editLabel = stringResource(R.string.trips_edit_trip_for_trip, trip.name)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLowest,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column {
            Surface(color = colors.surfaceContainerLow) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer,
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_nav_trips),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            .clickable(onClickLabel = editLabel, onClick = onEdit)
                            .padding(vertical = 2.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(trip.name, style = MaterialTheme.typography.titleLarge)
                        Text(trip.destination, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    }
                    TripShortcut(R.string.trips_edit_trip, editLabel, onEdit)
                }
            }

            HorizontalDivider(color = colors.outlineVariant)
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TripDates(trip)
                Button(onClick = onOverview, modifier = Modifier.fillMaxWidth()) {
                    val actionLabel = stringResource(R.string.trips_open_overview_for_trip, trip.name)
                    Text(
                        text = stringResource(R.string.trip_overview_title),
                        modifier = Modifier.weight(1f).clearAndSetSemantics { contentDescription = actionLabel },
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_trip_back),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp).rotate(180f),
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TripShortcut(
                        R.string.trip_itinerary,
                        stringResource(R.string.trips_open_itinerary_for_trip, trip.name),
                        onItinerary,
                    )
                    TripShortcut(
                        R.string.packing_list_title,
                        stringResource(R.string.trips_open_packing_list_for_trip, trip.name),
                        onPacking,
                    )
                    TripShortcut(
                        R.string.saved_places_title,
                        stringResource(R.string.trips_open_saved_places_for_trip, trip.name),
                        onPlaces,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ArchivedTripCard(trip: Trip) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(trip.name, style = MaterialTheme.typography.titleMedium)
            Text(trip.destination, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            TripDates(trip)
        }
    }
}

@Composable
private fun TripDates(trip: Trip) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val start = formatter.format(trip.startDate)
    val dates = if (trip.startDate == trip.endDate) start else {
        stringResource(R.string.trip_overview_dates, start, formatter.format(trip.endDate))
    }
    Text(dates, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun TripShortcut(@StringRes label: Int, accessibilityLabel: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = stringResource(label),
            modifier = Modifier.clearAndSetSemantics { contentDescription = accessibilityLabel },
        )
    }
}
