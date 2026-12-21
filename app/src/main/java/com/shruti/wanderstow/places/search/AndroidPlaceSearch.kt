package com.shruti.wanderstow.places.search

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.annotation.RequiresApi
import com.shruti.wanderstow.places.SavedPlace
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

internal class AndroidPlaceSearch @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : PlaceSearch {
    override suspend fun search(query: String): List<PlaceSearchResult> {
        if (!Geocoder.isPresent()) throw PlaceSearchUnavailableException()

        val geocoder = Geocoder(context)
        val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(SEARCH_TIMEOUT_MS) { searchAsync(geocoder, query) }
                ?: throw IOException("Place search timed out")
        } else {
            searchBlocking(geocoder, query)
        }
        return addresses.mapNotNull(::toSearchResult).distinct()
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private suspend fun searchAsync(geocoder: Geocoder, query: String): List<Address> =
        suspendCancellableCoroutine { continuation ->
            geocoder.getFromLocationName(query, MAX_RESULTS, object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) {
                    continuation.resume(addresses)
                }

                override fun onError(errorMessage: String?) {
                    continuation.resumeWithException(IOException("Geocoder lookup failed"))
                }
            })
        }

    @Suppress("DEPRECATION")
    private suspend fun searchBlocking(geocoder: Geocoder, query: String): List<Address> =
        withContext(Dispatchers.IO) {
            geocoder.getFromLocationName(query, MAX_RESULTS).orEmpty()
        }

    private fun toSearchResult(address: Address): PlaceSearchResult? {
        if (!address.hasLatitude() || !address.hasLongitude()) return null
        if (address.latitude !in SavedPlace.latitudeRange ||
            address.longitude !in SavedPlace.longitudeRange
        ) return null

        val addressLine = address.getAddressLine(0)?.trim()?.takeIf(String::isNotEmpty)
        val featureName = address.featureName?.trim()?.takeIf { name -> name.any(Char::isLetter) }
        val name = featureName ?: addressLine ?: return null
        return PlaceSearchResult(
            name = name,
            address = addressLine?.takeUnless { it == name },
            latitude = address.latitude,
            longitude = address.longitude,
            countryCode = address.countryCode,
        )
    }

    private companion object {
        const val MAX_RESULTS = 5
        const val SEARCH_TIMEOUT_MS = 10_000L
    }
}
