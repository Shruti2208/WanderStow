package com.shruti.wanderstow.ui.explore

import com.shruti.wanderstow.R
import com.shruti.wanderstow.places.amenity.AmenityType

// Keep this package name stable for selections saved by Android.
internal enum class MapPlaceFilter(val label: Int, val icon: Int? = null) {
    All(R.string.amenity_filter_all),
    Campsites(R.string.amenity_filter_campsites, R.drawable.ic_map_campsite),
    Parking(R.string.amenity_parking, R.drawable.ic_map_parking),
    Facilities(R.string.amenity_filter_facilities, R.drawable.ic_map_facilities),

    // Keep the serialized name readable in older SavedStateHandle snapshots.
    Other(R.string.amenity_filter_all);

    fun includes(type: AmenityType?): Boolean = when (this) {
        All, Other -> true
        Campsites -> type == AmenityType.Campsite
        Parking -> type == AmenityType.Parking
        Facilities -> type == AmenityType.Toilets || type == AmenityType.DrinkingWater || type == AmenityType.Shower
    }
}
