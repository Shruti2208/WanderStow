package com.shruti.wanderstow.ui.packing

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.MainActivity
import com.shruti.wanderstow.R
import com.shruti.wanderstow.data.local.WanderStowDatabase
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.packing.data.local.toEntity
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.toEntity
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PackingListNavigationTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun activeTripCanAddEditPackAndDeleteItsPackingItems() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val trip = Trip(
            id = UUID.randomUUID(),
            name = "Packing fixture",
            destination = "Grasmere",
            startDate = LocalDate.of(1900, 7, 15),
            endDate = LocalDate.of(1900, 7, 16),
        )
        val emptyTrip = trip.copy(id = UUID.randomUUID(), name = "Empty packing fixture", startDate = trip.endDate)
        val headlamp = PackingListItem(UUID.randomUUID(), trip.id, "Headlamp", quantity = 2, isPacked = true)
        val tent = PackingListItem(UUID.randomUUID(), trip.id, "Tent")
        val database = Room.databaseBuilder(context, WanderStowDatabase::class.java, "wanderstow.db").build()
        val section = context.getString(R.string.packing_list_title)
        val back = context.getString(R.string.trip_back_to_overview)
        val backToTrips = context.getString(R.string.trip_back_to_trips)

        try {
            runBlocking {
                database.tripDao().insert(trip.toEntity())
                database.tripDao().insert(emptyTrip.toEntity())
                database.packingListItemDao().insert(headlamp.toEntity())
                database.packingListItemDao().insert(tent.toEntity())
            }
            ActivityScenario.launch(MainActivity::class.java).use {
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(trip.name).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithText(trip.name).performScrollTo().performClick()
                compose.onNodeWithText(section).performScrollTo().performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(headlamp.name).fetchSemanticsNodes().size == 1
                }
                compose.onNode(
                    hasText(headlamp.name) and hasText(context.getString(R.string.packing_item_quantity, 2)) and
                        hasText(context.getString(R.string.packing_item_packed)),
                ).assertIsDisplayed()
                compose.onNode(
                    hasText(tent.name) and hasText(context.getString(R.string.packing_item_quantity, 1)) and
                        hasText(context.getString(R.string.packing_item_not_packed)),
                ).assertIsDisplayed()
                val pack = context.getString(R.string.packing_mark_packed, headlamp.name)
                val unpack = context.getString(R.string.packing_mark_not_packed, headlamp.name)
                compose.onNodeWithContentDescription(unpack).performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodes(hasContentDescription(pack) and isEnabled()).fetchSemanticsNodes().size == 1
                }
                assertEquals(headlamp.copy(isPacked = false).toEntity(), runBlocking {
                    database.packingListItemDao().findForTrip(trip.id.toString(), headlamp.id.toString())
                })
                compose.onNodeWithContentDescription(pack).performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodes(hasContentDescription(unpack) and isEnabled()).fetchSemanticsNodes().size == 1
                }
                assertEquals(headlamp.toEntity(), runBlocking {
                    database.packingListItemDao().findForTrip(trip.id.toString(), headlamp.id.toString())
                })

                compose.onNodeWithText(headlamp.name).performClick()
                val nameField = hasSetTextAction() and hasText(context.getString(R.string.packing_item_name))
                val quantityField = hasSetTextAction() and hasText(context.getString(R.string.packing_item_quantity_label))
                compose.waitUntil(5_000) {
                    compose.onAllNodes(nameField and hasText(headlamp.name)).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithText(context.getString(R.string.packing_item_edit_title)).assertIsDisplayed()
                compose.onNode(quantityField and hasText(headlamp.quantity.toString())).assertIsDisplayed()

                val saveChanges = context.getString(R.string.edit_trip_save)
                compose.onNode(nameField).performTextReplacement(" ")
                compose.onNode(quantityField).performTextReplacement("0")
                compose.onNodeWithText(saveChanges).performClick()
                compose.onNodeWithText(context.getString(R.string.packing_item_name_required)).assertIsDisplayed()
                compose.onNodeWithText(context.getString(R.string.packing_item_quantity_invalid)).assertIsDisplayed()

                val updated = headlamp.copy(name = "Rechargeable headlamp", quantity = 4)
                compose.onNode(nameField).performTextReplacement(updated.name)
                compose.onNode(quantityField).performTextReplacement(updated.quantity.toString())
                compose.onNodeWithText(saveChanges).performClick()
                val updatedRow = hasText(updated.name) and
                    hasText(context.getString(R.string.packing_item_quantity, 4)) and
                    hasText(context.getString(R.string.packing_item_packed))
                compose.waitUntil(5_000) {
                    compose.onAllNodes(updatedRow).fetchSemanticsNodes().size == 1
                }
                compose.onNode(updatedRow).assertIsDisplayed()
                assertEquals(updated.toEntity(), runBlocking {
                    database.packingListItemDao().findForTrip(trip.id.toString(), headlamp.id.toString())
                })
                compose.onNode(updatedRow).performClick()
                val delete = context.getString(R.string.packing_item_delete)
                compose.waitUntil(5_000) { compose.onAllNodesWithText(delete).fetchSemanticsNodes().size == 1 }
                compose.onNodeWithText(delete).performClick()
                compose.onNodeWithText(context.getString(R.string.packing_item_delete_question)).assertIsDisplayed()
                compose.onNodeWithText(context.getString(R.string.packing_item_keep)).performClick()
                compose.onNodeWithText(context.getString(R.string.packing_item_edit_title)).assertIsDisplayed()
                assertEquals(updated.toEntity(), runBlocking {
                    database.packingListItemDao().findForTrip(trip.id.toString(), headlamp.id.toString())
                })

                compose.onNodeWithText(delete).performClick()
                compose.onNodeWithText(context.getString(R.string.packing_item_delete_confirm)).performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(tent.name).fetchSemanticsNodes().size == 1 &&
                        compose.onAllNodes(updatedRow).fetchSemanticsNodes().isEmpty()
                }
                assertNull(runBlocking {
                    database.packingListItemDao().findForTrip(trip.id.toString(), headlamp.id.toString())
                })
                compose.onNodeWithText(back).performClick()

                compose.waitUntil(5_000) {
                    compose.onAllNodesWithContentDescription(backToTrips).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithContentDescription(backToTrips).performScrollTo().performClick()

                compose.onNodeWithText(emptyTrip.name).performScrollTo().performClick()
                compose.onNodeWithText(section).performScrollTo().performClick()
                val emptyMessage = context.getString(R.string.packing_list_empty)
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(emptyMessage).fetchSemanticsNodes().size == 1
                }
                compose.onNodeWithText(emptyMessage).assertIsDisplayed()
                compose.onNodeWithText(updated.name).assertDoesNotExist()

                compose.onNodeWithText(context.getString(R.string.packing_item_add)).performClick()
                val save = context.getString(R.string.packing_item_save)
                compose.onNode(quantityField and hasText("1")).assertIsDisplayed()
                compose.onNode(quantityField).performTextReplacement("0")
                compose.onNodeWithText(save).performClick()
                compose.onNodeWithText(context.getString(R.string.packing_item_name_required)).assertIsDisplayed()
                compose.onNodeWithText(context.getString(R.string.packing_item_quantity_invalid)).assertIsDisplayed()

                val newName = "Water bottle"
                compose.onNode(nameField).performTextReplacement("  $newName  ")
                compose.onNode(quantityField).performTextReplacement("3")
                compose.onNodeWithText(save).performClick()
                compose.waitUntil(5_000) {
                    compose.onAllNodesWithText(newName).fetchSemanticsNodes().size == 1
                }
                compose.onNode(
                    hasText(newName) and hasText(context.getString(R.string.packing_item_quantity, 3)) and
                        hasText(context.getString(R.string.packing_item_not_packed)),
                ).assertIsDisplayed()
                val saved = runBlocking {
                    database.packingListItemDao().observeItemsForTrip(emptyTrip.id.toString()).first().single()
                }
                assertEquals(newName, saved.name)
                assertEquals(3, saved.quantity)
                assertFalse(saved.isPacked)
                compose.onNodeWithText(back).performClick()
                val overviewTitle = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading) and
                    hasText(emptyTrip.name)
                compose.waitUntil(5_000) {
                    compose.onAllNodes(overviewTitle).fetchSemanticsNodes().size == 1
                }
                compose.onNode(overviewTitle).performScrollTo().assertIsDisplayed()
            }
        } finally {
            try {
                database.runInTransaction {
                    val sql = database.openHelper.writableDatabase
                    sql.execSQL(
                        "DELETE FROM packing_list_items WHERE trip_id IN (?, ?)",
                        arrayOf(trip.id.toString(), emptyTrip.id.toString()),
                    )
                    sql.execSQL("DELETE FROM trips WHERE id IN (?, ?)", arrayOf(trip.id.toString(), emptyTrip.id.toString()))
                }
            } finally {
                database.close()
            }
        }
    }
}
