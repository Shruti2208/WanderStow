package com.shruti.wanderstow.ui.journal

import com.shruti.wanderstow.journal.JournalNote
import com.shruti.wanderstow.trips.Trip

internal sealed interface JournalTimelineUiState {
    data object Loading : JournalTimelineUiState
    data object Unavailable : JournalTimelineUiState
    data class Content(val trip: Trip, val notes: List<JournalNote>) : JournalTimelineUiState
}
