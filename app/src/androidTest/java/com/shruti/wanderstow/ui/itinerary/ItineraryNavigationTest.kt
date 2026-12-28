package com.shruti.wanderstow.ui.itinerary

import android.text.format.DateFormat
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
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
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.MainActivity
import com.shruti.wanderstow.R
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.itinerary.data.local.toEntity
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.toEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ItineraryNavigationTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun activeTripCanReorderAddEditAndDeleteItineraryItems() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val trip = Trip(
            id = UUID.randomUUID(),
            name = "Itinerary fixture",
            destination = "Grasmere",
            startDate = LocalDate.of(1900, 7, 17),
            endDate = LocalDate.of(1900, 7, 18),
        )
        val first = ItineraryItem(
            id = UUID.randomUUID(),
            tripId = trip.id,
            date = trip.startDate,
            title = "Set up camp",
            position = 0,
            notes = "Collect the campsite key",
        )
        val second = first.copy(id = UUID.randomUUID(), title = "Riverside walk", position = 1, notes = null)
        val third = first.copy(id = UUID.randomUUID(), date = trip.endDate, title = "Helvellyn loop", notes = null)
        val dateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
            .withLocale(context.resources.configuration.locales[0])
        val itinerarySection = context.getString(R.string.trip_itinerary)
        val backToOverview = context.getString(R.string.trip_back_to_overview)
        val database = Room.databaseBuilder(context, WanderStowDatabase::class.java, "wanderstow.db").build()
        try {
            runBlocking {
                database.tripDao().insert(trip.toEntity())
                for (item in listOf(third, second, first)) {
                    database.itineraryItemDao().insert(item.toEntity())
                }
            }
            ActivityScenario.launch(MainActivity::class.java).use {
                compose.waitUntil(5_000) {
                    compose.onAllNodes(hasScrollToKeyAction()).fetchSemanticsNodes().size == 1
                }
                compose.onNode(hasScrollToKeyAction()).performScrollToKey(trip.id.toString())
                compose.onNode(hasClickAction() and hasText(trip.name))
                    .performSemanticsAction(SemanticsActions.OnClick)
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithContentDescription(context.getString(R.string.trip_back_to_trips))
                        .fetchSemanticsNodes().size == 1 &&
                        compose.onAllNodesWithText(itinerarySection).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithText(itinerarySection).performScrollTo().performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(third.title).fetchSemanticsNodes().size == 1
                }

                fun topOf(text: String) = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top

                val expectedOrder = listOf(
                    dateFormat.format(trip.startDate), first.title, second.title,
                    dateFormat.format(trip.endDate), third.title,
                )
                assertTrue(expectedOrder.map(::topOf).zipWithNext().all { (above, below) -> above < below })
                compose.onNodeWithText(checkNotNull(first.notes)).assertIsDisplayed()

                compose.onNodeWithContentDescription(context.getString(R.string.itinerary_move_up, first.title))
                    .assertIsNotEnabled()
                compose.onNodeWithContentDescription(context.getString(R.string.itinerary_move_down, second.title))
                    .assertIsNotEnabled()
                compose.onNodeWithContentDescription(context.getString(R.string.itinerary_move_down, first.title))
                    .performClick()
                compose.waitUntil(5_000) { topOf(second.title) < topOf(first.title) }
                assertEquals(
                    listOf(second.copy(position = 0).toEntity(), first.copy(position = 1).toEntity(), third.toEntity()),
                    runBlocking { database.itineraryItemDao().observeItemsForTrip(trip.id.toString()).first() },
                )
                compose.onNodeWithText(backToOverview).performClick()
                compose.onNodeWithText(itinerarySection).performScrollTo().performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(first.title).fetchSemanticsNodes().size == 1
                }
                assertTrue(topOf(second.title) < topOf(first.title))
                compose.onNodeWithContentDescription(context.getString(R.string.itinerary_move_up, first.title))
                    .performClick()
                compose.waitUntil(5_000) { topOf(first.title) < topOf(second.title) }

                compose.onNodeWithText(context.getString(R.string.itinerary_item_add)).performClick()
                val save = context.getString(R.string.itinerary_item_save)
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(save).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithText(save).performClick()
                compose.onNodeWithText(context.getString(R.string.itinerary_item_title_required)).assertIsDisplayed()
                compose.onNodeWithText(context.getString(R.string.itinerary_item_date_required)).assertIsDisplayed()

                val title = "Pick up supplies"
                val notes = "Bring the shopping list"
                compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.itinerary_item_title)))
                    .performTextInput(title)
                compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.itinerary_item_notes)))
                    .performTextInput(notes)
                compose.onNodeWithText(context.getString(R.string.itinerary_item_date)).performClick()

                val locale = context.resources.configuration.locales[0]
                val datePattern = DateFormat.getBestDateTimePattern(locale, "yMMMMEEEEd")
                val pickerFormat = DateTimeFormatter.ofPattern(datePattern, locale)
                val outsideDate = pickerFormat.format(trip.endDate.plusDays(1))
                val lastTripDay = pickerFormat.format(trip.endDate)
                compose.onNodeWithText(outsideDate, substring = true).assertIsNotEnabled()
                compose.onNodeWithText(lastTripDay, substring = true).performClick()
                compose.onNodeWithText(context.getString(R.string.create_trip_use_date)).performClick()
                compose.onNodeWithText(save).performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(title).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithText(notes).assertIsDisplayed()
                val saved = runBlocking {
                    database.itineraryItemDao().observeItemsForTrip(trip.id.toString()).first().single {
                        it.title == title
                    }
                }
                assertEquals(trip.endDate.toEpochDay(), saved.dateEpochDay)
                assertEquals(notes, saved.notes)

                compose.onNodeWithText(first.title).performClick()
                val titleField = hasSetTextAction() and hasText(context.getString(R.string.itinerary_item_title))
                val notesField = hasSetTextAction() and hasText(context.getString(R.string.itinerary_item_notes))
                compose.waitUntil(5_000) {
                    compose.onAllNodes(hasSetTextAction() and hasText(first.title)).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithText(context.getString(R.string.itinerary_item_edit_title)).assertIsDisplayed()
                compose.onNode(hasSetTextAction() and hasText(checkNotNull(first.notes))).assertIsDisplayed()
                val mediumDate = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
                val dateLabel = context.getString(R.string.itinerary_item_date)
                val savedDateLabel = context.getString(R.string.create_trip_date_value, dateLabel, mediumDate.format(first.date))
                compose.onNodeWithText(savedDateLabel).assertIsDisplayed()

                val saveChanges = context.getString(R.string.edit_trip_save)
                compose.onNode(titleField).performTextReplacement(" ")
                compose.onNodeWithText(saveChanges).performClick()
                compose.onNodeWithText(context.getString(R.string.itinerary_item_title_required)).assertIsDisplayed()

                val newTitle = "Set up camp after the walk"
                val newNotes = "Meet at the campsite"
                compose.onNode(titleField).performTextReplacement(newTitle)
                compose.onNode(notesField).performTextReplacement(newNotes)
                compose.onNodeWithText(savedDateLabel).performClick()
                compose.onNodeWithText(outsideDate, substring = true).assertIsNotEnabled()
                compose.onNodeWithText(lastTripDay, substring = true).performClick()
                compose.onNodeWithText(context.getString(R.string.create_trip_use_date)).performClick()
                compose.onNodeWithText(saveChanges).performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(newTitle).fetchSemanticsNodes().size == 1
                }
                assertTrue(topOf(title) < topOf(newTitle))
                val edited = runBlocking { database.itineraryItemDao().findForTrip(trip.id.toString(), first.id.toString()) }
                assertEquals(
                    first.copy(title = newTitle, date = trip.endDate, position = 2, notes = newNotes).toEntity(),
                    edited,
                )
                compose.onNodeWithText(newTitle).performClick()
                val deleteAction = context.getString(R.string.itinerary_item_delete)
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(deleteAction).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithText(deleteAction).performClick()
                compose.onNodeWithText(context.getString(R.string.itinerary_item_delete_question)).assertIsDisplayed()
                compose.onNodeWithText(context.getString(R.string.itinerary_item_keep)).performClick()
                compose.onNodeWithText(context.getString(R.string.itinerary_item_edit_title)).assertIsDisplayed()
                assertEquals(
                    edited,
                    runBlocking { database.itineraryItemDao().findForTrip(trip.id.toString(), first.id.toString()) },
                )

                compose.onNodeWithText(deleteAction).performClick()
                compose.onNodeWithText(context.getString(R.string.itinerary_item_delete_confirm)).performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(title).fetchSemanticsNodes().size == 1 &&
                        compose.onAllNodesWithText(newTitle).fetchSemanticsNodes().isEmpty()
                }
                assertNull(
                    runBlocking { database.itineraryItemDao().findForTrip(trip.id.toString(), first.id.toString()) },
                )
                compose.onNodeWithText(backToOverview).performClick()
                compose.onNodeWithText(itinerarySection).performScrollTo().assertIsDisplayed()
                compose.onNodeWithContentDescription(context.getString(R.string.trip_back_to_trips))
                    .performScrollTo().performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodes(hasScrollToKeyAction()).fetchSemanticsNodes().size == 1
                }
                compose.onNode(hasScrollToKeyAction()).performScrollToKey(trip.id.toString())
                compose.onNodeWithContentDescription(context.getString(R.string.trips_actions_for_trip, trip.name))
                    .performScrollTo().performClick()
                compose.onNodeWithText(context.getString(R.string.edit_trip_title)).performClick()
                compose.onNodeWithText(context.getString(R.string.edit_trip_title)).assertIsDisplayed()
            }
        } finally {
            try {
                database.runInTransaction {
                    val sql = database.openHelper.writableDatabase
                    sql.execSQL("DELETE FROM itinerary_items WHERE trip_id = ?", arrayOf(trip.id.toString()))
                    sql.execSQL("DELETE FROM trips WHERE id = ?", arrayOf(trip.id.toString()))
                }
            } finally {
                database.close()
            }
        }
    }
}
