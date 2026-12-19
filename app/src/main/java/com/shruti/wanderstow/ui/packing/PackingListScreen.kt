package com.shruti.wanderstow.ui.packing

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.ui.components.TripPageHeader
import com.shruti.wanderstow.ui.theme.CampfireInk
import com.shruti.wanderstow.ui.theme.TrailOrange
import com.shruti.wanderstow.ui.theme.WanderStowTheme
import java.util.UUID

@Composable
internal fun PackingListRoute(
    onBack: () -> Unit,
    onAddItem: () -> Unit,
    onEditItem: (UUID) -> Unit,
    @StringRes backLabel: Int = R.string.trip_back_to_trips,
    viewModel: PackingListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PackingListScreen(state, onBack, onAddItem, onEditItem, viewModel::setPacked, backLabel)
}

@Composable
private fun PackingListScreen(
    state: PackingListUiState,
    onBack: () -> Unit,
    onAddItem: () -> Unit,
    onEditItem: (UUID) -> Unit,
    onSetPacked: (UUID, Boolean) -> Unit,
    @StringRes backLabel: Int = R.string.trip_back_to_trips,
) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TripPageHeader(R.string.packing_list_title, onBack, backLabel) {
            if (state is PackingListUiState.Content) {
                Button(
                    onClick = onAddItem,
                    colors = ButtonDefaults.buttonColors(containerColor = TrailOrange, contentColor = CampfireInk),
                ) {
                    Text(stringResource(R.string.packing_item_add))
                }
            }
        }

        when (state) {
            PackingListUiState.Loading -> PackingListNotice(R.string.packing_list_loading)
            PackingListUiState.Unavailable -> PackingListNotice(R.string.packing_list_unavailable)
            is PackingListUiState.Content -> {
                if (state.updateStatus == PackingListUpdateStatus.Failed) {
                    PackingListNotice(R.string.packing_status_update_failed)
                }
                if (state.items.isEmpty()) {
                    PackingListNotice(R.string.packing_list_empty)
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.items, key = { it.id.toString() }) { item ->
                            PackingListRow(
                                item = item,
                                onEdit = { onEditItem(item.id) },
                                onSetPacked = { onSetPacked(item.id, it) },
                                canSetPacked = state.updateStatus != PackingListUpdateStatus.Saving,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PackingListNotice(@StringRes message: Int) {
    Text(
        text = stringResource(message),
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .padding(24.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun PackingListRow(
    item: PackingListItem,
    onEdit: () -> Unit,
    onSetPacked: (Boolean) -> Unit,
    canSetPacked: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val toggleLabel = stringResource(
        if (item.isPacked) R.string.packing_mark_not_packed else R.string.packing_mark_packed,
        item.name,
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLowest,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClickLabel = stringResource(R.string.packing_item_edit_title), onClick = onEdit)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.packing_item_quantity, item.quantity),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(
                            if (item.isPacked) R.string.packing_item_packed else R.string.packing_item_not_packed,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (item.isPacked) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        modifier = Modifier
                            .background(
                                if (item.isPacked) colors.primaryContainer else colors.surfaceVariant,
                                MaterialTheme.shapes.small,
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Checkbox(
                checked = item.isPacked,
                onCheckedChange = onSetPacked,
                enabled = canSetPacked,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .semantics { contentDescription = toggleLabel },
            )
        }
    }
}

@Preview(name = "Packing list", widthDp = 360, heightDp = 720)
@Preview(
    name = "Packing list · Dark · Large text",
    widthDp = 320,
    heightDp = 720,
    fontScale = 1.5f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun PackingListPreview() {
    val tripId = UUID(0, 1)
    val items = listOf(
        PackingListItem(UUID(0, 2), tripId, "Headlamp", quantity = 2, isPacked = true),
        PackingListItem(UUID(0, 3), tripId, "Waterproof jacket"),
    )
    WanderStowTheme {
        PackingListScreen(
            PackingListUiState.Content(items),
            onBack = {},
            onAddItem = {},
            onEditItem = {},
            onSetPacked = { _, _ -> },
        )
    }
}
