package com.shruti.wanderstow.ui.itinerary

import com.shruti.wanderstow.itinerary.ItineraryItem

internal sealed interface ItineraryUiState {
    data object Loading : ItineraryUiState

    data class Content(
        val items: List<ItineraryItem>,
        val reorderStatus: ItineraryReorderStatus = ItineraryReorderStatus.Idle,
    ) : ItineraryUiState

    data object Unavailable : ItineraryUiState
}
