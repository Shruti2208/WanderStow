package com.shruti.wanderstow.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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

    @Test
    fun migratingFromVersionOnePreservesActiveAndArchivedTrips() = runBlocking {
        val name = "wanderstow-migration-${UUID.randomUUID()}.db"
        val context = instrumentation.targetContext
        val active = Trip(
            id = UUID(0, 1),
            name = "Lake District weekend",
            destination = "Grasmere",
            startDate = LocalDate.of(2027, 7, 17),
            endDate = LocalDate.of(2027, 7, 19),
        )
        val archived = active.copy(
            id = UUID(0, 2),
            name = "Earlier Lake District trip",
            startDate = active.startDate.minusWeeks(1),
            endDate = active.endDate.minusWeeks(1),
            archivedAt = Instant.parse("2027-07-11T13:30:00.123456789Z"),
        )

        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { versionOne ->
                createVersionOneSchema(versionOne)
                for (trip in listOf(active, archived)) {
                    versionOne.execSQL(
                        """
                        INSERT INTO trips (
                            id, name, destination, start_date_epoch_day, end_date_epoch_day,
                            archived_at_epoch_second, archived_at_nano
                        ) VALUES (?, ?, ?, ?, ?, ?, ?)
                        """.trimIndent(),
                        arrayOf<Any?>(
                            trip.id.toString(),
                            trip.name,
                            trip.destination,
                            trip.startDate.toEpochDay(),
                            trip.endDate.toEpochDay(),
                            trip.archivedAt?.epochSecond,
                            trip.archivedAt?.nano ?: 0,
                        ),
                    )
                }
            }

            // Opening with the app's Room database exercises migration registration and validation.
            val versionTwo = Room.databaseBuilder(context, WanderStowDatabase::class.java, name).build()
            try {
                assertEquals(2, versionTwo.openHelper.readableDatabase.version)
                val trips = versionTwo.tripDao()
                assertEquals(listOf(active), trips.observeActiveTrips().first().map(TripEntity::toTrip))
                assertEquals(listOf(archived), trips.observeArchivedTrips().first().map(TripEntity::toTrip))
                assertTrue(versionTwo.itineraryItemDao().observeItemsForTrip(active.id.toString()).first().isEmpty())
            } finally {
                versionTwo.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    private fun createVersionOneSchema(database: SQLiteDatabase) {
        val schemaPath = WanderStowDatabase::class.java.name + "/1.json"
        val schema = instrumentation.context.assets.open(schemaPath).bufferedReader().use {
            JSONObject(it.readText()).getJSONObject("database")
        }
        val entities = schema.getJSONArray("entities")
        for (index in 0 until entities.length()) {
            val entity = entities.getJSONObject(index)
            val createSql = entity.getString("createSql")
                .replace("\${TABLE_NAME}", entity.getString("tableName"))
            database.execSQL(createSql)
        }
        val setupQueries = schema.getJSONArray("setupQueries")
        for (index in 0 until setupQueries.length()) {
            database.execSQL(setupQueries.getString(index))
        }
        database.version = schema.getInt("version")
    }
}
