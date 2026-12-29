package com.shruti.wanderstow.ui.trips.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.itinerary.ItineraryItem
import com.shruti.wanderstow.trips.Trip
import com.shruti.wanderstow.trips.cover.TripCover
import com.shruti.wanderstow.ui.trips.readiness.TripOfflineReadinessUiState
import java.util.UUID
import kotlinx.coroutines.flow.Flow

internal class TripCardStateHolder(
    private val loadCover: suspend (String) -> TripCover?,
    private val observeReadiness: (Trip) -> Flow<TripOfflineReadinessUiState>,
    private val observeItinerary: (UUID) -> Flow<Result<List<ItineraryItem>>>,
) {
    @Composable
    fun stateFor(trip: Trip, showTimeline: Boolean): TripCardUiState {
        // The keyed lazy item owns these effects and cancels them when it leaves composition.
        val cover by key(trip.destination) {
            produceState<TripCover?>(initialValue = null, key1 = loadCover) {
                value = loadCover(trip.destination)
            }
        }
        val readiness by key(trip) {
            remember(trip, observeReadiness) { observeReadiness(trip) }
                .collectAsStateWithLifecycle(initialValue = null)
        }
        val itinerary = if (showTimeline) {
            remember(trip.id, observeItinerary) { observeItinerary(trip.id) }
                .collectAsStateWithLifecycle(initialValue = null).value
        } else null
        return TripCardUiState(cover, readiness, itinerary)
    }
}

internal data class TripCardUiState(
    val cover: TripCover?,
    val readiness: TripOfflineReadinessUiState?,
    val itinerary: Result<List<ItineraryItem>>?,
)
