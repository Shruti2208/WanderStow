package com.shruti.wanderstow.ui.journal

import java.util.UUID

internal const val MAX_JOURNAL_PHOTOS = 6

internal data class JournalComposerUiState(
    val body: String = "",
    val locationTag: String = "",
    val photoIds: List<UUID> = emptyList(),
    val status: JournalComposerStatus = JournalComposerStatus.Idle,
) {
    val busy: Boolean
        get() = status == JournalComposerStatus.Importing || status == JournalComposerStatus.Saving

    val canSave: Boolean
        get() = !busy && (body.isNotBlank() || photoIds.isNotEmpty())
}
