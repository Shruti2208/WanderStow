package com.shruti.wanderstow.ui.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.trips.data.TripLists
import com.shruti.wanderstow.trips.data.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
internal class JournalTripsViewModel @Inject constructor(trips: TripRepository) : ViewModel() {
    val tripLists: StateFlow<TripLists?> =
        trips.tripLists.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
