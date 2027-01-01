package com.shruti.wanderstow.ui.explore

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.R
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.maps.OfflineMapRepository
import com.shruti.wanderstow.places.amenity.AmenityDiscovery
import com.shruti.wanderstow.places.amenity.AmenityType
import com.shruti.wanderstow.places.amenity.NearbyAmenity
import com.shruti.wanderstow.places.data.SavedPlaceRepositoryImpl
import com.shruti.wanderstow.places.search.PlaceSearch
import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.TripRepositoryImpl
import com.shruti.wanderstow.ui.theme.WanderStowTheme
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExploreSearchTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun savesNameSearchAndNearbyAmenitiesToTheChosenActiveTrip() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        val store = ViewModelStore()
        val activeTrip = Trip(
            id = UUID.randomUUID(),
            name = "Lake District trip",
            destination = "Cumbria",
            startDate = LocalDate.of(2026, 7, 17),
            endDate = LocalDate.of(2026, 7, 19),
        )
        val otherTrip = activeTrip.copy(id = UUID.randomUUID(), name = "Other active trip")
        val archivedTrip = activeTrip.copy(
            id = UUID.randomUUID(),
            name = "Archived trip",
            archivedAt = Instant.parse("2026-07-20T12:00:00Z"),
        )
        val result = PlaceSearchResult("Grasmere", "Grasmere, Cumbria, UK", 54.46051, -3.02217)
        val search = object : PlaceSearch {
            override suspend fun search(query: String): List<PlaceSearchResult> {
                assertTrue(query in setOf("Grasmere, Cumbria", activeTrip.destination))
                return listOf(result)
            }
        }
        val campsite = NearbyAmenity(AmenityType.Campsite, "Meadow campsite", 54.466, -3.020, 850f)
        val toilets = NearbyAmenity(AmenityType.Toilets, null, 54.461, -3.022, 30f)
        val discovery = object : AmenityDiscovery {
            override suspend fun findNear(destination: PlaceSearchResult): List<NearbyAmenity> {
                assertEquals(result, destination)
                return listOf(toilets, campsite)
            }
        }
        val trips = TripRepositoryImpl(database.tripDao())
        val savedPlaces = SavedPlaceRepositoryImpl(database.savedPlaceDao())

        try {
            runBlocking {
                trips.createTrip(activeTrip)
                trips.createTrip(otherTrip)
                trips.createTrip(archivedTrip)
            }
            val factory = viewModelFactory {
                initializer {
                    ExploreViewModel(
                        search, trips, savedPlaces, SavedStateHandle(mapOf("mapFilter" to MapPlaceFilter.Other)), discovery,
                        OfflineMapRepository(context.applicationContext, search),
                    )
                }
            }
            val viewModel = compose.runOnIdle {
                ViewModelProvider.create(store, factory)[ExploreViewModel::class]
            }
            assertEquals(MapPlaceFilter.All, viewModel.mapFilter.value)
            compose.setContent { WanderStowTheme { ExploreRoute(viewModel) } }

            compose.onNodeWithText(context.getString(R.string.explore_by_name)).performClick()
            val field = hasSetTextAction() and hasText(context.getString(R.string.explore_search_label))
            compose.onNode(field).performTextReplacement("  Grasmere, Cumbria  ")
            compose.onNodeWithText(context.getString(R.string.explore_search_action)).performClick()
            compose.onNodeWithText(checkNotNull(result.address)).assertIsDisplayed()
            compose.onNodeWithContentDescription(
                context.getString(R.string.explore_add_named_place, result.name),
            ).performClick()

            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(activeTrip.name).fetchSemanticsNodes().size == 1
            }
            compose.onNodeWithText(archivedTrip.name).assertDoesNotExist()
            compose.onNodeWithText(activeTrip.name).performClick()
            val confirmation = context.getString(R.string.explore_saved_to_trip, activeTrip.name)
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(confirmation).fetchSemanticsNodes().size == 1
            }
            compose.onNodeWithText(confirmation).assertIsDisplayed()

            runBlocking {
                val place = savedPlaces.observePlacesForTrip(activeTrip.id).first().single()
                assertEquals(result.name, place.name)
                assertEquals(result.latitude, place.latitude, 0.0)
                assertEquals(result.longitude, place.longitude, 0.0)
                assertTrue(savedPlaces.observePlacesForTrip(otherTrip.id).first().isEmpty())
            }

            compose.onNodeWithText(context.getString(R.string.amenity_nearby)).performClick()
            compose.onNodeWithText(context.getString(R.string.amenity_choose_trip)).performClick()
            compose.onNodeWithText(activeTrip.name).performClick()
            compose.onNodeWithText(context.getString(R.string.amenity_find)).performClick()
            compose.onNodeWithText(context.getString(R.string.amenity_filter_facilities)).performScrollTo().performClick()
            compose.onNodeWithText(checkNotNull(campsite.name)).assertDoesNotExist()
            val label = context.getString(R.string.amenity_toilets)
            compose.onNodeWithContentDescription(context.getString(R.string.explore_add_named_place, label))
                .performScrollTo().performClick()
            compose.waitUntil(5_000) {
                compose.onAllNodesWithText(confirmation).fetchSemanticsNodes().size == 1
            }

            runBlocking {
                val saved = savedPlaces.observePlacesForTrip(activeTrip.id).first().single { it.amenityType != null }
                assertEquals(AmenityType.Toilets, saved.amenityType)
                assertEquals(label, saved.name)
                assertEquals(toilets.latitude, saved.latitude, 0.0)
                assertEquals(toilets.longitude, saved.longitude, 0.0)
                assertTrue(savedPlaces.observePlacesForTrip(otherTrip.id).first().isEmpty())
            }
        } finally {
            compose.runOnIdle { store.clear() }
            database.close()
        }
    }
}
