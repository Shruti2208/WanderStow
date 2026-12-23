package com.shruti.wanderstow.ui.places.form

import com.shruti.wanderstow.places.SavedPlace

private val decimalDegrees = Regex("[+-]?(?:[0-9]+(?:[.,][0-9]*)?|[.,][0-9]+)")

internal data class SavedPlaceFormUiState(
    val isEditing: Boolean = false,
    val name: String = "",
    val latitudeInput: String = "",
    val longitudeInput: String = "",
    val showValidation: Boolean = false,
    val status: SavedPlaceFormStatus = SavedPlaceFormStatus.Editing,
    val manualCoordinates: Boolean = false,
    val selectedLocation: String? = null,
    val searchQuery: String = "",
    val searchStatus: SavedPlaceSearchStatus = SavedPlaceSearchStatus.Idle,
) {
    val showCoordinateFields: Boolean get() = isEditing || manualCoordinates
    val showSearch: Boolean get() = !showCoordinateFields && selectedLocation == null
    val isAddingDetails: Boolean get() = !isEditing && !showSearch
    val canSearch: Boolean
        get() = showSearch && canEdit && searchQuery.isNotBlank() && searchStatus != SavedPlaceSearchStatus.Searching

    val latitude: Double?
        get() = latitudeInput.parseDegrees()?.takeIf { it in SavedPlace.latitudeRange }
    val longitude: Double?
        get() = longitudeInput.parseDegrees()?.takeIf { it in SavedPlace.longitudeRange }

    val nameMissing: Boolean get() = showValidation && name.isBlank()
    val latitudeInvalid: Boolean get() = showValidation && latitude == null
    val longitudeInvalid: Boolean get() = showValidation && longitude == null
    val canEdit: Boolean
        get() = status == SavedPlaceFormStatus.Editing || status == SavedPlaceFormStatus.SaveFailed ||
            status == SavedPlaceFormStatus.DeleteFailed

    val isBusy: Boolean
        get() = status == SavedPlaceFormStatus.Saving || status == SavedPlaceFormStatus.Deleting
}

private fun String.parseDegrees(): Double? =
    trim().replace('−', '-').takeIf(decimalDegrees::matches)?.replace(',', '.')?.toDoubleOrNull()
