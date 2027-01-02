package com.shruti.wanderstow.ui.places

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.MainActivity
import com.shruti.wanderstow.R
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.places.data.local.toEntity
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.toEntity
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SavedPlacesNavigationTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun activeTripCanEditAndDeleteSavedPlacesAndOpenPinPicker() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val trip = Trip(
            id = UUID.randomUUID(),
            name = "Saved places fixture",
            destination = "Grasmere",
            startDate = LocalDate.of(1900, 7, 15),
            endDate = LocalDate.of(1900, 7, 16),
        )
        val emptyTrip = trip.copy(id = UUID.randomUUID(), name = "Empty places fixture", startDate = trip.endDate)
        val place = SavedPlace(UUID.randomUUID(), trip.id, "Grasmere village", latitude = 54.46051, longitude = -3.02217)
        val otherPlace = place.copy(id = UUID.randomUUID(), name = "Old trailhead")
        val section = context.getString(R.string.saved_places_title)
        val back = context.getString(R.string.trip_back_to_overview)
        val backToTrips = context.getString(R.string.trip_back_to_trips)
        val database = Room.databaseBuilder(context, WanderStowDatabase::class.java, "wanderstow.db").build()

        try {
            runBlocking {
                database.tripDao().insert(trip.toEntity())
                database.tripDao().insert(emptyTrip.toEntity())
                database.savedPlaceDao().insert(place.toEntity())
                database.savedPlaceDao().insert(otherPlace.toEntity())
            }

            ActivityScenario.launch(MainActivity::class.java).use {
                openSavedPlaces(trip, section)
                val placeRow = hasText(place.name) and
                    hasText(context.getString(R.string.saved_place_latitude, place.latitude)) and
                    hasText(context.getString(R.string.saved_place_longitude, place.longitude))
                compose.waitUntil(5_000) { compose.onAllNodes(placeRow).fetchSemanticsNodes().size == 1 }
                compose.onNode(placeRow).assertIsDisplayed()
                val nameField = hasSetTextAction() and hasText(context.getString(R.string.saved_place_name))
                val latitudeField = hasSetTextAction() and hasText(context.getString(R.string.saved_place_latitude_label))
                val longitudeField = hasSetTextAction() and hasText(context.getString(R.string.saved_place_longitude_label))
                compose.onNode(placeRow).performSemanticsAction(SemanticsActions.OnClick)
                compose.waitUntil(5_000) {
                    compose.onAllNodes(nameField and hasText(place.name)).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithText(context.getString(R.string.saved_place_edit_title)).assertIsDisplayed()
                compose.onNode(latitudeField and hasText(place.latitude.toString())).assertIsDisplayed()
                compose.onNode(longitudeField and hasText(place.longitude.toString())).assertIsDisplayed()

                val saveChanges = context.getString(R.string.edit_trip_save)
                compose.onNode(latitudeField).performTextReplacement("91")
                compose.onNodeWithText(saveChanges).performScrollTo().performClick()
                compose.onNodeWithText(context.getString(R.string.saved_place_latitude_invalid))
                    .performScrollTo().assertIsDisplayed()
                val edited = place.copy(name = "Grasmere meeting point", latitude = 54.45012, longitude = -3.01432)
                compose.onNode(nameField).performScrollTo().performTextReplacement(edited.name)
                compose.onNode(latitudeField).performScrollTo().performTextReplacement(edited.latitude.toString())
                compose.onNode(longitudeField).performScrollTo().performTextReplacement(edited.longitude.toString())
                compose.onNodeWithText(saveChanges).performScrollTo().performClick()
                val editedRow = hasText(edited.name) and
                    hasText(context.getString(R.string.saved_place_latitude, edited.latitude)) and
                    hasText(context.getString(R.string.saved_place_longitude, edited.longitude))
                compose.waitUntil(5_000) { compose.onAllNodes(editedRow).fetchSemanticsNodes().size == 1 }
                assertEquals(edited.toEntity(), runBlocking {
                    database.savedPlaceDao().findForTrip(trip.id.toString(), place.id.toString())
                })

                compose.onNode(hasClickAction() and hasText(otherPlace.name))
                    .performSemanticsAction(SemanticsActions.OnClick)
                val delete = context.getString(R.string.saved_place_delete)
                compose.waitUntil(5_000) { compose.onAllNodesWithText(delete).fetchSemanticsNodes().size == 1 }
                compose.onNodeWithText(delete).performScrollTo().performClick()
                compose.onNodeWithText(context.getString(R.string.saved_place_delete_question)).assertIsDisplayed()
                compose.onNodeWithText(context.getString(R.string.saved_place_keep)).performClick()
                assertEquals(otherPlace.toEntity(), runBlocking {
                    database.savedPlaceDao().findForTrip(trip.id.toString(), otherPlace.id.toString())
                })
                compose.onNodeWithText(delete).performScrollTo().performClick()
                compose.onNodeWithText(context.getString(R.string.saved_place_delete_confirm)).performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodes(editedRow).fetchSemanticsNodes().size == 1 &&
                        compose.onAllNodesWithText(otherPlace.name).fetchSemanticsNodes().isEmpty()
                }
                assertNull(runBlocking {
                    database.savedPlaceDao().findForTrip(trip.id.toString(), otherPlace.id.toString())
                })
                compose.onNodeWithText(back).performClick()

                compose.onNodeWithContentDescription(backToTrips).performScrollTo().performClick()

                openSavedPlaces(emptyTrip, section)
                val emptyMessage = context.getString(R.string.saved_places_empty)
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(emptyMessage).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithText(emptyMessage).assertIsDisplayed()
                compose.onNodeWithText(edited.name).assertDoesNotExist()

                val addPlace = context.getString(R.string.saved_place_add)
                compose.onNodeWithText(addPlace).performClick()
                compose.onNodeWithText(context.getString(R.string.trip_back_to_saved_places)).performClick()
                compose.onNodeWithText(emptyMessage).assertIsDisplayed()
                compose.onNodeWithText(addPlace).performClick()
                val searchField = hasSetTextAction() and hasText(context.getString(R.string.explore_search_label))
                val dropPin = context.getString(R.string.saved_place_drop_pin)
                compose.onNode(searchField).assertIsDisplayed()
                compose.onNodeWithText(dropPin).performClick()
                compose.onNodeWithText(dropPin).assertIsDisplayed()
                compose.onNode(searchField).assertDoesNotExist()
                compose.onNodeWithText(context.getString(R.string.saved_place_back_to_search)).performClick()
                compose.onNode(searchField).assertIsDisplayed()
                compose.onNodeWithText(context.getString(R.string.trip_back_to_saved_places)).performClick()
                compose.onNodeWithText(emptyMessage).assertIsDisplayed()
                compose.onNodeWithText(back).performClick()
                val overviewTitle = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading) and
                    hasText(emptyTrip.name)
                compose.waitUntil(5_000) {
                    compose.onAllNodes(overviewTitle).fetchSemanticsNodes().size == 1
                }
                compose.onNode(overviewTitle).performScrollTo().assertIsDisplayed()
            }
        } finally {
            try {
                database.runInTransaction {
                    val sql = database.openHelper.writableDatabase
                    sql.execSQL(
                        "DELETE FROM saved_places WHERE trip_id IN (?, ?)",
                        arrayOf(trip.id.toString(), emptyTrip.id.toString()),
                    )
                    sql.execSQL(
                        "DELETE FROM trips WHERE id IN (?, ?)",
                        arrayOf(trip.id.toString(), emptyTrip.id.toString()),
                    )
                }
            } finally {
                database.close()
            }
        }
    }

    private fun openSavedPlaces(trip: Trip, section: String) {
        val list = hasScrollToKeyAction()
        compose.waitUntil(5_000) { compose.onAllNodes(list).fetchSemanticsNodes().size == 1 }
        compose.onNode(list).performScrollToKey(trip.id.toString())
        compose.onNode(hasClickAction() and hasText(trip.name))
            .performSemanticsAction(SemanticsActions.OnClick)
        val savedPlaces = hasClickAction() and hasText(section)
        compose.waitUntil(5_000) { compose.onAllNodes(savedPlaces).fetchSemanticsNodes().size == 1 }
        compose.onNode(savedPlaces).performScrollTo().performClick()
    }
}
