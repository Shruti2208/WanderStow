package com.shruti.wanderstow.ui.trips

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.trips.cover.TripCover
import java.util.UUID

@Composable
internal fun TripsRoute(
    onCreateTrip: () -> Unit,
    onEditTrip: (UUID) -> Unit,
    onOpenOverview: (UUID) -> Unit,
    viewModel: TripsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TripsScreen(
        state, onCreateTrip, onEditTrip, onOpenOverview,
        loadCover = viewModel::loadCover,
    )
}

@Composable
internal fun TripsScreen(
    state: TripsUiState,
    onCreateTrip: () -> Unit,
    onEditTrip: (UUID) -> Unit,
    onOpenOverview: (UUID) -> Unit,
    loadCover: suspend (String) -> TripCover?,
) {
    var showArchived by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.nav_trips),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            Button(
                onClick = {
                    showArchived = false
                    onCreateTrip()
                },
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                ),
            ) {
                Text(stringResource(R.string.trips_new_trip))
            }
        }
        if (state is TripsUiState.Content) {
            TripListSelector(showArchived, onSelectArchive = { showArchived = it })
        }
        Box(modifier = Modifier.weight(1f)) {
            when (val current = state) {
                TripsUiState.Loading -> TripStatus(R.string.trips_loading)
                TripsUiState.Unavailable -> TripStatus(R.string.trips_unavailable)
                is TripsUiState.Content -> {
                    TripLists(
                        current, showArchived, onEditTrip, onOpenOverview, loadCover,
                    )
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
private fun TripListSelector(showArchived: Boolean, onSelectArchive: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    SecondaryTabRow(
        selectedTabIndex = if (showArchived) 1 else 0,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        containerColor = colors.background,
        contentColor = colors.primary,
    ) {
        Tab(
            selected = !showArchived,
            onClick = { onSelectArchive(false) },
            text = { Text(stringResource(R.string.trips_active), textAlign = TextAlign.Center) },
        )
        Tab(
            selected = showArchived,
            onClick = { onSelectArchive(true) },
            text = { Text(stringResource(R.string.trips_archived), textAlign = TextAlign.Center) },
        )
    }
}

@Composable
private fun TripLists(
    state: TripsUiState.Content,
    showArchived: Boolean,
    onEditTrip: (UUID) -> Unit,
    onOpenOverview: (UUID) -> Unit,
    loadCover: suspend (String) -> TripCover?,
) {
    val activeScroll = rememberLazyListState()
    val archivedScroll = rememberLazyListState()
    val trips = if (showArchived) state.archivedTrips else state.activeTrips
    if (trips.isEmpty()) {
        when {
            showArchived -> TripStatus(R.string.trips_archived_empty)
            state.archivedTrips.isEmpty() -> SampleTripSummary()
            else -> TripStatus(R.string.trips_active_empty)
        }
        return
    }

    key(showArchived) {
        LazyColumn(
            state = if (showArchived) archivedScroll else activeScroll,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 24.dp, top = 16.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(trips, key = { it.id.toString() }) { trip ->
                if (showArchived) {
                    ArchivedTripCard(trip)
                } else {
                    key(trip.destination) {
                        val cover by produceState<TripCover?>(initialValue = null, key1 = trip.destination) {
                            value = loadCover(trip.destination)
                        }
                        ActiveTripCard(
                            trip = trip,
                            cover = cover,
                            onEdit = { onEditTrip(trip.id) },
                            onOverview = { onOpenOverview(trip.id) },
                        )
                    }
                }
            }
        }
    }
}
