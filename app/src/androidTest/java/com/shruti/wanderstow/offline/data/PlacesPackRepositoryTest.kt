package com.shruti.wanderstow.offline.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.places.amenity.AmenityDiscovery
import com.shruti.wanderstow.places.amenity.AmenityType
import com.shruti.wanderstow.places.amenity.NearbyAmenity
import com.shruti.wanderstow.places.search.PlaceSearch
import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.toEntity
import java.io.IOException
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlacesPackRepositoryTest {
    @Test
    fun failedDownloadKeepsLastSnapshotAndRetryReplacesIt() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        try {
            val date = LocalDate.of(2027, 7, 17)
            val trip = Trip(UUID.randomUUID(), "Lake District", "Grasmere", date, date)
            db.tripDao().insert(trip.toEntity())
            val destination = PlaceSearchResult("Grasmere", null, 54.46, -3.02)
            val campsite = NearbyAmenity(AmenityType.Campsite, "Rydal Hall", 54.45, -2.98, 3_200f)
            var next: Result<List<NearbyAmenity>> = Result.success(listOf(campsite))
            val search = object : PlaceSearch {
                override suspend fun search(query: String): List<PlaceSearchResult> {
                    assertEquals(trip.destination, query)
                    return listOf(destination)
                }
            }
            val discovery = object : AmenityDiscovery {
                override suspend fun findNear(destination: PlaceSearchResult) = next.getOrThrow()
            }
            val repository = PlacesPackRepository(db.placesPackDao(), search, discovery)

            assertTrue(repository.refresh(trip))
            val original = checkNotNull(repository.observe(trip.id).first())
            assertEquals(listOf(campsite), original.amenities)
            assertEquals(destination.latitude, original.destinationLatitude)
            assertEquals(destination.longitude, original.destinationLongitude)

            next = Result.failure(IOException("Unavailable"))
            assertTrue(runCatching { repository.refresh(trip) }.exceptionOrNull() is IOException)
            assertEquals(original, repository.observe(trip.id).first())

            next = Result.success(emptyList())
            assertTrue(repository.refresh(trip))
            assertTrue(checkNotNull(repository.observe(trip.id).first()).amenities.isEmpty())
        } finally {
            db.close()
        }
    }
}
