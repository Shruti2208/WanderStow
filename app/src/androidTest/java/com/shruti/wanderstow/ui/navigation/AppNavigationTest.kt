package com.shruti.wanderstow.ui.navigation

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.MainActivity
import com.shruti.wanderstow.R
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.journey.data.JourneyEntity
import com.shruti.wanderstow.journey.data.JourneyWithPoints
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppNavigationTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun mainTabsHaveHeadingsAndSavedJourneyBackReturnsToField() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.databaseBuilder(context, WanderStowDatabase::class.java, "wanderstow.db").build()
        val dao = database.journeyDao()
        val name = "Header check ${UUID.randomUUID().toString().take(8)}"
        val fixtureId = runBlocking {
            dao.insertImportedJourneys(
                listOf(
                    JourneyWithPoints(
                        journey = JourneyEntity(
                            startedAtMillis = 1_000,
                            endedAtMillis = 2_000,
                            imported = true,
                            name = name,
                        ),
                        points = emptyList(),
                    ),
                ),
            )
            dao.observeSavedJourneys().first().single { it.name == name }.id
        }

        try {
            ActivityScenario.launch(MainActivity::class.java).use {
                val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
                val backToField = context.getString(R.string.field_back_to_field)
                val tabs = listOf(
                    R.string.nav_trips,
                    R.string.nav_explore,
                    R.string.nav_journal,
                    R.string.nav_settings,
                    R.string.field_title,
                )
                tabs.forEach { title ->
                    val label = context.getString(title)
                    compose.onNode(hasText(label) and hasClickAction()).performClick().assertIsSelected()
                    compose.onNode(hasText(label) and heading).assertIsDisplayed()
                    compose.onNodeWithText(backToField).assertDoesNotExist()
                }

                compose.onNode(hasScrollAction()).performScrollToNode(hasText(name))
                compose.onNodeWithText(name).performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(context.getString(R.string.field_route_empty)).fetchSemanticsNodes().isNotEmpty()
                }
                compose.onNode(hasText(name) and heading).assertIsDisplayed()
                compose.onNodeWithText(backToField).performClick()
                val field = context.getString(R.string.field_title)
                compose.onNode(hasText(field) and heading).assertIsDisplayed()
                compose.onNode(hasText(field) and hasClickAction()).assertIsSelected()
            }
        } finally {
            runBlocking { dao.deleteSavedJourney(fixtureId) }
            database.close()
        }
    }
}
