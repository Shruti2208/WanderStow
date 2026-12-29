package com.shruti.wanderstow.ui.trips

import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.R
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.cover.TripCover
import com.shruti.wanderstow.trips.cover.TripCoverCredit
import com.shruti.wanderstow.ui.theme.WanderStowTheme
import com.shruti.wanderstow.ui.trips.list.TripCardStateHolder
import com.shruti.wanderstow.ui.trips.readiness.MapCoverage
import com.shruti.wanderstow.ui.trips.readiness.Readiness
import com.shruti.wanderstow.ui.trips.readiness.TripOfflineReadinessUiState
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun activeAndArchivedTripsAppearInSeparateSelectableLists() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val date = LocalDate.of(2027, 7, 17)
        val active = Trip(UUID.randomUUID(), "Summer weekend", "Wales", date, date.plusDays(2))
        val archived = active.copy(
            id = UUID.randomUUID(),
            name = "Previous weekend",
            archivedAt = Instant.parse("2027-07-20T12:00:00Z"),
        )
        var openedTrip: UUID? = null
        var editedTrip: UUID? = null
        compose.setContent {
            WanderStowTheme {
                TripsScreen(
                    state = TripsUiState.Content(listOf(active), listOf(archived)),
                    onCreateTrip = {},
                    onEditTrip = { editedTrip = it },
                    onOpenOverview = { openedTrip = it },
                    mapStatus = OfflineMapStatus.Ready,
                    cards = TripCardStateHolder(
                        loadCover = { null },
                        observeItinerary = { flowOf(Result.success(emptyList())) },
                        observeReadiness = {
                            flowOf(TripOfflineReadinessUiState(
                                Readiness.Ready, Readiness.Ready, MapCoverage.Outside, savedPlacesOutsideMap = 1,
                            ))
                        },
                    ),
                )
            }
        }
        val activeTab = compose.onNodeWithText(context.getString(R.string.trips_active))
        val archivedTab = compose.onNodeWithText(context.getString(R.string.trips_archived))
        val activeCard = compose.onNodeWithText(active.name)

        activeTab.assertIsSelected()
        compose.onNodeWithText(active.name).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.trip_summary_incomplete)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.trip_summary_destination_outside)).assertIsDisplayed()
        compose.onNodeWithText(context.resources.getQuantityString(R.plurals.trip_summary_places_outside, 1, 1))
            .assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.trip_summary_ready)).assertDoesNotExist()
        compose.onNodeWithText(archived.name).assertDoesNotExist()

        archivedTab.performClick().assertIsSelected()
        compose.onNodeWithText(archived.name).assertIsDisplayed()
        compose.onNodeWithText(active.name).assertDoesNotExist()

        activeTab.performClick().assertIsSelected()
        activeCard.assertHasClickAction()
        compose.onNodeWithText(context.getString(R.string.trip_overview_title)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.trip_itinerary)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.packing_list_title)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.saved_places_title)).assertDoesNotExist()
        compose.onNodeWithContentDescription(context.getString(R.string.trips_actions_for_trip, active.name))
            .performClick()
        compose.onNodeWithText(context.getString(R.string.edit_trip_title)).performClick()
        compose.runOnIdle {
            assertEquals(active.id, editedTrip)
            assertEquals(null, openedTrip)
        }
        compose.onNodeWithText(context.resources.getQuantityString(R.plurals.trips_duration_days, 3, 3))
            .assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.trips_view_trip), useUnmergedTree = true)
            .performTouchInput { click() }
        compose.runOnIdle { assertEquals(active.id, openedTrip) }
    }

    @Test
    fun upcomingTripLeadsTheActiveListWithItsSavedPlans() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val date = LocalDate.of(2027, 7, 17)
        val trip = Trip(UUID.randomUUID(), "Lake District weekend", "Grasmere", date, date.plusDays(2))
        val past = trip.copy(id = UUID.randomUUID(), name = "Past trip", startDate = date.minusDays(7))
        val plan = ItineraryItem(UUID.randomUUID(), trip.id, date, "Arrive at Grasmere", position = 0)
        var openedTrip: UUID? = null
        compose.setContent {
            WanderStowTheme {
                TripsScreen(
                    state = TripsUiState.Content(listOf(past, trip), emptyList(), nextTrip = trip),
                    onCreateTrip = {},
                    onEditTrip = {},
                    onOpenOverview = { openedTrip = it },
                    mapStatus = OfflineMapStatus.Ready,
                    cards = TripCardStateHolder(
                        loadCover = { null },
                        observeReadiness = { flowOf(TripOfflineReadinessUiState()) },
                        observeItinerary = { id ->
                            assertEquals(trip.id, id)
                            flowOf(Result.success(listOf(plan)))
                        },
                    ),
                )
            }
        }

        val headline = compose.onNodeWithText(context.getString(R.string.trips_next_escape))
        headline.assertIsDisplayed()
        compose.onNodeWithText(plan.title, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(trip.name).performClick()
        compose.runOnIdle { assertEquals(trip.id, openedTrip) }

        compose.onNodeWithText(context.getString(R.string.trips_archived)).performClick()
        headline.assertDoesNotExist()
        compose.onNodeWithText(plan.title, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun loadsActiveCoverByDestinationAndShowsItsCredit() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val date = LocalDate.of(2027, 7, 17)
        val trip = Trip(UUID.randomUUID(), "Summer weekend", "Wales", date, date)
        val cover = TripCover(
            Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888),
            TripCoverCredit(
                "Welsh landscape", "Example photographer", "https://www.flickr.com/photos/example/123/",
                "CC BY 4.0", "https://creativecommons.org/licenses/by/4.0/",
            ),
        )
        var openedUrl: String? = null
        val uriHandler = object : UriHandler {
            override fun openUri(uri: String) {
                openedUrl = uri
            }
        }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                WanderStowTheme {
                    TripsScreen(
                        state = TripsUiState.Content(listOf(trip), emptyList()),
                        onCreateTrip = {},
                        onEditTrip = {},
                        onOpenOverview = {},
                        mapStatus = OfflineMapStatus.NotSaved,
                        cards = TripCardStateHolder(
                            loadCover = { destination ->
                                assertEquals(trip.destination, destination)
                                cover
                            },
                            observeItinerary = { flowOf(Result.success(emptyList())) },
                            observeReadiness = { flowOf(TripOfflineReadinessUiState()) },
                        ),
                    )
                }
            }
        }

        compose.onNodeWithContentDescription(context.getString(R.string.trips_cover_photo, trip.destination))
            .assertIsDisplayed()
        compose.onNodeWithText(context.resources.getQuantityString(R.plurals.trips_duration_days, 1, 1))
            .assertIsDisplayed()
        val photoCredit = compose.onNodeWithText(context.getString(R.string.trips_photo_credit))
        photoCredit.assertDoesNotExist()
        compose.onNodeWithContentDescription(context.getString(R.string.trips_actions_for_trip, trip.name))
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        photoCredit.performClick()
        compose.onNodeWithText(context.getString(R.string.trips_photo_creator, cover.credit.creator)).assertIsDisplayed()
        compose.onNodeWithText(cover.credit.licence).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.trips_photo_source)).performClick()
        compose.runOnIdle { assertEquals(cover.credit.sourceUrl, openedUrl) }
    }

    @Test
    fun distantCardStartsLoadingWhenScrolledIntoView() {
        val date = LocalDate.of(2027, 7, 17)
        val trips = List(20) { index ->
            Trip(UUID.randomUUID(), "Trip $index", "Destination $index", date, date)
        }
        val loadedCovers = mutableSetOf<String>()
        val cards = TripCardStateHolder(
            loadCover = { destination ->
                loadedCovers += destination
                null
            },
            observeReadiness = { flowOf(TripOfflineReadinessUiState()) },
            observeItinerary = { error("Trips without a timeline should not load itinerary") },
        )
        compose.setContent {
            WanderStowTheme {
                TripsScreen(TripsUiState.Content(trips, emptyList()), {}, {}, {}, OfflineMapStatus.NotSaved, cards)
            }
        }

        compose.runOnIdle { assertFalse(trips.last().destination in loadedCovers) }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(trips.lastIndex)
        compose.runOnIdle { assertTrue(trips.last().destination in loadedCovers) }
    }
}
