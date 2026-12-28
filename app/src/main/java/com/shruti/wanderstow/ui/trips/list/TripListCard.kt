package com.shruti.wanderstow.ui.trips.list

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.cover.TripCover
import com.shruti.wanderstow.ui.components.TripActionsMenu
import com.shruti.wanderstow.ui.trips.TripCoverCreditDialog
import com.shruti.wanderstow.ui.trips.TripCoverPhoto
import com.shruti.wanderstow.ui.trips.readiness.TripOfflineReadinessSummary
import com.shruti.wanderstow.ui.trips.readiness.TripOfflineReadinessUiState
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

@Composable
internal fun ActiveTripCard(
    trip: Trip,
    cover: TripCover?,
    readiness: TripOfflineReadinessUiState?,
    mapStatus: OfflineMapStatus,
    onEdit: () -> Unit,
    onOverview: () -> Unit,
    timeline: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    var showCredit by rememberSaveable(cover?.credit?.sourceUrl) { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val openLabel = stringResource(R.string.trips_open_details)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLowest,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(modifier = Modifier.clickable(onClickLabel = openLabel, onClick = onOverview)) {
            if (timeline != null) NextTripHeadline()
            if (cover != null) TripCoverPhoto(cover, trip.destination)
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                if (timeline != null) {
                    TripOfflineReadinessSummary(
                        readiness, mapStatus, modifier = Modifier.padding(top = 12.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = trip.destination.uppercase(locale),
                        modifier = Modifier.weight(1f),
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TripActionsMenu(
                        trip.name,
                        onEdit,
                        onPhotoCredit = cover?.let { { showCredit = true } },
                    )
                }
                Text(
                    text = trip.name,
                    color = colors.primary,
                    style = if (timeline != null) MaterialTheme.typography.titleLarge
                    else MaterialTheme.typography.titleMedium.copy(
                        fontSize = 22.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                TripDates(trip, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
                if (timeline == null) {
                    TripOfflineReadinessSummary(readiness, mapStatus, modifier = Modifier.padding(top = 12.dp))
                } else {
                    timeline()
                }
                HorizontalDivider(
                    modifier = Modifier.padding(top = 14.dp, bottom = 12.dp),
                    color = colors.outlineVariant,
                )
                TripCardFooter(trip)
            }
        }
    }
    if (showCredit && cover != null) {
        TripCoverCreditDialog(cover.credit, onDismiss = { showCredit = false })
    }
}

@Composable
private fun TripCardFooter(trip: Trip) {
    val colors = MaterialTheme.colorScheme
    val days = ChronoUnit.DAYS.between(trip.startDate, trip.endDate) + 1
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_trip_calendar),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = colors.onSurfaceVariant,
            )
            Text(
                text = pluralStringResource(R.plurals.trips_duration_days, days.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), days),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.trips_view_trip),
                color = colors.primary,
                style = MaterialTheme.typography.labelLarge,
            )
            Icon(
                painter = painterResource(R.drawable.ic_trip_open),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = colors.primary,
            )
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
internal fun TripDates(
    trip: Trip,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodySmall,
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val start = formatter.format(trip.startDate)
    val dates = if (trip.startDate == trip.endDate) start else {
        stringResource(R.string.trip_overview_dates, start, formatter.format(trip.endDate))
    }
    Text(dates, modifier = modifier, color = MaterialTheme.colorScheme.onSurfaceVariant, style = style)
}
