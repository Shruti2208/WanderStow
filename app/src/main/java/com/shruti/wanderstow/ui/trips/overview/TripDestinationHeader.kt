package com.shruti.wanderstow.ui.trips.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.cover.TripCover
import com.shruti.wanderstow.ui.components.PageHeaderBackground
import com.shruti.wanderstow.ui.components.TripActionsMenu
import com.shruti.wanderstow.ui.theme.Parchment
import com.shruti.wanderstow.ui.trips.TripCoverCreditDialog
import com.shruti.wanderstow.ui.trips.TripCoverPhoto
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun TripDestinationHeader(
    trip: Trip,
    cover: TripCover?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    isDetailPane: Boolean = false,
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val start = formatter.format(trip.startDate)
    val dates = if (trip.startDate == trip.endDate) start else {
        stringResource(R.string.trip_overview_dates, start, formatter.format(trip.endDate))
    }
    var showCredit by rememberSaveable(trip.destination) { mutableStateOf(false) }
    val tripIdentityOrder = if (isDetailPane) {
        // Identify the selected trip as soon as focus crosses from the list.
        Modifier.semantics {
            isTraversalGroup = true
            traversalIndex = -1f
        }
    } else {
        Modifier
    }
    Box(Modifier.fillMaxWidth().background(PageHeaderBackground)) {
        if (cover != null) {
            TripCoverPhoto(cover, trip.destination, Modifier.matchParentSize())
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.65f),
                        0.38f to Color.Black.copy(alpha = 0.12f),
                        0.68f to Color.Black.copy(alpha = 0.76f),
                        1f to Color.Black.copy(alpha = 0.92f),
                    ),
                ),
            )
        }
        Column(
            Modifier.fillMaxWidth().heightIn(min = 216.dp).padding(bottom = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        painterResource(R.drawable.ic_trip_back),
                        contentDescription = stringResource(R.string.trip_back_to_trips),
                        tint = Parchment,
                    )
                }
                TripActionsMenu(
                    trip.name, onEdit, tint = Parchment,
                    onPhotoCredit = cover?.let { { showCredit = true } },
                )
            }
            Column(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp).then(tripIdentityOrder),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    trip.name,
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineLarge,
                    color = Parchment,
                )
                if (!trip.destination.equals(trip.name, ignoreCase = true)) {
                    Text(trip.destination, style = MaterialTheme.typography.bodyMedium, color = Parchment)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_trip_calendar), contentDescription = null,
                        modifier = Modifier.size(18.dp), tint = Parchment,
                    )
                    Text(dates, style = MaterialTheme.typography.bodyMedium, color = Parchment)
                }
            }
        }
    }
    if (showCredit && cover != null) TripCoverCreditDialog(cover.credit, onDismiss = { showCredit = false })
}
