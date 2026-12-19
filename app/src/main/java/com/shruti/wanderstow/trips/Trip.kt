package com.shruti.wanderstow.trips

import java.time.Instant
import java.time.LocalDate
import java.util.UUID

internal data class Trip(
    val id: UUID,
    val name: String,
    val destination: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val archivedAt: Instant? = null,
) {
    init {
        require(name.isNotBlank()) { "Trip name must not be blank." }
        require(destination.isNotBlank()) { "Trip destination must not be blank." }
        require(!endDate.isBefore(startDate)) { "The end date must be on or after the start date." }
    }
}
