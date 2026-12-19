package com.shruti.wanderstow.itinerary

import java.time.LocalDate
import java.util.UUID

internal data class ItineraryItem(
    val id: UUID,
    val tripId: UUID,
    val date: LocalDate,
    val title: String,
    val position: Int,
    val notes: String? = null,
) {
    init {
        require(title.isNotBlank()) { "Itinerary item title must not be blank." }
        require(position >= 0) { "Itinerary item position must be non-negative." }
    }
}
