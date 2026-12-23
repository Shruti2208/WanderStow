package com.shruti.wanderstow.trips.widget

import com.shruti.wanderstow.trips.Trip
import java.time.LocalDate

internal fun nextUpcomingTrip(trips: List<Trip>, today: LocalDate): Trip? =
    trips.asSequence()
        .filter { it.archivedAt == null && !it.startDate.isBefore(today) }
        .minWithOrNull(compareBy({ it.startDate }, { it.id.toString() }))
