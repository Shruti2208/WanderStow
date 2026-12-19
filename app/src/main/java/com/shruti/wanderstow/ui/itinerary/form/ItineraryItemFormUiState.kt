package com.shruti.wanderstow.ui.itinerary.form

import java.time.LocalDate

internal data class ItineraryItemFormUiState(
    val isEditing: Boolean = false,
    val title: String = "",
    val date: LocalDate? = null,
    val tripDates: ClosedRange<LocalDate>? = null,
    val notes: String = "",
    val showValidation: Boolean = false,
    val status: ItineraryItemFormStatus = ItineraryItemFormStatus.Editing,
) {
    val canEdit: Boolean
        get() = status == ItineraryItemFormStatus.Editing || status == ItineraryItemFormStatus.SaveFailed ||
            status == ItineraryItemFormStatus.DeleteFailed

    val isBusy: Boolean
        get() = status == ItineraryItemFormStatus.Saving || status == ItineraryItemFormStatus.Deleting

    val titleMissing: Boolean get() = showValidation && title.isBlank()
    val dateMissing: Boolean get() = showValidation && date == null
    val dateOutsideTrip: Boolean
        get() = date != null && tripDates != null && date !in tripDates
}
