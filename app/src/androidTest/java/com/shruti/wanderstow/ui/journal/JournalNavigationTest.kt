package com.shruti.wanderstow.ui.journal

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.net.Uri
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.MainActivity
import com.shruti.wanderstow.R
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.journal.data.JournalPhotoStore
import com.shruti.wanderstow.journal.data.createPhoto
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.toEntity
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JournalNavigationTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun noteSurvivesRelaunchAndStaysInItsTrip() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val day = LocalDate.of(1900, 7, 15)
        val trip = Trip(UUID.randomUUID(), "Journal fixture", "Grasmere", day, day)
        val archived = trip.copy(id = UUID.randomUUID(), name = "Earlier journal fixture", archivedAt = Instant.EPOCH)
        val note = "Rain cleared for the walk.\nSaw a rainbow over the lake."
        val journalTab = context.getString(R.string.nav_journal)
        val emptyTimeline = context.getString(R.string.journal_empty)
        val saveNote = context.getString(R.string.journal_save_note)

        val database = Room.databaseBuilder(context, WanderStowDatabase::class.java, "wanderstow.db").build()
        try {
            runBlocking {
                database.tripDao().insert(trip.toEntity())
                database.tripDao().insert(archived.toEntity())
            }
            ActivityScenario.launch(MainActivity::class.java).use {
                compose.onNodeWithText(journalTab).performClick()
                openTripFromJournal(trip.name)
                waitForText(emptyTimeline)
                compose.onNodeWithText(context.getString(R.string.journal_add_note)).performClick()
                compose.onNodeWithText(saveNote).assertIsNotEnabled()
                compose.onNode(hasSetTextAction() and hasText(context.getString(R.string.journal_note)))
                    .performTextReplacement(note)
                compose.onNodeWithText(saveNote).performClick()
                waitForText(note)
                compose.onNodeWithText(note).assertIsDisplayed()
            }
            ActivityScenario.launch(MainActivity::class.java).use {
                waitForText(trip.name)
                compose.onNodeWithText(trip.name).performScrollTo().performClick()
                val timeline = context.getString(R.string.journal_timeline_title)
                waitForText(timeline)
                compose.onNodeWithText(timeline).performScrollTo().performClick()
                waitForText(note)
                compose.onNodeWithText(note).assertIsDisplayed()
                compose.onNodeWithText(context.getString(R.string.trip_back_to_overview)).performClick()
                waitForText(timeline)
            }
            ActivityScenario.launch(MainActivity::class.java).use {
                compose.onNodeWithText(journalTab).performClick()
                openTripFromJournal(trip.name)
                waitForText(note)
                compose.onNodeWithText(context.getString(R.string.journal_back_to_trips)).performClick()
                openTripFromJournal(archived.name)
                waitForText(emptyTimeline)
                compose.onNodeWithText(note).assertDoesNotExist()
            }
        } finally {
            try {
                database.openHelper.writableDatabase.execSQL(
                    "DELETE FROM trips WHERE id IN (?, ?)",
                    arrayOf(trip.id.toString(), archived.id.toString()),
                )
            } finally {
                database.close()
            }
        }
    }

    @Test
    fun pickerPhotoAndLocationTagAppearOnTimelineAfterSourceRemoval() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val day = LocalDate.of(1900, 7, 15)
        val trip = Trip(UUID.randomUUID(), "Photo journal fixture", "Grasmere", day, day)
        val source = createPhoto(context.cacheDir, Color.GREEN)
        val pickerRequest = PickVisualMedia().createIntent(context, PickVisualMediaRequest(PickVisualMedia.ImageOnly))
        val filter = IntentFilter(pickerRequest.action).apply {
            pickerRequest.type?.let { addDataType(it) }
        }
        val monitor = instrumentation.addMonitor(
            filter,
            Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(Uri.fromFile(source))),
            true,
        )
        val database = Room.databaseBuilder(context, WanderStowDatabase::class.java, "wanderstow.db").build()
        val journalTab = context.getString(R.string.nav_journal)
        val location = context.getString(R.string.journal_location_tag)
        val photo = context.getString(R.string.journal_photo_description, 1)
        val taggedLocation = context.getString(R.string.journal_tagged_location, "Easedale Tarn")

        try {
            runBlocking { database.tripDao().insert(trip.toEntity()) }
            ActivityScenario.launch(MainActivity::class.java).use {
                compose.onNodeWithText(journalTab).performClick()
                openTripFromJournal(trip.name)
                waitForText(context.getString(R.string.journal_empty))
                compose.onNodeWithText(context.getString(R.string.journal_add_note)).performClick()
                compose.onNode(hasSetTextAction() and hasText(location)).performTextReplacement("Easedale Tarn")
                compose.onNodeWithText(context.getString(R.string.journal_save_note)).assertIsNotEnabled()
                compose.onNodeWithText(context.getString(R.string.journal_add_photo)).performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithContentDescription(photo).fetchSemanticsNodes().size == 1
                }
                check(source.delete())
                compose.onNodeWithText(context.getString(R.string.journal_save_note)).performClick()
                waitForText(taggedLocation)
            }
            ActivityScenario.launch(MainActivity::class.java).use {
                compose.onNodeWithText(journalTab).performClick()
                openTripFromJournal(trip.name)
                waitForText(taggedLocation)
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithContentDescription(photo).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithContentDescription(photo).performScrollTo().assertIsDisplayed()
            }
        } finally {
            instrumentation.removeMonitor(monitor)
            source.delete()
            try {
                val photos = runBlocking {
                    database.journalNoteDao().observeForTrip(trip.id.toString()).first().flatMap { it.photos }
                }
                database.openHelper.writableDatabase.execSQL(
                    "DELETE FROM trips WHERE id = ?", arrayOf(trip.id.toString()),
                )
                val store = JournalPhotoStore(context)
                photos.forEach { store.deleteSaved(UUID.fromString(it.id)) }
            } finally {
                database.close()
            }
        }
    }

    private fun openTripFromJournal(name: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(name))
        compose.onNodeWithText(name).performClick()
    }

    private fun waitForText(text: String) {
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().size == 1
        }
    }
}
