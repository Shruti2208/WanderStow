package com.shruti.wanderstow.ui.places.form

import com.shruti.wanderstow.places.search.PlaceSearchResult

internal sealed interface SavedPlaceSearchStatus {
    data object Idle : SavedPlaceSearchStatus
    data object Searching : SavedPlaceSearchStatus
    data object Unavailable : SavedPlaceSearchStatus
    data object Failed : SavedPlaceSearchStatus
    data class Results(val places: List<PlaceSearchResult>) : SavedPlaceSearchStatus
}
