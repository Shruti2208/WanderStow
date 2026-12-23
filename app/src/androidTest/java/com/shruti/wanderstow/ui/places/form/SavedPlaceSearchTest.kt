package com.shruti.wanderstow.ui.places.form

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.R
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.places.data.SavedPlaceRepositoryImpl
import com.shruti.wanderstow.places.search.PlaceSearch
import com.shruti.wanderstow.places.search.PlaceSearchResult
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.toEntity
import com.shruti.wanderstow.ui.theme.WanderStowTheme
import com.shruti.wanderstow.ui.trips.TRIP_ID_ARGUMENT
import java.io.IOException
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SavedPlaceSearchTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun offersManualEntryAfterSearchFailsAndSavesTheSelectedResultToTheCurrentTrip() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, WanderStowDatabase::class.java).build()
        val store = ViewModelStore()
        val date = LocalDate.of(2026, 7, 17)
        val trip = Trip(UUID.randomUUID(), "Lake District trip", "Cumbria", date, date)
        val otherTrip = trip.copy(id = UUID.randomUUID(), name = "Other trip")
        val result = PlaceSearchResult("Grasmere", "Grasmere, Cumbria, UK", 54.46051, -3.02217)
        val otherResult = PlaceSearchResult("Grasmere", "Grasmere, New Zealand", -46.39, 168.35)
        val search = object : PlaceSearch {
            private var attempts = 0

            override suspend fun search(query: String): List<PlaceSearchResult> {
                assertEquals("Grasmere", query)
                if (attempts++ == 0) throw IOException("Offline")
                return listOf(otherResult, result)
            }
        }
        val repository = SavedPlaceRepositoryImpl(database.savedPlaceDao())
        val factory = viewModelFactory {
            initializer {
                SavedPlaceFormViewModel(
                    repository,
                    SavedStateHandle(mapOf(TRIP_ID_ARGUMENT to trip.id.toString())),
                    search,
                )
            }
        }

        try {
            runBlocking {
                database.tripDao().insert(trip.toEntity())
                database.tripDao().insert(otherTrip.toEntity())
            }
            val model = compose.runOnIdle {
                ViewModelProvider.create(store, factory)[SavedPlaceFormViewModel::class]
            }
            compose.setContent { WanderStowTheme { SavedPlaceFormRoute(onClose = {}, viewModel = model) } }

            val searchField = hasSetTextAction() and hasText(context.getString(R.string.explore_search_label))
            val searchButton = context.getString(R.string.explore_search_action)
            val latitude = hasSetTextAction() and hasText(context.getString(R.string.saved_place_latitude_label))
            compose.onNode(latitude).assertDoesNotExist()
            compose.onNode(searchField).performTextReplacement("  Grasmere  ")
            compose.onNodeWithText(searchButton).performClick()
            compose.onNodeWithText(context.getString(R.string.explore_search_failed)).assertIsDisplayed()
            compose.onNodeWithText(context.getString(R.string.saved_place_enter_coordinates)).performClick()
            compose.onNode(latitude).assertIsDisplayed()

            compose.onNodeWithText(context.getString(R.string.saved_place_back_to_search)).performClick()
            compose.onNodeWithText(searchButton).performClick()
            compose.onNodeWithText(checkNotNull(result.address)).performScrollTo().performClick()
            compose.onNode(latitude).assertDoesNotExist()
            val name = hasSetTextAction() and hasText(result.name)
            compose.onNode(name).performTextReplacement("Village meeting point")
            compose.onNodeWithText(context.getString(R.string.saved_place_save)).performClick()
            compose.waitUntil(5_000) { model.uiState.value.status == SavedPlaceFormStatus.Saved }

            runBlocking {
                val saved = repository.observePlacesForTrip(trip.id).first().single()
                assertEquals("Village meeting point", saved.name)
                assertEquals(result.latitude, saved.latitude, 0.0)
                assertEquals(result.longitude, saved.longitude, 0.0)
                assertTrue(repository.observePlacesForTrip(otherTrip.id).first().isEmpty())
            }
        } finally {
            compose.runOnIdle { store.clear() }
            database.close()
        }
    }
}
