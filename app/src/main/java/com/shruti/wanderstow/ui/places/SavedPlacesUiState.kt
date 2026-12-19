package com.shruti.wanderstow.ui.places

import com.shruti.wanderstow.places.SavedPlace

internal sealed interface SavedPlacesUiState {
    data object Loading : SavedPlacesUiState

    data class Content(val places: List<SavedPlace>) : SavedPlacesUiState

    data object Unavailable : SavedPlacesUiState
}
