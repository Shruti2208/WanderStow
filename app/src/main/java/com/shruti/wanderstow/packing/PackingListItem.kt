package com.shruti.wanderstow.packing

import java.util.UUID

internal data class PackingListItem(
    val id: UUID,
    val tripId: UUID,
    val name: String,
    val quantity: Int = 1,
    val isPacked: Boolean = false,
) {
    init {
        require(name.isNotBlank()) { "Packing list item name must not be blank." }
        require(quantity >= 1) { "Packing list item quantity must be at least 1." }
    }
}
