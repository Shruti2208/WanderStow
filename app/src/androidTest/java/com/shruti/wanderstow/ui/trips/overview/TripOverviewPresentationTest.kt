package com.shruti.wanderstow.ui.trips.overview

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.R
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.cover.TripCover
import com.shruti.wanderstow.trips.cover.TripCoverCredit
import com.shruti.wanderstow.ui.theme.WanderStowTheme
import com.shruti.wanderstow.ui.trips.overview.offline.TripOfflineReadinessSection
import com.shruti.wanderstow.ui.trips.readiness.MapCoverage
import com.shruti.wanderstow.ui.trips.readiness.Readiness
import com.shruti.wanderstow.ui.trips.readiness.TripOfflineReadinessUiState
import java.time.LocalDate
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TripOverviewPresentationTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun headerShowsPhotoCreditAndKeepsTripDetailsWithoutACover() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val date = LocalDate.of(2027, 7, 17)
        val trip = Trip(UUID.randomUUID(), "Lakes weekend", "Grasmere", date, date)
        val photo = TripCover(
            Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888),
            TripCoverCredit(
                "Grasmere landscape", "Test photographer", "https://www.flickr.com/photos/example/123/",
                "CC BY 4.0", "https://creativecommons.org/licenses/by/4.0/",
            ),
        )
        var cover by mutableStateOf<TripCover?>(photo)
        compose.setContent {
            WanderStowTheme(darkTheme = true) { TripDestinationHeader(trip, cover, onBack = {}, onEdit = {}) }
        }
        val image = compose.onNodeWithContentDescription(context.getString(R.string.trips_cover_photo, trip.destination))
        image.assertIsDisplayed()
        compose.onNodeWithText(trip.name).assertIsDisplayed()
        compose.onNodeWithText(trip.destination).assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.trips_actions_for_trip, trip.name)).performClick()
        compose.onNodeWithText(context.getString(R.string.trips_photo_credit)).performClick()
        compose.onNodeWithText(context.getString(R.string.trips_photo_creator, photo.credit.creator)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(android.R.string.ok)).performClick()
        compose.runOnIdle { cover = null }
        image.assertDoesNotExist()
        compose.onNodeWithText(trip.name).assertIsDisplayed()
        compose.onNodeWithText(trip.destination).assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.trip_back_to_trips)).assertIsDisplayed()
    }

    @Test
    fun timelineGroupsPlansAndUsesTheCalendarDayNumber() {
        val date = LocalDate.of(2027, 7, 17)
        val trip = Trip(UUID.randomUUID(), "Lakes weekend", "Grasmere", date, date.plusDays(4))
        val first = ItineraryItem(UUID.randomUUID(), trip.id, date, "Arrive in Grasmere", 0)
        val second = first.copy(id = UUID.randomUUID(), title = "Set up camp", position = 1)
        val third = first.copy(id = UUID.randomUUID(), date = date.plusDays(2), title = "Helvellyn loop")
        var opened: LocalDate? = null
        compose.setContent {
            WanderStowTheme {
                Column { TripOverviewItinerary(trip, listOf(first, second, third), onOpen = { opened = it }) }
            }
        }

        compose.onNodeWithText("Arrive in Grasmere · Set up camp").assertIsDisplayed()
        compose.onNodeWithText("Day 3", substring = true).assertIsDisplayed()
        compose.onNodeWithText(third.title).performClick()
        compose.runOnIdle { assertEquals(third.date, opened) }
    }

    @Test
    fun offlineReadinessSeparatesMapCoverageFromWeatherPlacesAndPacking() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val date = LocalDate.of(2027, 7, 17)
        val trip = Trip(UUID.randomUUID(), "Lakes weekend", "Grasmere", date, date)
        val gear = PackingListItem(UUID.randomUUID(), trip.id, "Tent")
        val readiness = TripOfflineReadinessUiState(
            weather = Readiness.Stale,
            places = Readiness.Ready,
            destinationCoverage = MapCoverage.Inside,
            savedPlacesOutsideMap = 0,
        )
        var state by mutableStateOf(
            TripOverviewUiState.Content(trip, emptyList(), listOf(gear), emptyList(), offlineReadiness = readiness),
        )
        var mapStatus by mutableStateOf(OfflineMapStatus.Downloading)
        compose.setContent {
            WanderStowTheme { TripOfflineReadinessSection(state, mapStatus) }
        }
        fun row(title: Int, status: Int) = compose.onNode(
            hasText(context.getString(title)) and hasText(context.getString(status)),
        )

        row(R.string.trip_maps, R.string.trip_map_status_downloading).assertIsDisplayed()
        row(R.string.trip_places, R.string.trip_status_ready).assertIsDisplayed()
        row(R.string.trip_weather, R.string.trip_status_stale).assertIsDisplayed()
        row(R.string.trip_checklist, R.string.trip_checklist_not_packed).assertIsDisplayed()

        compose.runOnIdle {
            mapStatus = OfflineMapStatus.Ready
            state = state.copy(offlineReadiness = readiness.copy(savedPlacesOutsideMap = 1))
        }
        row(R.string.trip_maps, R.string.trip_map_status_partial_coverage).assertIsDisplayed()
        compose.onNodeWithText(context.resources.getQuantityString(R.plurals.trip_summary_places_outside, 1, 1))
            .assertIsDisplayed()

        compose.runOnIdle {
            state = state.copy(
                packing = listOf(gear.copy(isPacked = true)),
                offlineReadiness = readiness,
            )
        }
        row(R.string.trip_maps, R.string.trip_status_ready).assertIsDisplayed()
        row(R.string.trip_checklist, R.string.trip_checklist_packed).assertIsDisplayed()
    }

}
