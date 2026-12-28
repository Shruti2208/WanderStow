package com.shruti.wanderstow.ui.field

import com.shruti.wanderstow.journey.data.SavedJourneySummary
import com.shruti.wanderstow.journey.data.normalizedJourneyName
import com.shruti.wanderstow.ui.field.saved.SavedJourneyListItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SavedJourneySortTest {
    private val recording = item(1, "Lake loop", startedAt = 1_000, savedAt = 3_000, distance = 950.0)
    private val imported = item(2, "Ridge walk", startedAt = 300, savedAt = 2_000, distance = 950.0)
    private val unnamed = item(3, null, startedAt = 4_000, savedAt = 4_500, distance = 200.0)
    private val journeys = listOf(imported, unnamed, recording)
    private val label: (SavedJourneySummary) -> String = { "${it.name.orEmpty()} ${it.startedAtMillis}" }

    @Test
    fun sortsByCompletionTimeOrDistanceWithNewestFirstForTies() {
        assertEquals(listOf(unnamed, recording, imported), journeys.visibleJourneys("", SavedJourneySort.Newest, label))
        assertEquals(listOf(imported, recording, unnamed), journeys.visibleJourneys("", SavedJourneySort.Oldest, label))
        assertEquals(listOf(recording, imported, unnamed), journeys.visibleJourneys("", SavedJourneySort.Longest, label))
    }

    @Test
    fun filtersCaseInsensitivelyAndCanFindAnUnnamedJourneyByDateLabel() {
        assertEquals(listOf(imported), journeys.visibleJourneys(" RIDGE ", SavedJourneySort.Newest, label))
        assertEquals(listOf(unnamed), journeys.visibleJourneys("4000", SavedJourneySort.Newest, label))
        assertEquals(emptyList<SavedJourneyListItem>(), journeys.visibleJourneys("missing", SavedJourneySort.Newest, label))
    }

    @Test
    fun trimsNamesAndRejectsBlankMultilineOrLongInput() {
        assertEquals("River & woods", normalizedJourneyName("  River & woods  "))
        assertEquals("🌲".repeat(200), normalizedJourneyName("🌲".repeat(200)))
        assertNull(normalizedJourneyName("   "))
        assertNull(normalizedJourneyName("River\nwoods"))
        assertNull(normalizedJourneyName("x".repeat(201)))
    }

    private fun item(id: Long, name: String?, startedAt: Long, savedAt: Long, distance: Double) =
        SavedJourneyListItem(SavedJourneySummary(id, startedAt, 0, endedAtMillis = savedAt, name = name), distance)
}
