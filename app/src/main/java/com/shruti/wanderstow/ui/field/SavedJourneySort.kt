package com.shruti.wanderstow.ui.field

import androidx.annotation.StringRes
import com.shruti.wanderstow.R
import com.shruti.wanderstow.journey.data.SavedJourneySummary
import com.shruti.wanderstow.ui.field.route.distanceMeters
import com.shruti.wanderstow.ui.field.saved.SavedJourneyListItem

// Keep this package name stable for selections saved by Android.
internal enum class SavedJourneySort(@get:StringRes val label: Int) {
    Newest(R.string.field_journeys_sort_newest),
    Oldest(R.string.field_journeys_sort_oldest),
    Longest(R.string.field_journeys_sort_longest),
}

internal fun List<SavedJourneyListItem>.visibleJourneys(
    query: String,
    sort: SavedJourneySort,
    searchLabel: (SavedJourneySummary) -> String,
): List<SavedJourneyListItem> {
    val needle = query.trim()
    val matching = if (needle.isEmpty()) this else filter {
        searchLabel(it.summary).contains(needle, ignoreCase = true)
    }

    // Completion time keeps imports ordered by when they were added, even for old GPS tracks.
    val bySaveTime = compareBy<SavedJourneyListItem> { it.summary.endedAtMillis }.thenBy { it.summary.id }
    val comparator = when (sort) {
        SavedJourneySort.Newest -> bySaveTime.reversed()
        SavedJourneySort.Oldest -> bySaveTime
        SavedJourneySort.Longest -> compareByDescending<SavedJourneyListItem> { it.distanceMeters }
            .then(bySaveTime.reversed())
    }
    return matching.sortedWith(comparator)
}
