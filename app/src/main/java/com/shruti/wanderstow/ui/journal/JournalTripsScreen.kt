package com.shruti.wanderstow.ui.journal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.ui.components.PageHeader
import java.util.UUID

@Composable
internal fun JournalTripsRoute(
    onOpenTrip: (UUID) -> Unit,
    viewModel: JournalTripsViewModel = hiltViewModel(),
) {
    val tripLists by viewModel.tripLists.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        PageHeader(R.string.nav_journal)
        val lists = tripLists
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                lists == null -> item { Text(stringResource(R.string.trips_loading)) }
                lists.active.isEmpty() && lists.archived.isEmpty() ->
                    item { Text(stringResource(R.string.journal_no_trips)) }

                else -> {
                    items(lists.active, key = { it.id.toString() }) { trip ->
                        JournalTripRow(trip.name, trip.destination, onClick = { onOpenTrip(trip.id) })
                    }
                    if (lists.archived.isNotEmpty()) {
                        item {
                            Text(
                                stringResource(R.string.trips_archived),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.semantics { heading() },
                            )
                        }
                        items(lists.archived, key = { it.id.toString() }) { trip ->
                            JournalTripRow(trip.name, trip.destination, onClick = { onOpenTrip(trip.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JournalTripRow(name: String, destination: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            Text(
                destination,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
