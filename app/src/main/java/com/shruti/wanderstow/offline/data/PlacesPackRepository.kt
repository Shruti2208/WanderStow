package com.shruti.wanderstow.offline.data

import com.shruti.wanderstow.offline.data.local.DownloadedAmenityEntity
import com.shruti.wanderstow.offline.data.local.PlacesPackDao
import com.shruti.wanderstow.offline.data.local.PlacesPackEntity
import com.shruti.wanderstow.places.amenity.AmenityDiscovery
import com.shruti.wanderstow.places.amenity.NearbyAmenity
import com.shruti.wanderstow.places.search.PlaceSearch
import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.trips.Trip
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class PlacesPackRepository @Inject constructor(
    private val placesPacks: PlacesPackDao,
    private val placeSearch: PlaceSearch,
    private val amenityDiscovery: AmenityDiscovery,
) {
    fun observe(tripId: UUID): Flow<PreparedPlaces?> = placesPacks.observe(tripId.toString()).map { saved ->
        saved?.let { snapshot ->
            PreparedPlaces(
                destination = snapshot.pack.destination,
                preparedAt = Instant.ofEpochMilli(snapshot.pack.preparedAtMillis),
                destinationLatitude = snapshot.pack.destinationLatitude,
                destinationLongitude = snapshot.pack.destinationLongitude,
                amenities = snapshot.amenities.sortedBy { it.position }.map { amenity ->
                    NearbyAmenity(
                        amenity.type, amenity.name, amenity.latitude, amenity.longitude, amenity.distanceMeters,
                    )
                },
            )
        }
    }

    suspend fun refresh(trip: Trip, onDestinationResolved: (PlaceSearchResult) -> Unit = {}): Boolean {
        val destination = placeSearch.search(trip.destination).firstOrNull() ?: return false
        onDestinationResolved(destination)
        val amenities = amenityDiscovery.findForTripPack(destination)
        currentCoroutineContext().ensureActive()
        val tripId = trip.id.toString()
        placesPacks.replace(
            PlacesPackEntity(
                tripId, trip.destination, Instant.now().toEpochMilli(), destination.latitude, destination.longitude,
            ),
            amenities.mapIndexed { index, amenity ->
                DownloadedAmenityEntity(
                    tripId, index, amenity.type, amenity.name, amenity.latitude, amenity.longitude, amenity.distanceMeters,
                )
            },
        )
        return true
    }
}

internal data class PreparedPlaces(
    val destination: String,
    val preparedAt: Instant,
    val amenities: List<NearbyAmenity>,
    val destinationLatitude: Double? = null,
    val destinationLongitude: Double? = null,
)
