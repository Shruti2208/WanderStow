package com.shruti.wanderstow.ui.field

import android.os.SystemClock
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.R
import com.shruti.wanderstow.journey.ActiveJourney
import com.shruti.wanderstow.journey.GpsFixStats
import com.shruti.wanderstow.journey.GpsStatus
import com.shruti.wanderstow.ui.field.route.RouteCoordinate
import com.shruti.wanderstow.ui.field.saved.JourneyImportStatus
import com.shruti.wanderstow.ui.field.saved.SavedJourneysUiState
import com.shruti.wanderstow.ui.theme.WanderStowTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FieldRecordingControlsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun presentsGpsStatsAndKeepsPauseResumeAndStopReachable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val active = ActiveJourney(
            id = 1,
            segment = 0,
            elapsedBeforeSegment = 0,
            segmentStart = SystemClock.elapsedRealtime(),
            gps = GpsStatus.Receiving,
            fixStats = GpsFixStats(4f, 642.0),
        )
        var state by mutableStateOf(FieldUiState(status = FieldStatus.Recording, journeyId = active.id, active = active))
        var lastAction = ""
        compose.setContent {
            WanderStowTheme {
                FieldScreen(
                    state = state,
                    savedJourneys = SavedJourneysUiState.Content(emptyList()),
                    importStatus = JourneyImportStatus.Idle,
                    onImportGpx = {},
                    listState = rememberLazyListState(),
                    onOpenJourney = {},
                    locationDenied = false,
                    notificationDenied = false,
                    onStartOrResume = { lastAction = "resume" },
                    onPause = { lastAction = "pause" },
                    onStop = { lastAction = "stop" },
                    onAppSettings = {},
                    onLocationSettings = {},
                )
            }
        }

        fun label(id: Int) = compose.onNodeWithText(context.getString(id))

        label(R.string.field_recording).assertIsDisplayed()
        label(R.string.field_elapsed_label).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.field_accuracy_value, 4f)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.field_altitude_value, 642.0)).assertIsDisplayed()
        label(R.string.field_pause).performClick()
        compose.runOnIdle {
            assertEquals("pause", lastAction)
            state = state.copy(
                status = FieldStatus.Paused,
                active = active.copy(segmentStart = null, elapsedBeforeSegment = 65_000),
            )
        }

        val frozenTime = compose.onNodeWithText(context.getString(R.string.field_elapsed_time, 0, 1, 5))
        label(R.string.field_paused).assertIsDisplayed()
        frozenTime.assertIsDisplayed()
        label(R.string.field_resume).performClick()
        compose.runOnIdle { assertEquals("resume", lastAction) }
        label(R.string.field_stop).performClick()
        compose.runOnIdle {
            assertEquals("stop", lastAction)
            state = state.copy(busy = true)
        }
        frozenTime.assertIsDisplayed()
        label(R.string.field_stop).assertIsNotEnabled()
        label(R.string.field_resume).assertIsNotEnabled()
    }

    @Test
    fun routePreviewIsAboveActionsThatStayAnchoredWhileScrolling() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val state = FieldUiState(
            status = FieldStatus.Paused,
            journeyId = 1,
            route = listOf(listOf(RouteCoordinate(54.46, -3.02))),
        )
        compose.setContent {
            WanderStowTheme {
                FieldScreen(
                    state = state,
                    savedJourneys = SavedJourneysUiState.Content(emptyList()),
                    importStatus = JourneyImportStatus.Idle,
                    onImportGpx = {},
                    listState = rememberLazyListState(),
                    onOpenJourney = {},
                    locationDenied = false,
                    notificationDenied = false,
                    onStartOrResume = {},
                    onPause = {},
                    onStop = {},
                    onAppSettings = {},
                    onLocationSettings = {},
                )
            }
        }

        val route = compose.onNodeWithText(context.getString(R.string.field_route_preview)).assertIsDisplayed()
        val resume = compose.onNodeWithText(context.getString(R.string.field_resume)).assertIsDisplayed()
        val stop = compose.onNodeWithText(context.getString(R.string.field_stop)).assertIsDisplayed()
        val anchoredStop = stop.fetchSemanticsNode().boundsInRoot
        assertTrue(route.fetchSemanticsNode().boundsInRoot.bottom < resume.fetchSemanticsNode().boundsInRoot.top)
        assertTrue(route.fetchSemanticsNode().boundsInRoot.bottom < anchoredStop.top)

        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(1)
        compose.onNodeWithText(context.getString(R.string.field_saved_journeys)).assertIsDisplayed()
        resume.assertIsDisplayed()
        stop.assertIsDisplayed()
        assertEquals(anchoredStop, stop.fetchSemanticsNode().boundsInRoot)
    }

}
