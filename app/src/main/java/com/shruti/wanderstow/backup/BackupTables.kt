package com.shruti.wanderstow.backup

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive

// Parent tables precede their children. Preparation checkpoints describe work on this device.
internal val backupTables = listOf(
    "trips", "itinerary_items", "packing_list_items", "saved_places", "trip_forecasts",
    "places_packs", "downloaded_amenities", "journeys", "journey_points", "journal_notes",
    "journal_photos",
)

internal fun writeTable(db: SupportSQLiteDatabase, table: String, writer: JsonWriter, job: Job?) {
    writer.beginArray()
    db.query("SELECT * FROM $table").use { rows ->
        while (rows.moveToNext()) {
            job?.ensureActive()
            writer.beginObject()
            rows.columnNames.forEachIndexed { index, name ->
                writer.name(name)
                when (rows.getType(index)) {
                    Cursor.FIELD_TYPE_NULL -> writer.nullValue()
                    Cursor.FIELD_TYPE_INTEGER -> writer.value(rows.getLong(index))
                    Cursor.FIELD_TYPE_FLOAT -> writer.value(rows.getDouble(index))
                    Cursor.FIELD_TYPE_STRING -> writer.value(rows.getString(index))
                    else -> throw IOException("Unsupported column type")
                }
            }
            writer.endObject()
        }
    }
    writer.endArray()
}

internal fun readTable(
    db: SupportSQLiteDatabase,
    table: String,
    reader: JsonReader,
    job: Job?,
) {
    val columns = db.query("PRAGMA table_info($table)").use { rows ->
        buildMap { while (rows.moveToNext()) put(rows.getString(1), rows.getString(2)) }
    }
    reader.beginArray()
    while (reader.hasNext()) {
        job?.ensureActive()
        val values = ContentValues()
        reader.beginObject()
        while (reader.hasNext()) {
            val name = reader.nextName()
            val type = columns[name] ?: throw IOException("Unknown backup column")
            if (values.containsKey(name)) throw IOException("Duplicate backup column")
            val token = reader.peek()
            when {
                token == JsonToken.NULL -> {
                    reader.nextNull()
                    values.putNull(name)
                }
                type == "INTEGER" && token == JsonToken.NUMBER -> values.put(name, reader.nextLong())
                type == "REAL" && token == JsonToken.NUMBER -> values.put(name, reader.nextDouble())
                type == "TEXT" && token == JsonToken.STRING -> values.put(name, reader.nextString())
                else -> throw IOException("Invalid backup value")
            }
        }
        reader.endObject()
        if (values.size() != columns.size) throw IOException("Missing backup column")
        db.insert(table, SQLiteDatabase.CONFLICT_ABORT, values)
    }
    reader.endArray()
    if (reader.peek() != JsonToken.END_DOCUMENT) throw IOException("Trailing backup data")
}

internal fun copyTable(
    source: SupportSQLiteDatabase,
    destination: SupportSQLiteDatabase,
    table: String,
    job: Job?,
) {
    source.query("SELECT * FROM $table").use { rows ->
        val columns = rows.columnNames
        val placeholders = columns.joinToString { "?" }
        destination.compileStatement(
            "INSERT INTO $table (${columns.joinToString()}) VALUES ($placeholders)",
        ).use { insert ->
            while (rows.moveToNext()) {
                job?.ensureActive()
                columns.indices.forEach { index ->
                    val parameter = index + 1
                    when (rows.getType(index)) {
                        Cursor.FIELD_TYPE_NULL -> insert.bindNull(parameter)
                        Cursor.FIELD_TYPE_INTEGER -> insert.bindLong(parameter, rows.getLong(index))
                        Cursor.FIELD_TYPE_FLOAT -> insert.bindDouble(parameter, rows.getDouble(index))
                        Cursor.FIELD_TYPE_STRING -> insert.bindString(parameter, rows.getString(index))
                        else -> throw IOException("Unsupported column type")
                    }
                }
                insert.executeInsert()
            }
        }
    }
}
