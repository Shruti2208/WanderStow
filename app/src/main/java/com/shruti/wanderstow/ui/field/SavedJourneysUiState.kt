package com.shruti.wanderstow.ui.field

import com.shruti.wanderstow.journey.data.SavedJourneySummary

internal sealed interface SavedJourneysUiState {
    data object Loading : SavedJourneysUiState
    data object Unavailable : SavedJourneysUiState
    data class Content(val journeys: List<SavedJourneyListItem>) : SavedJourneysUiState
}

internal data class SavedJourneyListItem(
    val summary: SavedJourneySummary,
    val distanceMeters: Double,
)
