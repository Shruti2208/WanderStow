package com.shruti.wanderstow.ui.trips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.ui.components.PageHeader
import com.shruti.wanderstow.ui.components.PrimaryActionButton
import com.shruti.wanderstow.ui.trips.list.ArchivedTripCard
import com.shruti.wanderstow.ui.trips.list.TripDates
import java.util.UUID

@Composable
internal fun TripsListPane(
    viewModel: TripsViewModel,
    selectedTripId: String?,
    onCreateTrip: () -> Unit,
    onSelectTrip: (UUID) -> Unit,
    modifier: Modifier = Modifier,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshToday() }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showArchived by rememberSaveable { mutableStateOf(false) }

    Column(modifier.semantics { isTraversalGroup = true }) {
        PageHeader(R.string.nav_trips) {
            PrimaryActionButton(
                R.string.trips_new_trip,
                onClick = {
                    showArchived = false
                    onCreateTrip()
                },
            )
        }
        when (val current = state) {
            TripsUiState.Loading -> TripStatus(R.string.trips_loading)
            TripsUiState.Unavailable -> TripStatus(R.string.trips_unavailable)
            is TripsUiState.Content -> {
                TripListSelector(showArchived, onSelectArchive = { showArchived = it })
                TripPaneRows(current, showArchived, selectedTripId, onSelectTrip)
            }
        }
    }
}

@Composable
private fun TripPaneRows(
    state: TripsUiState.Content,
    showArchived: Boolean,
    selectedTripId: String?,
    onSelectTrip: (UUID) -> Unit,
) {
    val activeScroll = rememberLazyListState()
    val archivedScroll = rememberLazyListState()
    val trips = state.orderedTrips(showArchived)
    if (trips.isEmpty()) {
        TripStatus(if (showArchived) R.string.trips_archived_empty else R.string.trips_active_empty)
        return
    }

    key(showArchived) {
        LazyColumn(
            state = if (showArchived) archivedScroll else activeScroll,
            modifier = Modifier.fillMaxSize().then(if (showArchived) Modifier else Modifier.selectableGroup()),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(trips, key = { it.id.toString() }) { trip ->
                if (showArchived) {
                    ArchivedTripCard(trip)
                } else {
                    TripPaneRow(trip, selectedTripId == trip.id.toString(), onSelect = { onSelectTrip(trip.id) })
                }
            }
        }
    }
}

@Composable
private fun TripPaneRow(trip: Trip, selected: Boolean, onSelect: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (selected) colors.secondaryContainer else colors.surfaceContainerLowest,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .selectable(selected = selected, role = Role.Button, onClick = onSelect)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(trip.name, style = MaterialTheme.typography.titleMedium)
            if (!trip.destination.equals(trip.name, ignoreCase = true)) {
                Text(trip.destination, style = MaterialTheme.typography.bodyMedium)
            }
            TripDates(trip)
        }
    }
}

@Composable
internal fun TripPanePlaceholder() {
    Text(
        stringResource(R.string.trips_select_trip),
        modifier = Modifier.padding(24.dp),
        style = MaterialTheme.typography.bodyLarge,
    )
}
