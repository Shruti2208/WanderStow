package com.shruti.wanderstow.ui.explore

import com.shruti.wanderstow.R
import com.shruti.wanderstow.places.amenity.AmenityType

// Keep the package name stable for the selection saved by Android.
internal enum class AmenityFilter(val label: Int) {
    All(R.string.amenity_filter_all),
    Campsites(R.string.amenity_filter_campsites),
    Parking(R.string.amenity_parking),
    Facilities(R.string.amenity_filter_facilities);

    fun includes(type: AmenityType): Boolean = when (this) {
        All -> true
        Campsites -> type == AmenityType.Campsite
        Parking -> type == AmenityType.Parking
        Facilities -> type != AmenityType.Campsite && type != AmenityType.Parking
    }
}
