package com.shruti.wanderstow.ui.field.saved

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.ui.field.journeyDistanceLabel
import com.shruti.wanderstow.ui.field.journeyElapsedLabel
import com.shruti.wanderstow.ui.field.journeyStartLabel
import com.shruti.wanderstow.ui.field.route.distanceMeters

@Composable
internal fun SavedJourneyRow(journey: SavedJourneyListItem, onOpen: () -> Unit) {
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val title = journey.summary.name
                    ?: if (journey.summary.imported) stringResource(R.string.field_imported_track) else null
                title?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                Text(
                    journeyStartLabel(journey.summary.startedAtMillis),
                    style = if (title != null) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                )
                Text(journeyElapsedLabel(journey.summary.elapsedMillis), style = MaterialTheme.typography.bodyMedium)
                Text(journeyDistanceLabel(journey.distanceMeters), style = MaterialTheme.typography.bodyMedium)
            }
            Icon(painterResource(R.drawable.ic_trip_open), contentDescription = null)
        }
    }
}
