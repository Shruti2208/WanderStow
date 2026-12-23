package com.shruti.wanderstow.ui.places.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.ui.components.PrimaryActionButton

@Composable
internal fun SavedPlaceSearchFields(
    state: SavedPlaceFormUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSelectResult: (PlaceSearchResult) -> Unit,
    onEnterCoordinates: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val submit: () -> Unit = {
        if (state.canSearch) {
            focusManager.clearFocus()
            onSearch()
        }
    }

    OutlinedTextField(
        value = state.searchQuery,
        onValueChange = onQueryChange,
        label = { Text(stringResource(R.string.explore_search_label)) },
        placeholder = { Text(stringResource(R.string.explore_search_example)) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { submit() }),
    )
    Column {
        PrimaryActionButton(R.string.explore_search_action, onClick = submit, enabled = state.canSearch)
        TextButton(onClick = {
            focusManager.clearFocus()
            onEnterCoordinates()
        }) {
            Text(stringResource(R.string.saved_place_enter_coordinates))
        }
    }

    val status = state.searchStatus
    val message = when (status) {
        SavedPlaceSearchStatus.Idle -> null
        SavedPlaceSearchStatus.Searching -> R.string.explore_search_loading
        SavedPlaceSearchStatus.Unavailable -> R.string.explore_search_unavailable
        SavedPlaceSearchStatus.Failed -> R.string.explore_search_failed
        is SavedPlaceSearchStatus.Results -> R.string.explore_search_empty.takeIf { status.places.isEmpty() }
    }
    if (status == SavedPlaceSearchStatus.Searching) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
    if (message != null) {
        Text(stringResource(message), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
    if (status is SavedPlaceSearchStatus.Results) {
        status.places.forEach { place ->
            Surface(
                onClick = {
                    focusManager.clearFocus()
                    onSelectResult(place)
                },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(place.name, style = MaterialTheme.typography.titleMedium)
                    place.address?.let { address ->
                        Text(address, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
