package com.shruti.wanderstow.ui.trips

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.MainActivity
import com.shruti.wanderstow.R
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.toEntity
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdaptiveTripsNavigationTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun selectingATripKeepsTheListOnlyWhenTheWindowFitsBothPanes() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.databaseBuilder(context, WanderStowDatabase::class.java, "wanderstow.db").build()
        val date = LocalDate.of(2040, 5, 17)
        val first = Trip(UUID.randomUUID(), "Adaptive Lake Walk", "Grasmere", date, date)
        val second = Trip(UUID.randomUUID(), "Adaptive Hill Walk", "Keswick", date.plusDays(1), date.plusDays(1))

        try {
            runBlocking {
                db.tripDao().insert(first.toEntity())
                db.tripDao().insert(second.toEntity())
            }
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                val list = hasScrollToKeyAction()
                val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
                val placeholder = context.getString(R.string.trips_select_trip)
                val back = context.getString(R.string.trip_back_to_trips)
                compose.waitUntil(5_000) { compose.onAllNodes(list).fetchSemanticsNodes().size == 1 }
                var isTwoPane = false
                scenario.onActivity { activity ->
                    val density = activity.resources.displayMetrics.density
                    val window = activity.window.decorView
                    isTwoPane = window.width / density >= 720 && window.height / density >= 480
                }
                if (isTwoPane) compose.onNodeWithText(placeholder).assertIsDisplayed()
                else compose.onNodeWithText(placeholder).assertDoesNotExist()
                val firstRow = compose.onNode(hasClickAction() and hasText(first.name))
                val firstHeading = heading and hasText(first.name)
                val firstTitle = compose.onNode(firstHeading)
                compose.onNode(list).performScrollToKey(first.id.toString())
                firstRow.performClick()
                compose.waitUntil(5_000) { compose.onAllNodes(firstHeading).fetchSemanticsNodes().size == 1 }
                firstTitle.assertIsDisplayed()

                if (isTwoPane) {
                    firstRow.assertIsDisplayed().assertIsSelected()
                    assertTrue(firstRow.getUnclippedBoundsInRoot().right < firstTitle.getUnclippedBoundsInRoot().left)
                    val earlyTraversalGroup = SemanticsMatcher.expectValue(SemanticsProperties.IsTraversalGroup, true) and
                        SemanticsMatcher.expectValue(SemanticsProperties.TraversalIndex, -1f)
                    compose.onNode(firstHeading and hasAnyAncestor(earlyTraversalGroup)).assertIsDisplayed()
                    compose.onNode(list).performScrollToKey(second.id.toString())
                    val secondRow = compose.onNode(hasClickAction() and hasText(second.name))
                    secondRow.performClick()
                    secondRow.assertIsSelected()
                    val secondHeading = heading and hasText(second.name)
                    compose.waitUntil(5_000) { compose.onAllNodes(secondHeading).fetchSemanticsNodes().size == 1 }
                    compose.onNode(secondHeading).assertIsDisplayed()
                    compose.onNodeWithContentDescription(back).performClick()
                    compose.onNodeWithText(placeholder).assertIsDisplayed()
                } else {
                    firstRow.assertDoesNotExist()
                    compose.onNodeWithContentDescription(back).performClick()
                    compose.onNode(list).performScrollToKey(first.id.toString())
                    firstRow.assertIsDisplayed()
                }
            }
        } finally {
            for (trip in listOf(first, second)) {
                db.openHelper.writableDatabase.execSQL("DELETE FROM trips WHERE id = ?", arrayOf(trip.id.toString()))
            }
            db.close()
        }
    }
}
