package com.shruti.wanderstow.ui.trips.overview.offline

import android.net.Uri
import android.text.format.Formatter
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.GrasmereRegion
import com.shruti.wanderstow.maps.OfflineMapStatus
import com.shruti.wanderstow.offline.TripPreparationState
import com.shruti.wanderstow.offline.TripPreparationStatus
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
    fun tripDownloadOffersCancelResumeAndOpeningTheSavedMap() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val map = mutableStateOf(OfflineMapStatus.NotSaved)
        val preparation = mutableStateOf(TripPreparationState())
        var opened = false
        compose.setContent {
            WanderStowTheme {
                CompositionLocalProvider(LocalInspectionMode provides true) {
                    Column {
                        TripMapPreview(map.value, onOpen = { opened = true })
                        TripDownloadAction(
                            preparation.value, map.value, usesGrasmereMap = true,
                            onDownload = {
                                map.value = OfflineMapStatus.Downloading
                                preparation.value = TripPreparationState(TripPreparationStatus.DownloadingMap)
                            },
                            onCancel = {
                                map.value = OfflineMapStatus.Paused
                                preparation.value = TripPreparationState(TripPreparationStatus.Cancelled)
                            },
                        )
                    }
                }
            }
        }

        val mapLimit = context.getString(
            R.string.trip_pack_map_limit,
            Formatter.formatShortFileSize(context, GrasmereRegion.MAX_BYTES),
        )
        compose.onNodeWithText(mapLimit).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.trip_open_offline_map)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.trip_pack_prepare)).performClick()
        compose.onNodeWithText(context.getString(R.string.explore_offline_downloading)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(android.R.string.cancel)).performClick()
        compose.onNodeWithText(context.getString(R.string.trip_pack_cancelled)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.trip_pack_resume)).performClick()

        compose.runOnIdle {
            map.value = OfflineMapStatus.Ready
            preparation.value = TripPreparationState(TripPreparationStatus.Complete, true, true)
        }
        compose.onNodeWithText(mapLimit).assertDoesNotExist()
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
