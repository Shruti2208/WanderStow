package com.shruti.wanderstow.ui.trips.reminder

import android.Manifest
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.MainActivity
import com.shruti.wanderstow.R
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.toEntity
import com.shruti.wanderstow.trips.reminder.TripReminderNotifications
import com.shruti.wanderstow.trips.reminder.TripReminderScheduler
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripReminderNavigationTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun allowNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
                context.packageName, Manifest.permission.POST_NOTIFICATIONS,
            )
        }
    }

    @Test
    fun reminderPersistsAcrossRelaunchAndCanBeRemoved() {
        val trip = fixture("Reminder settings fixture")
        val set = context.getString(R.string.trip_reminder_set)
        val change = context.getString(R.string.trip_reminder_change)
        val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

        withTrips(trip) { scheduler ->
            ActivityScenario.launch(MainActivity::class.java).use {
                openTrip(trip)
                waitForText(set)
                compose.onNodeWithText(set).performScrollTo().performClick()
                compose.onNodeWithText(context.getString(R.string.trip_reminder_save)).performClick()
                waitForText(change)
                runBlocking { withTimeout(5_000) { scheduler.observe(trip.id).first { it != null } } }
            }

            ActivityScenario.launch(MainActivity::class.java).use {
                openTrip(trip)
                waitForText(change)
                compose.onNode(hasText(trip.name) and heading).assertIsDisplayed()
                compose.onNodeWithText(context.getString(R.string.trip_reminder_remove)).performScrollTo().performClick()
                waitForText(set)
                assertNull(runBlocking { scheduler.observe(trip.id).first() })
            }
        }
    }

    @Test
    fun eachNotificationOpensItsOwnTripAndArchivedTripsAreSilenced() {
        val first = fixture("First reminder fixture")
        val second = fixture("Second reminder fixture")
        val archived = fixture("Archived reminder fixture").copy(archivedAt = Instant.now())
        val manager = context.getSystemService(NotificationManager::class.java)
        val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

        withTrips(first, second, archived) { scheduler ->
            ActivityScenario.launch(MainActivity::class.java).use {
                runBlocking {
                    val at = Instant.now().plusSeconds(5)
                    listOf(first, second, archived).forEach { scheduler.schedule(it.id, at) }
                }
                compose.waitUntil(20_000) {
                    setOf(first.id.toString(), second.id.toString()).all { id ->
                        manager.activeNotifications.any { notification -> notification.tag == id }
                    }
                }
                runBlocking { withTimeout(15_000) { scheduler.observe(archived.id).first { it == null } } }
                assertNull(manager.activeNotifications.firstOrNull { it.tag == archived.id.toString() })

                for (trip in listOf(second, first)) {
                    val reminder = manager.activeNotifications.single { it.tag == trip.id.toString() }
                    reminder.notification.contentIntent.send()
                    compose.waitUntil(5_000) {
                        compose.onAllNodes(hasText(trip.name) and heading).fetchSemanticsNodes().size == 1
                    }
                    compose.onNodeWithContentDescription(context.getString(R.string.trip_back_to_trips))
                        .assertIsDisplayed()
                    compose.onNode(hasText(trip.name) and heading).assertIsDisplayed()
                }
            }
        }
    }

    private fun openTrip(trip: Trip) {
        waitForText(trip.name)
        compose.onNodeWithText(trip.name).performScrollTo().performClick()
    }

    private fun waitForText(text: String) {
        compose.waitUntil(5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun fixture(name: String): Trip {
        val day = LocalDate.now().plusDays(3)
        return Trip(UUID.randomUUID(), name, "Grasmere", day, day.plusDays(1))
    }

    private fun withTrips(vararg trips: Trip, test: (TripReminderScheduler) -> Unit) {
        val database = Room.databaseBuilder(context, WanderStowDatabase::class.java, "wanderstow.db").build()
        val scheduler = TripReminderScheduler(context, TripReminderNotifications(context))
        try {
            runBlocking { trips.forEach { database.tripDao().insert(it.toEntity()) } }
            test(scheduler)
        } finally {
            try {
                runBlocking {
                    trips.forEach { trip ->
                        scheduler.cancel(trip.id)
                        database.openHelper.writableDatabase.execSQL(
                            "DELETE FROM trips WHERE id = ?", arrayOf(trip.id.toString()),
                        )
                    }
                }
            } finally {
                database.close()
            }
        }
    }
}
