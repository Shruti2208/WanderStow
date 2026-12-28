package com.shruti.wanderstow.ui.trips

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.cover.TripCover
import com.shruti.wanderstow.ui.components.PageHeader
import com.shruti.wanderstow.ui.components.PrimaryActionButton
import com.shruti.wanderstow.ui.explore.offline.OfflineMapViewModel
import com.shruti.wanderstow.ui.trips.list.ActiveTripCard
import com.shruti.wanderstow.ui.trips.list.ArchivedTripCard
import com.shruti.wanderstow.ui.trips.list.NextTripTimeline
import com.shruti.wanderstow.ui.trips.list.SampleTripSummary
import com.shruti.wanderstow.ui.trips.readiness.TripOfflineReadinessUiState
import java.util.UUID
import kotlinx.coroutines.flow.Flow

@Composable
internal fun TripsRoute(
    onCreateTrip: () -> Unit,
    onEditTrip: (UUID) -> Unit,
    onOpenOverview: (UUID) -> Unit,
    viewModel: TripsViewModel = hiltViewModel(),
    mapViewModel: OfflineMapViewModel = hiltViewModel(),
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshToday() }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val mapStatus by mapViewModel.status.collectAsStateWithLifecycle()
    val hasActiveTrips = (state as? TripsUiState.Content)?.activeTrips?.isNotEmpty() == true
    LaunchedEffect(mapViewModel, hasActiveTrips) { if (hasActiveTrips) mapViewModel.load() }
    TripsScreen(
        state, onCreateTrip, onEditTrip, onOpenOverview,
        loadCover = viewModel::loadCover,
        mapStatus = mapStatus,
        observeReadiness = viewModel::observeReadiness,
        observeItinerary = viewModel::observeItinerary,
    )
}

@Composable
internal fun TripsScreen(
    state: TripsUiState,
    onCreateTrip: () -> Unit,
    onEditTrip: (UUID) -> Unit,
    onOpenOverview: (UUID) -> Unit,
    loadCover: suspend (String) -> TripCover?,
    mapStatus: OfflineMapStatus,
    observeReadiness: (Trip) -> Flow<TripOfflineReadinessUiState>,
    observeItinerary: (UUID) -> Flow<Result<List<ItineraryItem>>>,
) {
    var showArchived by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        PageHeader(R.string.nav_trips) {
            PrimaryActionButton(
                R.string.trips_new_trip,
                onClick = {
                    showArchived = false
                    onCreateTrip()
                },
            )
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
                        current, showArchived, onEditTrip, onOpenOverview, loadCover, mapStatus,
                        observeReadiness, observeItinerary,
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
    mapStatus: OfflineMapStatus,
    observeReadiness: (Trip) -> Flow<TripOfflineReadinessUiState>,
    observeItinerary: (UUID) -> Flow<Result<List<ItineraryItem>>>,
) {
    val activeScroll = rememberLazyListState()
    val archivedScroll = rememberLazyListState()
    val nextTrip = state.nextTrip.takeUnless { showArchived }
    val trips = when {
        showArchived -> state.archivedTrips
        nextTrip != null -> listOf(nextTrip) + state.activeTrips.filterNot { it.id == nextTrip.id }
        else -> state.activeTrips
    }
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
                        val readiness by key(trip) {
                            remember(trip, observeReadiness) { observeReadiness(trip) }
                                .collectAsStateWithLifecycle(initialValue = null)
                        }
                        val timeline: (@Composable () -> Unit)? = if (trip.id == nextTrip?.id) {
                            {
                                val itinerary by remember(trip.id, observeItinerary) { observeItinerary(trip.id) }
                                    .collectAsStateWithLifecycle(initialValue = null)
                                NextTripTimeline(itinerary)
                            }
                        } else null
                        ActiveTripCard(
                            trip = trip,
                            cover = cover,
                            readiness = readiness,
                            mapStatus = mapStatus,
                            onEdit = { onEditTrip(trip.id) },
                            onOverview = { onOpenOverview(trip.id) },
                            timeline = timeline,
                        )
                    }
                }
            }
        }
    }
}
