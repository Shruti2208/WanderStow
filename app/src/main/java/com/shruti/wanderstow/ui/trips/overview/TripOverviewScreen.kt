package com.shruti.wanderstow.ui.trips.overview

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.ui.components.TripActionsMenu
import com.shruti.wanderstow.ui.components.PageHeader
import com.shruti.wanderstow.ui.explore.OfflineMapViewModel
import com.shruti.wanderstow.ui.trips.MapCoverage
import com.shruti.wanderstow.ui.trips.Readiness
import com.shruti.wanderstow.ui.trips.TripOfflineReadinessSummary
import com.shruti.wanderstow.ui.trips.TripOfflineReadinessUiState
import com.shruti.wanderstow.ui.trips.reminder.TripReminderSection
import com.shruti.wanderstow.ui.theme.Parchment
import com.shruti.wanderstow.ui.places.OpenStreetMapAttribution
import com.shruti.wanderstow.ui.theme.WanderStowTheme
import com.shruti.wanderstow.weather.TripWeatherStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

@Composable
internal fun TripOverviewRoute(
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenItinerary: () -> Unit,
    onOpenPacking: () -> Unit,
    onOpenPlaces: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenOfflineMap: () -> Unit,
    viewModel: TripOverviewViewModel = hiltViewModel(),
    mapViewModel: OfflineMapViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val mapStatus by mapViewModel.status.collectAsStateWithLifecycle()
    LaunchedEffect(mapViewModel) { mapViewModel.load() }
    TripOverviewScreen(
        state, onBack, onEdit, onOpenItinerary, onOpenPacking, onOpenPlaces, onOpenJournal,
        viewModel::refreshWeather, viewModel::prepareTrip, viewModel::cancelPreparation,
        mapStatus,
        reminder = { trip -> TripReminderSection(trip) },
    ) {
        TripOfflineMapReadiness(mapStatus, mapViewModel::download, mapViewModel::pause, onOpenOfflineMap)
    }
}

@Composable
private fun TripOverviewScreen(
    state: TripOverviewUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenItinerary: () -> Unit,
    onOpenPacking: () -> Unit,
    onOpenPlaces: () -> Unit,
    onOpenJournal: () -> Unit,
    onRefreshWeather: () -> Unit,
    onPrepareTrip: () -> Unit,
    onCancelPreparation: () -> Unit,
    mapStatus: OfflineMapStatus,
    reminder: @Composable (Trip) -> Unit = {},
    offlineMap: @Composable () -> Unit,
) {
    val content = state as? TripOverviewUiState.Content
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        PageHeader(
            title = content?.trip?.name ?: stringResource(R.string.trip_overview_title),
            onBack = onBack,
        ) {
            if (content != null) TripActionsMenu(content.trip.name, onEdit, tint = Parchment)
        }

        when (state) {
            TripOverviewUiState.Loading -> Text(stringResource(R.string.edit_trip_loading), Modifier.padding(24.dp))
            TripOverviewUiState.Unavailable -> Text(
                stringResource(R.string.trip_overview_unavailable),
                Modifier.padding(24.dp),
            )
            is TripOverviewUiState.Content ->
                TripOverviewContent(
                    state, onOpenItinerary, onOpenPacking, onOpenPlaces, onOpenJournal,
                    onRefreshWeather, onPrepareTrip, onCancelPreparation,
                    mapStatus, reminder, offlineMap,
                )
        }
    }
}

