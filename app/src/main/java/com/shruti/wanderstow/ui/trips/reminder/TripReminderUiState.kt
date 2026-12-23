package com.shruti.wanderstow.ui.trips.reminder

import java.time.Instant

internal data class TripReminderUiState(
    val scheduledAt: Instant? = null,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val isUpdating: Boolean = false,
    val updateFailed: Boolean = false,
)
