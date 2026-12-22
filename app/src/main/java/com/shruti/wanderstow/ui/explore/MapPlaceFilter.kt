package com.shruti.wanderstow.ui.explore

import com.shruti.wanderstow.R
import com.shruti.wanderstow.places.amenity.AmenityType

internal enum class MapPlaceFilter(val label: Int) {
    All(R.string.amenity_filter_all),
    Campsites(R.string.amenity_filter_campsites),
    Parking(R.string.amenity_parking),
    Facilities(R.string.amenity_filter_facilities),
    Other(R.string.explore_map_filter_other);

    fun includes(type: AmenityType?): Boolean = when (this) {
        All -> true
        Campsites -> type == AmenityType.Campsite
        Parking -> type == AmenityType.Parking
        Facilities -> type == AmenityType.Toilets || type == AmenityType.DrinkingWater || type == AmenityType.Shower
        Other -> type == null
    }
}
