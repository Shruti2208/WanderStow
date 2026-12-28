package com.shruti.wanderstow.trips.widget

import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.nextUpcomingTrip
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NextTripTest {
    private val today = LocalDate.of(2026, 12, 31)

    @Test
    fun picksEarliestStartIncludingTodayAndBreaksTiesById() {
        val nextYear = trip(1, today.plusDays(1))
        val first = trip(2, today)
        val second = trip(3, today)
        val archived = trip(0, today).copy(archivedAt = Instant.EPOCH)
        val alreadyStarted = trip(4, today.minusDays(1))

        assertEquals(first, nextUpcomingTrip(listOf(nextYear, second, archived, first, alreadyStarted), today))
    }

    @Test
    fun advancesWhenTheLocalDateChanges() {
        val first = trip(1, today)
        val tomorrow = trip(2, today.plusDays(1))

        assertEquals(tomorrow, nextUpcomingTrip(listOf(first, tomorrow), today.plusDays(1)))
    }

    @Test
    fun returnsNoTripWhenThereAreNoEligibleStarts() {
        val past = trip(1, today.minusDays(1))
        val archived = trip(2, today.plusDays(1)).copy(archivedAt = Instant.EPOCH)

        assertNull(nextUpcomingTrip(listOf(past, archived), today))
        assertNull(nextUpcomingTrip(emptyList(), today))
    }

    private fun trip(id: Long, start: LocalDate) =
        Trip(UUID(0, id), "Trip $id", "Grasmere", start, start.plusDays(2))
}
