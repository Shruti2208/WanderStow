package com.shruti.wanderstow.ui.places

import android.net.Uri
import androidx.annotation.StringRes
import com.shruti.wanderstow.R
import com.shruti.wanderstow.places.SavedPlace

internal enum class ExternalPlaceMap(@param:StringRes @get:StringRes val label: Int) {
    Google(R.string.saved_place_open_google_maps),
    Apple(R.string.saved_place_open_apple_maps);

    fun uri(place: SavedPlace): Uri {
        val coordinate = "${place.latitude.toBigDecimal().toPlainString()},${place.longitude.toBigDecimal().toPlainString()}"
        return when (this) {
            Google -> Uri.parse("https://www.google.com/maps/search/").buildUpon()
                .appendQueryParameter("api", "1")
                .appendQueryParameter("query", coordinate)
                .build()
            Apple -> Uri.parse("https://maps.apple.com/place").buildUpon()
                .appendQueryParameter("coordinate", coordinate)
                .build()
        }
    }
}
