package com.shruti.wanderstow.ui.trips

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.trips.Trip
import java.util.UUID

@Composable
internal fun TripsRoute(
    onCreateTrip: () -> Unit,
    onEditTrip: (UUID) -> Unit,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.nav_trips),
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Button(onClick = onCreateTrip) {
                Text(stringResource(R.string.trips_new_trip))
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            when (val current = state) {
                TripsUiState.Loading -> TripStatus(R.string.trips_loading)
                TripsUiState.Unavailable -> TripStatus(R.string.trips_unavailable)
                is TripsUiState.Content -> {
                    if (current.activeTrips.isEmpty() && current.archivedTrips.isEmpty()) {
                        SampleTripSummary()
                    } else {
                        TripLists(current, onEditTrip)
                    }
                }
            }
        }
    }
}

@Composable
private fun TripStatus(@StringRes message: Int) {
    Text(
        text = stringResource(message),
        modifier = Modifier.padding(24.dp),
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun TripLists(state: TripsUiState.Content, onEditTrip: (UUID) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        tripSection(R.string.trips_active, state.activeTrips, onEditTrip)
        tripSection(R.string.trips_archived, state.archivedTrips)
    }
}

private fun LazyListScope.tripSection(
    @StringRes title: Int,
    trips: List<Trip>,
    onEditTrip: ((UUID) -> Unit)? = null,
) {
    if (trips.isEmpty()) return

    item {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
    }
    items(trips, key = { "$title:${it.id}" }) { trip ->
        ListItem(
            supportingContent = { Text(trip.destination) },
            trailingContent = if (onEditTrip != null) {
                { Text(stringResource(R.string.trips_edit_trip)) }
            } else null,
            modifier = if (onEditTrip != null) {
                Modifier.clickable(onClick = { onEditTrip(trip.id) })
            } else {
                Modifier.semantics(mergeDescendants = true) {}
            },
        ) { Text(trip.name) }
    }
}
