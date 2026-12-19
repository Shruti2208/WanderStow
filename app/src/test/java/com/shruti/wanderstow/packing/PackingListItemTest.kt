package com.shruti.wanderstow.packing

import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class PackingListItemTest {
    private val item = PackingListItem(
        id = UUID(0, 1),
        tripId = UUID(0, 2),
        name = "Water bottle",
    )

    @Test
    fun defaultsToOneUnpackedItem() {
        assertEquals(1, item.quantity)
        assertFalse(item.isPacked)
        assertEquals(2, item.copy(quantity = 2).quantity)
    }

    @Test
    fun rejectsBlankNames() {
        assertThrows(IllegalArgumentException::class.java) { item.copy(name = "") }
        assertThrows(IllegalArgumentException::class.java) { item.copy(name = " \t") }
    }

    @Test
    fun rejectsQuantitiesBelowOne() {
        assertThrows(IllegalArgumentException::class.java) { item.copy(quantity = 0) }
        assertThrows(IllegalArgumentException::class.java) { item.copy(quantity = -1) }
    }
}
