package com.shruti.wanderstow.ui.field

import com.shruti.wanderstow.journey.ActiveJourney
import com.shruti.wanderstow.ui.field.route.RouteCoordinate
import com.shruti.wanderstow.ui.field.route.distanceMeters

internal data class FieldUiState(
    val status: FieldStatus = FieldStatus.Loading,
    val journeyId: Long? = null,
    val route: List<List<RouteCoordinate>> = emptyList(),
    val savedElapsedMillis: Long = 0,
    val active: ActiveJourney? = null,
    val busy: Boolean = false,
    val failed: Boolean = false,
) {
    val pointCount: Int get() = route.sumOf { it.size }
    val distanceMeters: Double = route.distanceMeters()

    fun elapsedMillis(now: Long): Long = active?.elapsed(now) ?: savedElapsedMillis
}
