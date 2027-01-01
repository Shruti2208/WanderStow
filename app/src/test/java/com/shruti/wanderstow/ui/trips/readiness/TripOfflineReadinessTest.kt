package com.shruti.wanderstow.ui.trips.readiness

import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.maps.OfflineMapState
import com.shruti.wanderstow.maps.TripMapKey
import com.shruti.wanderstow.maps.TripMapRegion
import com.shruti.wanderstow.offline.data.PreparedPlaces
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.weather.DailyForecast
import com.shruti.wanderstow.weather.data.CachedForecast
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripOfflineReadinessTest {
    private val now = Instant.parse("2027-07-16T12:00:00Z")
    private val date = LocalDate.of(2027, 7, 17)
    private val trip = Trip(UUID(0, 1), "Lakes weekend", "Rydal", date, date.plusDays(1))
    private val forecast = CachedForecast(
        trip.destination, trip.destination, now,
        listOf(DailyForecast(date, 20.0, 10.0, null), DailyForecast(date.plusDays(1), 19.0, 12.0, null)),
    )
    private val pack = PreparedPlaces(trip.destination, now, emptyList(), 54.45, -2.98)
    private val lakeside = SavedPlace(UUID(0, 2), trip.id, "Lakeside", 54.46, -3.02)
    private val map = OfflineMapState(OfflineMapStatus.Ready, TripMapRegion.around(54.45, -2.98))
    private val windermere = SavedPlace(UUID(0, 3), trip.id, "Windermere", 54.38, -2.91)

    @Test
    fun readyRequiresAllComponentsAndACompletedMapForTheTrip() {
        val readiness = tripOfflineReadiness(trip, forecast, pack, listOf(lakeside), now, map)

        assertTrue(readiness.isReady(OfflineMapStatus.Ready))
        assertFalse(readiness.isReady(OfflineMapStatus.Paused))
        assertFalse(readiness.isReady(OfflineMapStatus.NotSaved))
    }

    @Test
    fun tripMapCoverageUsesTheDownloadedRegionAndDestinationChangesGetANewKey() {
        val outsidePlace = tripOfflineReadiness(trip, forecast, pack, listOf(lakeside, windermere), now, map)
        assertEquals(MapCoverage.Inside, outsidePlace.destinationCoverage)
        assertEquals(1, outsidePlace.savedPlacesOutsideMap)
        assertFalse(outsidePlace.isReady(OfflineMapStatus.Ready))

        val changed = trip.copy(destination = "Keswick")
        val keswick = checkNotNull(TripMapRegion.around(54.60, -3.14))
        assertFalse(TripMapKey(trip) == TripMapKey(changed))
        assertFalse(TripMapKey(trip) == TripMapKey(trip.copy(id = UUID(0, 9))))
        assertTrue(keswick.contains(54.61, -3.13))
        assertFalse(keswick.contains(lakeside.latitude, lakeside.longitude))
    }

    @Test
    fun olderPacksAndDestinationEditsDoNotInferCoverageFromPins() {
        val oldPack = pack.copy(destinationLatitude = null, destinationLongitude = null)
        val older = tripOfflineReadiness(trip, forecast, oldPack, listOf(lakeside), now)
        val edited = tripOfflineReadiness(trip.copy(destination = "Windermere"), forecast, pack, listOf(lakeside), now)
        val grasmere = tripOfflineReadiness(trip.copy(destination = "Grasmere"), null, null, emptyList(), now)

        assertEquals(MapCoverage.Unknown, older.destinationCoverage)
        assertEquals(MapCoverage.Unknown, edited.destinationCoverage)
        assertEquals(Readiness.Stale, edited.places)
        assertEquals(MapCoverage.Unknown, grasmere.destinationCoverage)
        assertFalse(older.isReady(OfflineMapStatus.Ready))
    }

    @Test
    fun staleOrPartialWeatherAndUnavailablePinsKeepPreparationIncomplete() {
        val extended = tripOfflineReadiness(trip.copy(endDate = date.plusDays(2)), forecast, pack, emptyList(), now)
        val stale = tripOfflineReadiness(trip, forecast, pack, emptyList(), now.plusSeconds(6 * 3600))
        val unreadablePins = tripOfflineReadiness(trip, forecast, pack, null, now)

        assertEquals(Readiness.Partial, extended.weather)
        assertEquals(Readiness.Stale, stale.weather)
        assertFalse(extended.isReady(OfflineMapStatus.Ready))
        assertFalse(stale.isReady(OfflineMapStatus.Ready))
        assertFalse(unreadablePins.isReady(OfflineMapStatus.Ready))
    }
}
