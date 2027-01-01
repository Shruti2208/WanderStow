package com.shruti.wanderstow.ui.places.form

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedPlaceFormUiStateTest {
    @Test
    fun aPinOpensPlaceDetailsWithoutShowingCoordinateFields() {
        val empty = SavedPlaceFormUiState()
        assertTrue(empty.showSearch)

        val pin = empty.copy(latitudeInput = "54.455", longitudeInput = "-3.01")
        assertTrue(pin.isAddingDetails)
        assertFalse(pin.showSearch)
        assertFalse(pin.showCoordinateFields)
    }

    @Test
    fun acceptsSignedDecimalDegreesWithEitherDecimalSeparator() {
        val draft = SavedPlaceFormUiState(latitudeInput = " 54.455 ", longitudeInput = "−3,01")
        assertEquals(54.455, checkNotNull(draft.latitude), 0.0)
        assertEquals(-3.01, checkNotNull(draft.longitude), 0.0)
    }

    @Test
    fun rejectsMissingMalformedAndOutOfRangeCoordinates() {
        val draft = SavedPlaceFormUiState()
        for (input in listOf("", "54.4N", "1,2.3", "NaN", "Infinity", "0x1p2", "91", "-91")) {
            assertNull(draft.copy(latitudeInput = input).latitude)
        }
        for (input in listOf("", "west", "181", "-181")) {
            assertNull(draft.copy(longitudeInput = input).longitude)
        }
    }
}