@Composable
private fun TripOverviewContent(
    state: TripOverviewUiState.Content,
    onOpenItinerary: () -> Unit,
    onOpenPacking: () -> Unit,
    onOpenPlaces: () -> Unit,
    onOpenJournal: () -> Unit,
    onRefreshWeather: () -> Unit,
    onPrepareTrip: () -> Unit,
    onCancelPreparation: () -> Unit,
    mapStatus: OfflineMapStatus,
    reminder: @Composable (Trip) -> Unit,
    offlineMap: @Composable () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    }
    val trip = state.trip
    val start = dateFormat.format(trip.startDate)
    val end = dateFormat.format(trip.endDate)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(trip.destination, style = MaterialTheme.typography.titleLarge)
            OverviewDetail(if (trip.startDate == trip.endDate) start else stringResource(R.string.trip_overview_dates, start, end))
        }
        TripOfflineReadinessSummary(state.offlineReadiness, mapStatus)

        if (!trip.startDate.isBefore(LocalDate.now())) reminder(trip)

        OverviewSection(R.string.trip_itinerary, onOpenItinerary) {
            if (state.itinerary.isEmpty()) {
                OverviewDetail(stringResource(R.string.itinerary_empty))
            } else {
                state.itinerary.take(3).forEach { item ->
                    Column {
                        Text(item.title, style = MaterialTheme.typography.titleSmall)
                        OverviewDetail(dateFormat.format(item.date))
                    }
                }
            }
        }
        OverviewSection(R.string.packing_list_title, onOpenPacking) {
            if (state.packing.isEmpty()) {
                OverviewDetail(stringResource(R.string.packing_list_empty))
            } else {
                OverviewDetail(stringResource(R.string.trip_overview_packed_count, state.packedCount, state.packing.size))
                LinearProgressIndicator(
                    progress = { state.packedCount.toFloat() / state.packing.size },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        OverviewSection(R.string.saved_places_title, onOpenPlaces) {
            if (state.places.isEmpty()) {
                OverviewDetail(stringResource(R.string.saved_places_empty))
            } else {
                state.places.take(3).forEach { place -> OverviewDetail(place.name) }
            }
        }
        if (state.places.take(3).any { it.amenityType != null }) OpenStreetMapAttribution()
        OverviewSection(R.string.journal_timeline_title, onOpenJournal) {}
        TripOfflineReadinessSection(
            state.offlineReadiness,
            state.preparation,
            state.downloadedPlaces,
            weatherRefreshing = state.weather.status == TripWeatherStatus.Refreshing,
            onPrepareTrip = onPrepareTrip,
            onCancelPreparation = onCancelPreparation,
            offlineMap = offlineMap,
        )

        TripWeatherSection(state.weather, onRefreshWeather, allowRefresh = !state.preparation.isRunning)
    }
}

@Composable
private fun OverviewSection(
    @StringRes title: Int,
    onOpen: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                Icon(
                    painterResource(R.drawable.ic_trip_back),
                    contentDescription = null,
                    modifier = Modifier.rotate(180f),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            content()
        }
    }
}

@Composable
private fun OverviewDetail(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Preview(name = "Trip overview", widthDp = 360, heightDp = 720)
@Preview(name = "Trip overview · Large text", widthDp = 320, heightDp = 720, fontScale = 1.5f)
@Composable
private fun TripOverviewPreview() {
    val id = UUID(0, 1)
    val date = LocalDate.of(2027, 7, 17)
    WanderStowTheme {
        TripOverviewScreen(
            state = TripOverviewUiState.Content(
                trip = Trip(id, "Lake District weekend", "Grasmere", date, date.plusDays(2)),
                itinerary = listOf(ItineraryItem(UUID(0, 2), id, date, "Riverside walk", 0)),
                packing = listOf(PackingListItem(UUID(0, 3), id, "Headlamp", isPacked = true)),
                places = listOf(SavedPlace(UUID(0, 4), id, "Grasmere village", 54.46051, -3.02217)),
                offlineReadiness = TripOfflineReadinessUiState(
                    Readiness.Ready, Readiness.Ready, MapCoverage.Inside, savedPlacesOutsideMap = 0,
                ),
            ),
            onBack = {},
            onEdit = {},
            onOpenItinerary = {},
            onOpenPacking = {},
            onOpenPlaces = {},
            onOpenJournal = {},
            onRefreshWeather = {},
            onPrepareTrip = {},
            onCancelPreparation = {},
            mapStatus = OfflineMapStatus.Ready,
        ) {
            TripOfflineMapReadiness(OfflineMapStatus.Ready, onDownload = {}, onPause = {}, onOpen = {})
        }
    }
}
