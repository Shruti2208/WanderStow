package com.shruti.wanderstow.ui.explore.map

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.maps.TripMapRegion
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.places.amenity.AmenityType
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.ui.explore.ExploreUiState
import com.shruti.wanderstow.ui.explore.MapPlaceFilter
import com.shruti.wanderstow.ui.places.label
import com.shruti.wanderstow.ui.theme.WanderStowTheme
import java.time.LocalDate
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ExploreMapPresentationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun bannerOpensDownloadControlsAndSwitchesBetweenSavedAndFullMap() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var status by mutableStateOf(OfflineMapStatus.NotSaved)
        var downloads = 0
        val date = LocalDate.of(2027, 7, 17)
        val trip = Trip(UUID.randomUUID(), "Keswick trip", "Keswick", date, date)
        compose.setContent {
            WanderStowTheme {
                ExploreMapContent(
                    state = ExploreUiState(activeTrips = listOf(trip)),
                    mapPlaces = ExploreMapPlacesUiState(trip.id),
                    mapRegion = TripMapRegion.around(54.60, -3.14),
                    onSelectTrip = {},
                    filter = MapPlaceFilter.All,
                    onSelectFilter = {},
                    offlineMapStatus = status,
                    onDownloadMap = { downloads++ },
                    onPauseDownload = {},
                )
            }
        }

        compose.onNodeWithText(context.getString(R.string.explore_offline_region_available)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.explore_offline_map)).performClick()
        compose.onNodeWithText(context.getString(R.string.explore_offline_download)).performClick()
        compose.runOnIdle {
            assertEquals(1, downloads)
            status = OfflineMapStatus.Ready
        }
        compose.onNodeWithText(context.getString(R.string.explore_offline_open)).performClick()
        compose.onNodeWithText(context.getString(R.string.explore_offline_region_viewing)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.explore_offline_show_all)).performClick()
        compose.onNodeWithText(context.getString(R.string.explore_offline_region_saved)).assertIsDisplayed()
    }

    @Test
    fun mapFilterChipsSelectTheMatchingPinCategories() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val date = LocalDate.of(2027, 7, 17)
        val trip = Trip(UUID.randomUUID(), "Grasmere trip", "Grasmere", date, date)
        val place = SavedPlace(UUID.randomUUID(), trip.id, "Saved pin", 54.46, -3.02)
        var filter by mutableStateOf(MapPlaceFilter.All)
        var type by mutableStateOf<AmenityType?>(null)
        compose.setContent {
            WanderStowTheme {
                ExploreMapContent(
                    state = ExploreUiState(activeTrips = listOf(trip)),
                    mapPlaces = ExploreMapPlacesUiState(trip.id, listOf(place.copy(amenityType = type))),
                    onSelectTrip = {},
                    filter = filter,
                    onSelectFilter = { filter = it },
                    offlineMapStatus = OfflineMapStatus.Ready,
                    onDownloadMap = {},
                    onPauseDownload = {},
                )
            }
        }

        val empty = compose.onNodeWithText(context.getString(R.string.explore_map_filter_empty))
        val all = compose.onNodeWithText(context.getString(R.string.amenity_filter_all))
        all.assertIsSelected()
        empty.assertDoesNotExist()

        val categories = listOf(
            R.string.amenity_filter_campsites to listOf(AmenityType.Campsite),
            R.string.amenity_parking to listOf(AmenityType.Parking),
            R.string.amenity_filter_facilities to listOf(AmenityType.Toilets, AmenityType.DrinkingWater, AmenityType.Shower),
        )
        categories.forEach { (label, matches) ->
            compose.runOnIdle { type = null }
            val chip = compose.onNodeWithText(context.getString(label))
            chip.assertIsNotSelected().performClick().assertIsSelected()
            all.assertIsNotSelected()
            empty.assertIsDisplayed()

            matches.forEach { matchingType ->
                compose.runOnIdle { type = matchingType }
                empty.assertDoesNotExist()
            }
        }

        compose.runOnIdle { type = null }
        all.performClick().assertIsSelected()
        empty.assertDoesNotExist()
    }

    @Test
    fun selectedPlaceShowsOfflineCoverageAndKeepsMapActionsAvailable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val campsite = SavedPlace(UUID.randomUUID(), UUID.randomUUID(), "Meadow campsite", 54.46, -3.02, AmenityType.Campsite)
        var selected by mutableStateOf(campsite)
        var status by mutableStateOf(OfflineMapStatus.Ready)
        var opened: SavedPlace? = null
        var visible by mutableStateOf(true)
        compose.setContent {
            WanderStowTheme {
                if (visible) {
                    ExploreSelectedPlaceCard(
                        place = selected,
                        mapStatus = status,
                        region = TripMapRegion.legacyGrasmere,
                        onOpenMaps = { opened = selected },
                        onDismiss = { visible = false },
                    )
                }
            }
        }

        val badge = compose.onNodeWithText(context.getString(R.string.explore_place_offline))
        compose.onNodeWithText(campsite.name).assertIsDisplayed()
        compose.onNodeWithText(context.getString(AmenityType.Campsite.label)).assertIsDisplayed()
        badge.assertIsDisplayed()
        compose.runOnIdle { selected = campsite.copy(latitude = 52.0) }
        badge.assertDoesNotExist()
        compose.runOnIdle {
            selected = campsite
            status = OfflineMapStatus.Downloading
        }
        badge.assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.saved_place_open_maps)).performClick()
        compose.runOnIdle { assertEquals(campsite, opened) }
        compose.onNodeWithContentDescription(context.getString(R.string.explore_place_dismiss)).performClick()
        compose.onNodeWithText(campsite.name).assertDoesNotExist()
    }
}
