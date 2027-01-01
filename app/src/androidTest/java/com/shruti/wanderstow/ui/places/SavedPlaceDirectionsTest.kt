package com.shruti.wanderstow.ui.places

import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.R
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.ui.theme.WanderStowTheme
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SavedPlaceDirectionsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun savedPlaceCanRetryWithWebDirectionsWhenGoogleMapsIsUnavailable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val place = SavedPlace(UUID(0, 1), UUID(0, 2), "Riverside meet-up", 54.46051, -3.02217)
        val attempts = mutableListOf<Intent>()
        var browserAvailable = false
        compose.setContent {
            WanderStowTheme {
                val context = LocalContext.current
                val mapsContext = remember(context) {
                    object : ContextWrapper(context) {
                        override fun startActivity(intent: Intent) {
                            attempts += intent
                            if (intent.`package` != null || !browserAvailable) throw ActivityNotFoundException()
                        }
                    }
                }
                CompositionLocalProvider(LocalContext provides mapsContext) {
                    SavedPlacesScreen(
                        SavedPlacesUiState.Content(listOf(place)),
                        onBack = {},
                        onAddPlace = {},
                        onEditPlace = { error("Directions should not open the place editor") },
                    )
                }
            }
        }

        val action = compose.onNodeWithContentDescription(
            context.getString(R.string.saved_place_get_named_directions, place.name),
        )
        val error = compose.onNodeWithText(context.getString(R.string.saved_place_open_maps_failed))
        compose.onNodeWithText(context.getString(R.string.saved_place_offline_directions_note)).assertIsDisplayed()
        action.performClick()
        error.assertIsDisplayed()

        compose.runOnIdle {
            assertEquals(listOf("com.google.android.apps.maps", null), attempts.map { it.`package` })
            attempts.clear()
            browserAvailable = true
        }
        action.performClick()
        error.assertDoesNotExist()
        compose.runOnIdle {
            val (app, web) = attempts
            assertEquals(listOf("com.google.android.apps.maps", null), attempts.map { it.`package` })
            assertEquals(Intent.ACTION_VIEW, web.action)
            assertEquals(Intent.ACTION_VIEW, app.action)
            assertEquals("google.navigation:q=54.46051,-3.02217&mode=d", app.dataString)
            assertEquals(
                "https://www.google.com/maps/dir/?api=1&destination=54.46051%2C-3.02217",
                web.dataString,
            )
        }
    }
}
