package com.shruti.wanderstow.ui.places

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import com.shruti.wanderstow.R
import com.shruti.wanderstow.places.SavedPlace

internal enum class ExternalPlaceMap(@param:StringRes @get:StringRes val label: Int) {
    GoogleDirections(R.string.saved_place_get_directions),
    Google(R.string.saved_place_open_google_maps),
    Apple(R.string.saved_place_open_apple_maps);

    private fun webUri(coordinate: String): Uri = when (this) {
        GoogleDirections -> Uri.parse("https://www.google.com/maps/dir/").buildUpon()
            .appendQueryParameter("api", "1")
            .appendQueryParameter("destination", coordinate)
            .build()
        Google -> Uri.parse("https://www.google.com/maps/search/").buildUpon()
            .appendQueryParameter("api", "1")
            .appendQueryParameter("query", coordinate)
            .build()
        Apple -> Uri.parse("https://maps.apple.com/place").buildUpon()
            .appendQueryParameter("coordinate", coordinate)
            .build()
    }

    fun open(place: SavedPlace, context: Context): Boolean {
        val coordinate = "${place.latitude.toBigDecimal().toPlainString()},${place.longitude.toBigDecimal().toPlainString()}"
        return try {
            if (this == GoogleDirections) {
                try {
                    val navigationUri = Uri.parse("google.navigation:q=$coordinate&mode=d")
                    val navigation = Intent(Intent.ACTION_VIEW, navigationUri).setPackage("com.google.android.apps.maps")
                    context.startActivity(navigation)
                    return true
                } catch (_: ActivityNotFoundException) {
                    // Use the web link when the Google Maps app is unavailable.
                }
            }
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri(coordinate)))
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
