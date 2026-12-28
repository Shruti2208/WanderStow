package com.shruti.wanderstow.ui.trips.overview

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.MainActivity
import com.shruti.wanderstow.R
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.itinerary.data.local.toEntity
import com.shruti.wanderstow.offline.data.local.PlacesPackEntity
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.packing.data.local.toEntity
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.places.data.local.toEntity
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.toEntity
import com.shruti.wanderstow.weather.data.local.ForecastEntity
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripOverviewNavigationTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun opensTripOverviewWithCachedWeatherAndRefreshesPackingProgress() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val date = LocalDate.of(1900, 7, 15)
        val trip = Trip(UUID.randomUUID(), "Overview fixture", "Grasmere", date, date.plusDays(1))
        val itinerary = ItineraryItem(
            UUID.randomUUID(), trip.id, date, "Riverside walk", 0,
            notes = List(30) { "Check the riverside trail conditions." }.joinToString("\n"),
        )
        val secondDay = ItineraryItem(UUID.randomUUID(), trip.id, date.plusDays(1), "Hill walk", 0)
        val packing = PackingListItem(UUID.randomUUID(), trip.id, "Headlamp")
        val place = SavedPlace(UUID.randomUUID(), trip.id, "Grasmere village", 54.46051, -3.02217)
        val outsidePlace = SavedPlace(UUID.randomUUID(), trip.id, "Windermere pier", 54.38, -2.91)
        val database = Room.databaseBuilder(context, WanderStowDatabase::class.java, "wanderstow.db").build()
        val back = context.getString(R.string.trip_back_to_overview)
        val coverageNotice = context.resources.getQuantityString(R.plurals.trip_summary_places_outside, 1, 1)

        try {
            runBlocking {
                database.tripDao().insert(trip.toEntity())
                database.itineraryItemDao().insert(itinerary.toEntity())
                database.itineraryItemDao().insert(secondDay.toEntity())
                database.packingListItemDao().insert(packing.toEntity())
                database.savedPlaceDao().insert(place.toEntity())
                database.savedPlaceDao().insert(outsidePlace.toEntity())
                database.placesPackDao().replace(
                    PlacesPackEntity(trip.id.toString(), trip.destination, Instant.now().toEpochMilli()),
                    emptyList(),
                )
                database.forecastDao().replace(
                    trip.id.toString(),
                    listOf(ForecastEntity(
                        tripId = trip.id.toString(),
                        epochDay = date.toEpochDay(),
                        destination = trip.destination,
                        resolvedPlace = "Grasmere, Cumbria",
                        updatedAtMillis = 1_700_000_000_000,
                        highCelsius = 18.5,
                        lowCelsius = 10.0,
                        precipitationChance = 40,
                    )),
                )
            }

            ActivityScenario.launch(MainActivity::class.java).use {
                compose.waitUntil(5_000) {
                    compose.onAllNodes(hasScrollToKeyAction()).fetchSemanticsNodes().size == 1
                }
                compose.onNode(hasScrollToKeyAction()).performScrollToKey(trip.id.toString())
                compose.onNode(hasClickAction() and hasText(trip.name))
                    .performSemanticsAction(SemanticsActions.OnClick)
                val initialProgress = context.getString(R.string.trip_overview_packed_count, 0, 1)
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(initialProgress).fetchSemanticsNodes().size == 1
                }
                val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
                compose.onNode(hasText(trip.name) and heading).assertIsDisplayed()
                compose.onNode(hasText(trip.destination) and !hasClickAction()).assertIsDisplayed()
                compose.onNodeWithText(coverageNotice).performScrollTo().assertIsDisplayed()
                compose.onNodeWithText(itinerary.title).performScrollTo().assertIsDisplayed()
                compose.onNodeWithText(place.name).performScrollTo().assertIsDisplayed()

                compose.onNodeWithText(context.getString(R.string.trip_itinerary)).performScrollTo().performClick()
                compose.onNodeWithText(itinerary.title).assertIsDisplayed()
                compose.onNodeWithText(back).performClick()
                compose.onNodeWithText(secondDay.title).performScrollTo().performClick()
                compose.onNodeWithText(secondDay.title).assertIsDisplayed()
                compose.onNodeWithText(back).performClick()
                compose.onNodeWithText(context.getString(R.string.saved_places_title)).performScrollTo().performClick()
                compose.onNodeWithText(back).performClick()

                compose.onNodeWithText(context.getString(R.string.packing_list_title)).performScrollTo().performClick()
                val packAction = context.getString(R.string.packing_mark_packed, packing.name)
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithContentDescription(packAction).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithContentDescription(packAction).performClick()
                val unpackAction = context.getString(R.string.packing_mark_not_packed, packing.name)
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithContentDescription(unpackAction).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithText(back).performClick()
                val updatedProgress = context.getString(R.string.trip_overview_packed_count, 1, 1)
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(updatedProgress).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithText(updatedProgress).performScrollTo().assertIsDisplayed()
            }

            ActivityScenario.launch(MainActivity::class.java).use {
                compose.waitUntil(5_000) {
                    compose.onAllNodes(hasScrollToKeyAction()).fetchSemanticsNodes().size == 1
                }
                compose.onNode(hasScrollToKeyAction()).performScrollToKey(trip.id.toString())
                compose.onNode(hasClickAction() and hasText(trip.name))
                    .performSemanticsAction(SemanticsActions.OnClick)
                val temperature = context.getString(R.string.trip_weather_temperatures, 18.5, 10.0)
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(temperature).fetchSemanticsNodes().size == 1
                }
                val weather = hasText(context.getString(R.string.trip_weather)) and
                    hasText(context.getString(R.string.trip_status_stale))
                val places = hasText(context.getString(R.string.trip_places)) and
                    hasText(context.getString(R.string.trip_status_ready))
                compose.onNode(weather).performScrollTo().assertIsDisplayed()
                compose.onNode(places).performScrollTo().assertIsDisplayed()
                compose.onNodeWithText(temperature).performScrollTo().assertIsDisplayed()
                compose.onNodeWithText(context.getString(R.string.trip_weather_stale))
                    .performScrollTo().assertIsDisplayed()
            }
        } finally {
            try {
                database.runInTransaction {
                    val sql = database.openHelper.writableDatabase
                    val id = arrayOf(trip.id.toString())
                    sql.execSQL("DELETE FROM itinerary_items WHERE trip_id = ?", id)
                    sql.execSQL("DELETE FROM packing_list_items WHERE trip_id = ?", id)
                    sql.execSQL("DELETE FROM saved_places WHERE trip_id = ?", id)
                    sql.execSQL("DELETE FROM trips WHERE id = ?", id)
                }
            } finally {
                database.close()
            }
        }
    }
}
