package com.shruti.wanderstow.journal

import java.time.Instant
import java.util.UUID

internal data class JournalNote(
    val id: Long,
    val body: String,
    val createdAt: Instant,
    val locationTag: String?,
    val photoIds: List<UUID>,
)
