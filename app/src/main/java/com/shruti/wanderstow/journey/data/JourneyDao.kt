package com.shruti.wanderstow.journey.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
internal abstract class JourneyDao {
    @Transaction
    @Query("SELECT * FROM journeys WHERE imported = 0 ORDER BY id DESC LIMIT 1")
    abstract fun observeLatest(): Flow<JourneyWithPoints?>

    @Query("SELECT * FROM journeys WHERE endedAtMillis IS NULL ORDER BY id DESC LIMIT 1")
    protected abstract suspend fun findUnfinished(): JourneyEntity?

    @Query("SELECT id, startedAtMillis, elapsedMillis, endedAtMillis, imported, name FROM journeys WHERE endedAtMillis IS NOT NULL ORDER BY id DESC")
    abstract fun observeSavedJourneys(): Flow<List<SavedJourneySummary>>

    @Query(
        """
        SELECT journey_points.* FROM journey_points
        JOIN journeys ON journeys.id = journey_points.journeyId
        WHERE journeys.endedAtMillis IS NOT NULL
        """,
    )
    abstract suspend fun loadSavedJourneyPoints(): List<JourneyPointEntity>

    @Transaction
    @Query("SELECT * FROM journeys WHERE id = :journeyId AND endedAtMillis IS NOT NULL")
    abstract fun observeSavedJourney(journeyId: Long): Flow<JourneyWithPoints?>

    @Query("UPDATE journeys SET name = :name WHERE id = :journeyId AND endedAtMillis IS NOT NULL")
    abstract suspend fun renameSavedJourney(journeyId: Long, name: String): Int

    @Query("DELETE FROM journeys WHERE id = :journeyId AND endedAtMillis IS NOT NULL")
    abstract suspend fun deleteSavedJourney(journeyId: Long): Int

    @Insert
    protected abstract suspend fun insertJourney(journey: JourneyEntity): Long

    @Insert
    protected abstract suspend fun insertPoint(point: JourneyPointEntity)

    @Insert
    protected abstract suspend fun insertPoints(points: List<JourneyPointEntity>)

    @Transaction
    open suspend fun insertImportedJourneys(journeys: List<JourneyWithPoints>) {
        for (track in journeys) {
            val id = insertJourney(track.journey)
            insertPoints(track.points.map { it.copy(journeyId = id) })
        }
    }

    @Query("UPDATE journeys SET segment = :segment WHERE id = :id")
    protected abstract suspend fun updateSegment(id: Long, segment: Int)

    @Query("UPDATE journeys SET elapsedMillis = :elapsed WHERE id = :id AND endedAtMillis IS NULL")
    abstract suspend fun checkpoint(id: Long, elapsed: Long)

    @Query("UPDATE journeys SET endedAtMillis = :endedAt WHERE id = :id AND endedAtMillis IS NULL")
    abstract suspend fun finish(id: Long, endedAt: Long)

    @Transaction
    open suspend fun startOrResume(expectedId: Long?, now: Long): JourneyEntity? {
        val existing = findUnfinished()
        if (existing?.id != expectedId) return null
        if (existing == null) {
            val journey = JourneyEntity(startedAtMillis = now)
            return journey.copy(id = insertJourney(journey))
        }
        val resumed = existing.copy(segment = existing.segment + 1)
        updateSegment(resumed.id, resumed.segment)
        return resumed
    }

    @Transaction
    open suspend fun savePoint(point: JourneyPointEntity, elapsed: Long) {
        insertPoint(point)
        checkpoint(point.journeyId, elapsed)
    }

    @Transaction
    open suspend fun stop(id: Long, elapsed: Long, endedAt: Long) {
        checkpoint(id, elapsed)
        finish(id, endedAt)
    }
}
