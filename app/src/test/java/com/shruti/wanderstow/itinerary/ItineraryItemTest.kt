package com.shruti.wanderstow.itinerary

import java.time.LocalDate
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ItineraryItemTest {
    private val item = ItineraryItem(
        id = UUID(0, 1),
        tripId = UUID(0, 2),
        date = LocalDate.of(2027, 7, 17),
        title = "Riverside walk",
        position = 0,
    )

    @Test
    fun acceptsPositionZeroAndOmittedNotes() {
        assertEquals(0, item.position)
        assertNull(item.notes)
    }

    @Test
    fun rejectsWhitespaceOnlyTitles() {
        assertThrows(IllegalArgumentException::class.java) { item.copy(title = " \t") }
    }

    @Test
    fun rejectsNegativePositions() {
        assertThrows(IllegalArgumentException::class.java) { item.copy(position = -1) }
    }
}
