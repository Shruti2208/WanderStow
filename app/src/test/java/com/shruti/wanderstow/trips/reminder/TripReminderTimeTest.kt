package com.shruti.wanderstow.trips.reminder

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TripReminderTimeTest {
    private val london = ZoneId.of("Europe/London")

    @Test
    fun acceptsFutureTimesThroughTheTripStartDate() {
        val now = LocalDateTime.of(2027, 6, 10, 10, 0).atZone(london)
        val start = LocalDate.of(2027, 6, 12)

        assertEquals(Instant.parse("2027-06-12T08:00:00Z"), resolveReminderTime(start.atTime(9, 0), start, now))
        assertNull(resolveReminderTime(now.toLocalDateTime(), start, now))
        assertNull(resolveReminderTime(start.plusDays(1).atTime(9, 0), start, now))
    }

    @Test
    fun rejectsASkippedClockTimeAndFindsTheNextOccurrenceOfARepeatedHour() {
        val spring = LocalDate.of(2027, 3, 28)
        assertNull(resolveReminderTime(spring.atTime(1, 30), spring, spring.atStartOfDay(london)))

        val autumn = LocalDate.of(2027, 10, 31)
        val betweenOccurrences = Instant.parse("2027-10-31T00:45:00Z").atZone(london)
        assertEquals(
            Instant.parse("2027-10-31T01:30:00Z"),
            resolveReminderTime(autumn.atTime(1, 30), autumn, betweenOccurrences),
        )
    }
}
