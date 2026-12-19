package com.shruti.wanderstow.trips

import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class TripTest {
    private val trip = Trip(
        id = UUID.fromString("1bd07f6f-44dd-4a54-b5ae-a5b882a2741d"),
        name = "Lake District weekend",
        destination = "Grasmere",
        startDate = LocalDate.of(2027, 7, 17),
        endDate = LocalDate.of(2027, 7, 19),
    )

    @Test
    fun acceptsSingleDayTrip() {
        val singleDay = trip.copy(endDate = trip.startDate)

        assertEquals(singleDay.startDate, singleDay.endDate)
    }

    @Test
    fun rejectsAnEndDateBeforeTheStartDate() {
        assertThrows(IllegalArgumentException::class.java) {
            trip.copy(endDate = trip.startDate.minusDays(1))
        }
    }

    @Test
    fun rejectsABlankNameOrDestination() {
        assertThrows(IllegalArgumentException::class.java) { trip.copy(name = " ") }
        assertThrows(IllegalArgumentException::class.java) { trip.copy(destination = " ") }
    }

    @Test
    fun archivingPreservesTheTripDetails() {
        val archivedAt = Instant.parse("2027-07-20T12:00:00Z")
        val archived = trip.copy(archivedAt = archivedAt)

        assertNull(trip.archivedAt)
        assertEquals(archivedAt, archived.archivedAt)
        assertEquals(trip, archived.copy(archivedAt = null))
    }
}
