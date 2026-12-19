package com.shruti.wanderstow.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.core.content.contentValuesOf
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.itinerary.data.local.ItineraryItemEntity
import com.shruti.wanderstow.itinerary.data.local.toItineraryItem
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.packing.data.local.toEntity
import com.shruti.wanderstow.packing.data.local.toPackingListItem
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.TripEntity
import com.shruti.wanderstow.trips.data.local.toTrip
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WanderStowDatabaseMigrationTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val active = Trip(
        id = UUID(0, 1),
        name = "Lake District weekend",
        destination = "Grasmere",
        startDate = LocalDate.of(2027, 7, 17),
        endDate = LocalDate.of(2027, 7, 19),
    )
    private val archived = active.copy(
        id = UUID(0, 2),
        name = "Earlier Lake District trip",
        startDate = active.startDate.minusWeeks(1),
        endDate = active.endDate.minusWeeks(1),
        archivedAt = Instant.parse("2027-07-11T13:30:00.123456789Z"),
    )

    @Test
    fun migratingFromVersionOnePreservesActiveAndArchivedTrips() = runBlocking {
        withMigratedDatabase(fromVersion = 1, seed = { seedTrips() }) { database ->
            assertTripsPreserved(database)
            assertTrue(database.itineraryItemDao().observeItemsForTrip(active.id.toString()).first().isEmpty())
            assertTrue(database.packingListItemDao().observeItemsForTrip(active.id.toString()).first().isEmpty())
        }
    }

    @Test
    fun migratingFromVersionTwoPreservesTripsAndItineraryItems() = runBlocking {
        val first = ItineraryItem(
            id = UUID(0, 3),
            tripId = active.id,
            date = active.startDate,
            title = "Set up camp",
            position = 0,
            notes = "Collect the campsite key",
        )
        val second = first.copy(id = UUID(0, 4), title = "Riverside walk", position = 2, notes = null)
        val archivedItem = first.copy(
            id = UUID(0, 5),
            tripId = archived.id,
            date = archived.endDate,
            title = "Pack up",
        )
        withMigratedDatabase(
            fromVersion = 2,
            seed = {
                seedTrips()
                seedItineraryItems(listOf(second, archivedItem, first))
            },
        ) { database ->
            assertTripsPreserved(database)
            val itinerary = database.itineraryItemDao()
            assertEquals(
                listOf(first, second),
                itinerary.observeItemsForTrip(active.id.toString()).first().map(ItineraryItemEntity::toItineraryItem),
            )
            assertEquals(
                listOf(archivedItem),
                itinerary.observeItemsForTrip(archived.id.toString()).first().map(ItineraryItemEntity::toItineraryItem),
            )

            val packing = database.packingListItemDao()
            assertTrue(packing.observeItemsForTrip(active.id.toString()).first().isEmpty())
            val packedItem = PackingListItem(UUID(0, 6), active.id, "Water bottle", quantity = 2, isPacked = true)
            packing.insert(packedItem.toEntity())
            assertEquals(packedItem, packing.findForTrip(active.id.toString(), packedItem.id.toString())?.toPackingListItem())
        }
    }

    private suspend fun withMigratedDatabase(
        fromVersion: Int,
        seed: SQLiteDatabase.() -> Unit,
        verify: suspend (WanderStowDatabase) -> Unit,
    ) {
        val name = "wanderstow-migration-${UUID.randomUUID()}.db"
        val context = instrumentation.targetContext
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { legacy ->
                createLegacySchema(legacy, fromVersion)
                legacy.seed()
            }

            // Opening through the app's Room database exercises migration registration and validation.
            val database = Room.databaseBuilder(context, WanderStowDatabase::class.java, name).build()
            try {
                assertEquals(3, database.openHelper.readableDatabase.version)
                verify(database)
            } finally {
                database.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    private suspend fun assertTripsPreserved(database: WanderStowDatabase) {
        val trips = database.tripDao()
        assertEquals(listOf(active), trips.observeActiveTrips().first().map(TripEntity::toTrip))
        assertEquals(listOf(archived), trips.observeArchivedTrips().first().map(TripEntity::toTrip))
    }

    private fun SQLiteDatabase.seedTrips() {
        for (trip in listOf(active, archived)) {
            insertOrThrow(
                "trips",
                null,
                contentValuesOf(
                    "id" to trip.id.toString(),
                    "name" to trip.name,
                    "destination" to trip.destination,
                    "start_date_epoch_day" to trip.startDate.toEpochDay(),
                    "end_date_epoch_day" to trip.endDate.toEpochDay(),
                    "archived_at_epoch_second" to trip.archivedAt?.epochSecond,
                    "archived_at_nano" to (trip.archivedAt?.nano ?: 0),
                ),
            )
        }
    }

    private fun SQLiteDatabase.seedItineraryItems(items: List<ItineraryItem>) {
        for (item in items) {
            insertOrThrow(
                "itinerary_items",
                null,
                contentValuesOf(
                    "id" to item.id.toString(),
                    "trip_id" to item.tripId.toString(),
                    "date_epoch_day" to item.date.toEpochDay(),
                    "title" to item.title,
                    "position" to item.position,
                    "notes" to item.notes,
                ),
            )
        }
    }

    private fun createLegacySchema(database: SQLiteDatabase, version: Int) {
        val schemaPath = WanderStowDatabase::class.java.name + "/$version.json"
        val schema = instrumentation.context.assets.open(schemaPath).bufferedReader().use {
            JSONObject(it.readText()).getJSONObject("database")
        }
        val entities = schema.getJSONArray("entities")
        for (index in 0 until entities.length()) {
            val entity = entities.getJSONObject(index)
            val table = entity.getString("tableName")
            database.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
            val indices = entity.optJSONArray("indices") ?: continue
            for (indexPosition in 0 until indices.length()) {
                val createIndex = indices.getJSONObject(indexPosition).getString("createSql")
                database.execSQL(createIndex.replace("\${TABLE_NAME}", table))
            }
        }
        val setupQueries = schema.getJSONArray("setupQueries")
        for (index in 0 until setupQueries.length()) {
            database.execSQL(setupQueries.getString(index))
        }
        database.version = schema.getInt("version")
    }
}
