package com.shruti.wanderstow.ui.explore.map

import com.shruti.wanderstow.places.SavedPlace
import java.util.UUID

internal data class ExploreMapPlacesUiState(
    val tripId: UUID? = null,
    val places: List<SavedPlace> = emptyList(),
    val isLoading: Boolean = false,
    val unavailable: Boolean = false,
)
