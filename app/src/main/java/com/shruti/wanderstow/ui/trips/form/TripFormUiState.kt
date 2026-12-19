package com.shruti.wanderstow.ui.trips.form

import java.time.LocalDate

internal data class TripFormUiState(
    val isEditing: Boolean,
    val name: String = "",
    val destination: String = "",
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val showValidation: Boolean = false,
    val status: TripFormStatus = TripFormStatus.Editing,
) {
    val canEdit: Boolean
        get() = status == TripFormStatus.Editing || status == TripFormStatus.SaveFailed ||
            status == TripFormStatus.ArchiveFailed

    val isBusy: Boolean
        get() = status == TripFormStatus.Saving || status == TripFormStatus.Archiving

    val datesOutOfOrder: Boolean
        get() = startDate != null && endDate?.isBefore(startDate) == true
}
