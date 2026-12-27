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
import com.shruti.wanderstow.journal.data.JournalPhotoStore
import com.shruti.wanderstow.journal.data.JournalRepository
import com.shruti.wanderstow.journal.data.JournalTestFiles
import com.shruti.wanderstow.journey.data.JourneyPointEntity
import com.shruti.wanderstow.offline.data.local.PlacesPackEntity
import com.shruti.wanderstow.packing.PackingListItem
import com.shruti.wanderstow.packing.data.local.PackingListItemEntity
import com.shruti.wanderstow.packing.data.local.toEntity
import com.shruti.wanderstow.packing.data.local.toPackingListItem
import com.shruti.wanderstow.places.SavedPlace
import com.shruti.wanderstow.places.amenity.AmenityType
import com.shruti.wanderstow.places.data.local.toEntity
import com.shruti.wanderstow.places.data.local.toSavedPlace
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.data.local.TripEntity
import com.shruti.wanderstow.trips.data.local.toTrip
import com.shruti.wanderstow.weather.data.local.ForecastEntity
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

    private val firstItineraryItem = ItineraryItem(
        id = UUID(0, 3),
        tripId = active.id,
        date = active.startDate,
        title = "Set up camp",
        position = 0,
        notes = "Collect the campsite key",
    )
    private val secondItineraryItem = firstItineraryItem.copy(id = UUID(0, 4), title = "Riverside walk", position = 2, notes = null)
    private val archivedItineraryItem = firstItineraryItem.copy(
        id = UUID(0, 5),
        tripId = archived.id,
        date = archived.endDate,
        title = "Pack up",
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
        withMigratedDatabase(
            fromVersion = 2,
            seed = {
                seedTrips()
                seedItineraryItems()
            },
        ) { database ->
            assertTripsPreserved(database)
            assertItineraryPreserved(database)

            val packing = database.packingListItemDao()
            assertTrue(packing.observeItemsForTrip(active.id.toString()).first().isEmpty())
            val packedItem = PackingListItem(UUID(0, 6), active.id, "Water bottle", quantity = 2, isPacked = true)
            packing.insert(packedItem.toEntity())
            assertEquals(packedItem, packing.findForTrip(active.id.toString(), packedItem.id.toString())?.toPackingListItem())
        }
    }

    @Test
    fun migratingFromVersionThreePreservesTripsItineraryAndPackingItems() = runBlocking {
        val packed = PackingListItem(UUID(0, 7), active.id, "Headlamp", quantity = 2, isPacked = true)
        val unpacked = PackingListItem(UUID(0, 8), active.id, "Tent")
        val archivedPacking = PackingListItem(UUID(0, 9), archived.id, "Water bottle", quantity = 3)
        withMigratedDatabase(
            fromVersion = 3,
            seed = {
                seedTrips()
                seedItineraryItems()
                seedPackingItems(listOf(unpacked, archivedPacking, packed))
            },
        ) { database ->
            assertTripsPreserved(database)
            assertItineraryPreserved(database)
            val packing = database.packingListItemDao()
            assertEquals(
                listOf(packed, unpacked),
                packing.observeItemsForTrip(active.id.toString()).first().map(PackingListItemEntity::toPackingListItem),
            )
            assertEquals(
                listOf(archivedPacking),
                packing.observeItemsForTrip(archived.id.toString()).first().map(PackingListItemEntity::toPackingListItem),
            )

            val places = database.savedPlaceDao()
            assertTrue(places.observePlacesForTrip(active.id.toString()).first().isEmpty())
            val savedPlace = SavedPlace(UUID(0, 10), active.id, "Grasmere", latitude = 54.46051, longitude = -3.02217)
            places.insert(savedPlace.toEntity())
            assertEquals(
                savedPlace,
                places.findForTrip(active.id.toString(), savedPlace.id.toString())?.toSavedPlace(),
            )
        }
    }

    @Test
    fun migratingFromVersionFourPreservesPlanningDataAndAddsForecastCache() = runBlocking {
        val packing = PackingListItem(UUID(0, 7), active.id, "Headlamp")
        val place = SavedPlace(UUID(0, 10), active.id, "Grasmere", 54.46051, -3.02217)
        withMigratedDatabase(
            fromVersion = 4,
            seed = {
                seedTrips()
                seedItineraryItems()
                seedPackingItems(listOf(packing))
                val row = place.toEntity()
                insertOrThrow("saved_places", null, contentValuesOf(
                    "id" to row.id,
                    "trip_id" to active.id.toString(),
                    "name" to place.name,
                    "latitude" to place.latitude,
                    "longitude" to place.longitude,
                ))
            },
        ) { database ->
            assertTripsPreserved(database)
            assertItineraryPreserved(database)
            val tripId = active.id.toString()
            assertEquals(packing, database.packingListItemDao().observeItemsForTrip(tripId).first().single().toPackingListItem())
            assertEquals(place, database.savedPlaceDao().observePlacesForTrip(tripId).first().single().toSavedPlace())
            val cache = database.forecastDao()
            val day = ForecastEntity(tripId, active.startDate.toEpochDay(), active.destination, "Grasmere",
                1_800_000_000_000, 19.0, 10.0, 25)
            assertTrue(cache.observeForTrip(tripId).first().isEmpty())
            cache.replace(tripId, listOf(day))
            assertEquals(listOf(day), cache.observeForTrip(tripId).first())
        }
    }

    @Test
    fun migratingFromVersionFivePreservesForecastsAndExistingSavedPlaces() = runBlocking {
        val tripId = active.id.toString()
        val place = SavedPlace(UUID(0, 10), active.id, "Grasmere", 54.46051, -3.02217)
        val day = ForecastEntity(
            tripId, active.startDate.toEpochDay(), active.destination, "Grasmere", 1_800_000_000_000, 19.0, 10.0, 25,
        )
        withMigratedDatabase(
            fromVersion = 5,
            seed = {
                seedTrips()
                insertOrThrow("saved_places", null, contentValuesOf(
                    "id" to place.id.toString(),
                    "trip_id" to tripId,
                    "name" to place.name,
                    "latitude" to place.latitude,
                    "longitude" to place.longitude,
                ))
                insertOrThrow("trip_forecasts", null, contentValuesOf(
                    "tripId" to tripId,
                    "epochDay" to day.epochDay,
                    "destination" to day.destination,
                    "resolvedPlace" to day.resolvedPlace,
                    "updatedAtMillis" to day.updatedAtMillis,
                    "highCelsius" to day.highCelsius,
                    "lowCelsius" to day.lowCelsius,
                    "precipitationChance" to day.precipitationChance,
                ))
            },
        ) { database ->
            assertEquals(listOf(day), database.forecastDao().observeForTrip(tripId).first())
            val places = database.savedPlaceDao()
            assertEquals(place, places.observePlacesForTrip(tripId).first().single().toSavedPlace())
            val amenity = place.copy(id = UUID(0, 11), name = "Campsite", amenityType = AmenityType.Campsite)
            places.insert(amenity.toEntity())
            places.updateForTrip(tripId, amenity.id.toString(), "New name", amenity.latitude, amenity.longitude)
            assertEquals(amenity.copy(name = "New name"), places.findForTrip(tripId, amenity.id.toString())?.toSavedPlace())
        }
    }

    @Test
    fun migratingFromVersionSixStartsWithNoPreparedPlaces() = runBlocking {
        val tripId = active.id.toString()
        withMigratedDatabase(fromVersion = 6, seed = { seedTrips() }) { database ->
            assertTripsPreserved(database)
            val packs = database.placesPackDao()
            assertEquals(null, packs.observe(tripId).first())
            val prepared = PlacesPackEntity(tripId, active.destination, 1_800_000_000_000)
            packs.replace(prepared, emptyList())
            assertEquals(prepared, packs.observe(tripId).first()?.pack)
            assertEquals(null, packs.observe(archived.id.toString()).first())
        }
    }

    @Test
    fun migratingFromVersionNinePreservesTripsAndEnablesJourneyRecording() = runBlocking {
        withMigratedDatabase(fromVersion = 9, seed = { seedTrips() }) { database ->
            assertTripsPreserved(database)
            val journeys = database.journeyDao()
            assertEquals(null, journeys.observeLatest().first())
            val journey = requireNotNull(journeys.startOrResume(null, now = 1_000))
            assertEquals(journey, journeys.observeLatest().first()?.journey)
        }
    }

    @Test
    fun migratingFromVersionTenPreservesRecordingAndPointTimestamps() = runBlocking {
        withMigratedDatabase(fromVersion = 10, seed = {
            insertOrThrow("journeys", null, contentValuesOf(
                "id" to 2L, "startedAtMillis" to 1_000L, "endedAtMillis" to 3_000L,
                "elapsedMillis" to 1_500L, "segment" to 1,
            ))
            insertOrThrow("journey_points", null, contentValuesOf(
                "id" to 4L, "journeyId" to 2L, "segment" to 1,
                "recordedAtMillis" to 2_500L, "latitude" to 54.46, "longitude" to -3.02,
            ))
        }) { database ->
            val journey = requireNotNull(database.journeyDao().observeLatest().first())
            assertEquals(2L, journey.journey.id)
            assertEquals(false, journey.journey.imported)
            assertEquals(listOf(JourneyPointEntity(2L, 1, 2_500L, 54.46, -3.02, id = 4)), journey.points)
        }
    }

    @Test
    fun migratingFromVersionElevenPreservesTripsAndJourneyDataAndAddsTripJournals() = runBlocking {
        withMigratedDatabase(fromVersion = 11, seed = {
            seedTrips()
            insertOrThrow("journeys", null, contentValuesOf(
                "id" to 2L, "startedAtMillis" to 1_000L, "endedAtMillis" to 3_000L,
                "elapsedMillis" to 1_500L, "segment" to 1, "imported" to 1, "name" to "Grasmere walk",
            ))
            insertOrThrow("journey_points", null, contentValuesOf(
                "id" to 4L, "journeyId" to 2L, "segment" to 1,
                "recordedAtMillis" to 2_500L, "latitude" to 54.46, "longitude" to -3.02,
                "recordedAtSubMillisNanos" to 123,
            ))
        }) { database ->
            assertTripsPreserved(database)
            val journey = requireNotNull(database.journeyDao().observeSavedJourney(2L).first())
            assertEquals("Grasmere walk", journey.journey.name)
            assertTrue(journey.journey.imported)
            assertEquals(123, journey.points.single().recordedAtSubMillisNanos)

            JournalTestFiles(instrumentation.targetContext).use { files ->
                val journal = JournalRepository(database.journalNoteDao(), JournalPhotoStore(files.context))
                val older = Instant.parse("2027-07-17T08:00:00Z")
                val newer = older.plusSeconds(60)
                assertTrue(journal.observeNotes(active.id).first().isEmpty())
                journal.addNote(active.id, "  Arrived at camp  ", newer)
                journal.addNote(active.id, "Packed the car", older)
                journal.addNote(active.id, "Pitched the tent", newer)
                journal.addNote(archived.id, "Past trip", newer)

                val notes = journal.observeNotes(active.id).first()
                assertEquals(listOf("Pitched the tent", "Arrived at camp", "Packed the car"), notes.map { it.body })
                assertEquals(listOf(newer, newer, older), notes.map { it.createdAt })
                assertEquals("Past trip", journal.observeNotes(archived.id).first().single().body)
            }
        }
    }

    @Test
    fun migratingFromVersionTwelvePreservesExistingTextNotes() = runBlocking {
        val createdAt = Instant.parse("2027-07-17T08:00:00Z")
        withMigratedDatabase(fromVersion = 12, seed = {
            seedTrips()
            insertOrThrow("journal_notes", null, contentValuesOf(
                "id" to 12L, "trip_id" to active.id.toString(), "body" to "First day at camp",
                "created_at_millis" to createdAt.toEpochMilli(),
            ))
        }) { database ->
            JournalTestFiles(instrumentation.targetContext).use { files ->
                val journal = JournalRepository(database.journalNoteDao(), JournalPhotoStore(files.context))
                val notes = journal.observeNotes(active.id).first()
                assertEquals("First day at camp", notes.single().body)
                assertEquals(createdAt, notes.single().createdAt)
                assertEquals(null, notes.single().locationTag)
                assertTrue(notes.single().photoIds.isEmpty())
            }
        }
    }

    @Test
    fun migratingFromVersionThirteenPreservesPreparedPlacesWithoutInventingCoverage() = runBlocking {
        val pack = PlacesPackEntity(active.id.toString(), active.destination, 1_800_000_000_000)
        withMigratedDatabase(fromVersion = 13, seed = {
            seedTrips()
            insertOrThrow("places_packs", null, contentValuesOf(
                "tripId" to pack.tripId, "destination" to pack.destination, "preparedAtMillis" to pack.preparedAtMillis,
            ))
        }) { database ->
            val packs = database.placesPackDao()
            assertEquals(pack, packs.observe(pack.tripId).first()?.pack)
            val resolved = pack.copy(destinationLatitude = 54.46, destinationLongitude = -3.02)
            packs.replace(resolved, emptyList())
            assertEquals(resolved, packs.observe(pack.tripId).first()?.pack)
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
                assertEquals(14, database.openHelper.readableDatabase.version)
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

    private suspend fun assertItineraryPreserved(database: WanderStowDatabase) {
        val itinerary = database.itineraryItemDao()
        assertEquals(
            listOf(firstItineraryItem, secondItineraryItem),
            itinerary.observeItemsForTrip(active.id.toString()).first().map(ItineraryItemEntity::toItineraryItem),
        )
        assertEquals(
            listOf(archivedItineraryItem),
            itinerary.observeItemsForTrip(archived.id.toString()).first().map(ItineraryItemEntity::toItineraryItem),
        )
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

    private fun SQLiteDatabase.seedItineraryItems() {
        for (item in listOf(secondItineraryItem, archivedItineraryItem, firstItineraryItem)) {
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

    private fun SQLiteDatabase.seedPackingItems(items: List<PackingListItem>) {
        for (item in items) {
            insertOrThrow(
                "packing_list_items",
                null,
                contentValuesOf(
                    "id" to item.id.toString(),
                    "trip_id" to item.tripId.toString(),
                    "name" to item.name,
                    "quantity" to item.quantity,
                    "is_packed" to item.isPacked,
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
