package com.shruti.wanderstow.ui.trips.overview

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.ui.places.SavedPlaceMapDialog
import com.shruti.wanderstow.ui.theme.WanderStowTheme
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineTripMapActionsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun mapReadinessOffersDownloadPauseResumeAndOpen() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val status = mutableStateOf(OfflineMapStatus.NotSaved)
        var opened = false
        compose.setContent {
            WanderStowTheme {
                Column {
                    TripOfflineMapReadiness(
                        status = status.value,
                        onDownload = { status.value = OfflineMapStatus.Downloading },
                        onPause = { status.value = OfflineMapStatus.Paused },
                        onOpen = { opened = true },
                    )
                }
            }
        }

        compose.onNodeWithText(context.getString(R.string.trip_download_offline_map)).performClick()
        compose.onNodeWithText(context.getString(R.string.explore_offline_downloading)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.explore_offline_pause)).performClick()
        compose.onNodeWithText(context.getString(R.string.explore_offline_paused)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.explore_offline_resume)).performClick()

        compose.runOnIdle { status.value = OfflineMapStatus.Ready }
        compose.onNodeWithText(context.getString(R.string.explore_offline_ready)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.trip_open_offline_map)).performClick()
        compose.runOnIdle { assertTrue(opened) }
    }

    @Test
    fun bothExternalMapsReceiveTheSavedCoordinates() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val place = SavedPlace(UUID(0, 1), UUID(0, 2), "Riverside meet-up", 54.46051, -3.02217)
        val opened = mutableListOf<Uri>()
        val handler = object : UriHandler {
            override fun openUri(uri: String) {
                opened += Uri.parse(uri)
            }
        }
        compose.setContent {
            WanderStowTheme {
                CompositionLocalProvider(LocalUriHandler provides handler) {
                    SavedPlaceMapDialog(place, onDismiss = {})
                }
            }
        }

        compose.onNodeWithText(context.getString(R.string.saved_place_open_google_maps)).performClick()
        compose.onNodeWithText(context.getString(R.string.saved_place_open_apple_maps)).performClick()
        compose.runOnIdle {
            val (google, apple) = opened
            assertEquals("www.google.com", google.host)
            assertEquals("/maps/search/", google.path)
            assertEquals("1", google.getQueryParameter("api"))
            assertEquals("54.46051,-3.02217", google.getQueryParameter("query"))
            assertEquals("maps.apple.com", apple.host)
            assertEquals("/place", apple.path)
            assertEquals("54.46051,-3.02217", apple.getQueryParameter("coordinate"))
        }
    }
}
