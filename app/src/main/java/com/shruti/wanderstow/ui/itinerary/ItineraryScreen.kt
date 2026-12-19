package com.shruti.wanderstow.ui.itinerary

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.R
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.ui.theme.CampfireInk
import com.shruti.wanderstow.ui.theme.ForestPine
import com.shruti.wanderstow.ui.theme.Parchment
import com.shruti.wanderstow.ui.theme.PineShade
import com.shruti.wanderstow.ui.theme.TrailOrange
import com.shruti.wanderstow.ui.theme.WanderStowTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID

@Composable
internal fun ItineraryRoute(
    onBack: () -> Unit,
    onAddItem: () -> Unit,
    onEditItem: (UUID) -> Unit,
    viewModel: ItineraryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ItineraryScreen(state, onBack, onAddItem, onEditItem, viewModel::moveItemBefore)
}

@Composable
private fun ItineraryScreen(
    state: ItineraryUiState,
    onBack: () -> Unit,
    onAddItem: () -> Unit,
    onEditItem: (UUID) -> Unit,
    onMoveItemBefore: (LocalDate, UUID, UUID) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ItineraryHeader(
            onBack = onBack,
            onAddItem = onAddItem.takeIf { state is ItineraryUiState.Content },
        )
        when (state) {
            ItineraryUiState.Loading -> ItineraryNotice(R.string.itinerary_loading)
            ItineraryUiState.Unavailable -> ItineraryNotice(R.string.itinerary_unavailable)
            is ItineraryUiState.Content -> {
                if (state.reorderStatus == ItineraryReorderStatus.Failed) {
                    ItineraryNotice(R.string.itinerary_reorder_failed)
                }
                if (state.items.isEmpty()) {
                    ItineraryNotice(R.string.itinerary_empty)
                } else {
                    ItineraryDays(
                        state.items,
                        reorderEnabled = state.reorderStatus != ItineraryReorderStatus.Saving,
                        onEditItem = onEditItem,
                        onMoveItemBefore = onMoveItemBefore,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ItineraryHeader(onBack: () -> Unit, onAddItem: (() -> Unit)?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(ForestPine, PineShade)))
            .padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
    ) {
        TextButton(
            onClick = onBack,
            colors = ButtonDefaults.textButtonColors(contentColor = Parchment),
            contentPadding = PaddingValues(end = 12.dp),
        ) {
            Text(stringResource(R.string.itinerary_back))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.trip_itinerary),
                style = MaterialTheme.typography.headlineLarge,
                color = Parchment,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (onAddItem != null) {
                Button(
                    onClick = onAddItem,
                    colors = ButtonDefaults.buttonColors(containerColor = TrailOrange, contentColor = CampfireInk),
                ) {
                    Text(stringResource(R.string.itinerary_item_add))
                }
            }
        }
    }
}

@Composable
private fun ItineraryNotice(@StringRes message: Int) {
    Text(
        text = stringResource(message),
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .padding(24.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun ItineraryDays(
    itinerary: List<ItineraryItem>,
    reorderEnabled: Boolean,
    onEditItem: (UUID) -> Unit,
    onMoveItemBefore: (LocalDate, UUID, UUID) -> Unit,
    modifier: Modifier = Modifier,
) {
    val days = remember(itinerary) { itinerary.groupBy(ItineraryItem::date) }
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
    ) {
        for ((date, dayItems) in days) {
            item(key = date.toEpochDay()) {
                Text(
                    text = dateFormat.format(date),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(top = 16.dp)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .semantics { heading() },
                )
            }
            itemsIndexed(dayItems, key = { _, item -> item.id.toString() }) { index, item ->
                val previous = dayItems.getOrNull(index - 1)
                val next = dayItems.getOrNull(index + 1)
                ItineraryItemRow(
                    item = item,
                    first = index == 0,
                    last = next == null,
                    showReorder = dayItems.size > 1,
                    onEdit = { onEditItem(item.id) },
                    onMoveUp = previous?.takeIf { reorderEnabled }?.let {
                        { onMoveItemBefore(date, item.id, it.id) }
                    },
                    onMoveDown = next?.takeIf { reorderEnabled }?.let {
                        { onMoveItemBefore(date, it.id, item.id) }
                    },
                )
            }
        }
    }
}

@Composable
private fun ItineraryItemRow(
    item: ItineraryItem,
    first: Boolean,
    last: Boolean,
    showReorder: Boolean,
    onEdit: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
) {
    val shape = if (last) RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp) else RectangleShape
    Column(modifier = Modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        if (!first) {
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .clickable(onClickLabel = stringResource(R.string.itinerary_item_edit_title), onClick = onEdit)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                item.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                    Text(notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (showReorder) {
                val arrow = painterResource(R.drawable.ic_itinerary_move_up)
                IconButton(onClick = { onMoveUp?.invoke() }, enabled = onMoveUp != null) {
                    Icon(arrow, contentDescription = stringResource(R.string.itinerary_move_up, item.title))
                }
                IconButton(onClick = { onMoveDown?.invoke() }, enabled = onMoveDown != null) {
                    Icon(
                        painter = arrow,
                        contentDescription = stringResource(R.string.itinerary_move_down, item.title),
                        modifier = Modifier.rotate(180f),
                    )
                }
            }
        }
    }
}

@Preview(name = "Itinerary", widthDp = 360, heightDp = 720)
@Preview(name = "Itinerary · Dark · Large text", widthDp = 360, heightDp = 720,
    fontScale = 1.5f, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ItineraryPreview() {
    val tripId = UUID(0, 1)
    val first = ItineraryItem(
        id = UUID(0, 2),
        tripId = tripId,
        date = LocalDate.of(2027, 7, 17),
        title = "Set up camp",
        position = 0,
        notes = "Pick up the campsite key before 5 pm.",
    )
    val second = first.copy(id = UUID(0, 3), title = "Riverside walk", position = 1, notes = null)
    val third = first.copy(id = UUID(0, 4), date = first.date.plusDays(1), title = "Helvellyn loop", notes = null)
    WanderStowTheme {
        Surface {
            ItineraryScreen(
                ItineraryUiState.Content(listOf(first, second, third)),
                onBack = {},
                onAddItem = {},
                onEditItem = {},
                onMoveItemBefore = { _, _, _ -> },
            )
        }
    }
}

@Preview(name = "Empty itinerary", widthDp = 360, heightDp = 720, fontScale = 1.5f)
@Composable
private fun EmptyItineraryPreview() {
    WanderStowTheme {
        Surface {
            ItineraryScreen(
                ItineraryUiState.Content(emptyList()),
                onBack = {},
                onAddItem = {},
                onEditItem = {},
                onMoveItemBefore = { _, _, _ -> },
            )
        }
    }
}
