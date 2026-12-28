package com.shruti.wanderstow.ui.field.saved.detail

import com.shruti.wanderstow.ui.field.route.RouteCoordinate
import com.shruti.wanderstow.ui.field.route.distanceMeters

internal sealed interface SavedJourneyUiState {
    data object Loading : SavedJourneyUiState
    data object Unavailable : SavedJourneyUiState
    data class Content(
        val startedAtMillis: Long,
        val elapsedMillis: Long,
        val imported: Boolean,
        val name: String?,
        val route: List<List<RouteCoordinate>>,
    ) : SavedJourneyUiState {
        val pointCount: Int get() = route.sumOf { it.size }
        val distanceMeters: Double = route.distanceMeters()
    }
}
