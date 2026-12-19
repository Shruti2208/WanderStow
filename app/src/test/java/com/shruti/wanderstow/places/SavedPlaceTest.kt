package com.shruti.wanderstow.places

import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SavedPlaceTest {
    private val place = SavedPlace(
        id = UUID(0, 1),
        tripId = UUID(0, 2),
        name = "Grasmere",
        latitude = 54.46,
        longitude = -3.02,
    )

    @Test
    fun acceptsCoordinateBoundaries() {
        val lower = place.copy(latitude = -90.0, longitude = -180.0)
        val upper = place.copy(latitude = 90.0, longitude = 180.0)
        assertEquals(-90.0, lower.latitude, 0.0)
        assertEquals(-180.0, lower.longitude, 0.0)
        assertEquals(90.0, upper.latitude, 0.0)
        assertEquals(180.0, upper.longitude, 0.0)
    }

    @Test
    fun rejectsBlankNames() {
        assertThrows(IllegalArgumentException::class.java) { place.copy(name = "") }
        assertThrows(IllegalArgumentException::class.java) { place.copy(name = " \t") }
    }

    @Test
    fun rejectsLatitudeOutsideItsRange() {
        assertThrows(IllegalArgumentException::class.java) { place.copy(latitude = -90.01) }
        assertThrows(IllegalArgumentException::class.java) { place.copy(latitude = 90.01) }
    }

    @Test
    fun rejectsLongitudeOutsideItsRange() {
        assertThrows(IllegalArgumentException::class.java) { place.copy(longitude = -180.01) }
        assertThrows(IllegalArgumentException::class.java) { place.copy(longitude = 180.01) }
    }

    @Test
    fun rejectsNonFiniteCoordinates() {
        for (value in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
            assertThrows(IllegalArgumentException::class.java) { place.copy(latitude = value) }
            assertThrows(IllegalArgumentException::class.java) { place.copy(longitude = value) }
        }
    }
}
