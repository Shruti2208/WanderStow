package com.shruti.wanderstow.ui.field

import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.journey.JourneyRecorder
import com.shruti.wanderstow.journey.RecordingAction
import com.shruti.wanderstow.journey.RecordingRuntime
import com.shruti.wanderstow.journey.data.JourneyRepository
import com.shruti.wanderstow.journey.data.SavedJourneySummary
import com.shruti.wanderstow.journey.gpx.JourneyGpxImporter
import com.shruti.wanderstow.ui.field.route.distanceMeters
import com.shruti.wanderstow.ui.field.route.toRoute
import com.shruti.wanderstow.ui.field.saved.JourneyImportStatus
import com.shruti.wanderstow.ui.field.saved.SavedJourneyListItem
import com.shruti.wanderstow.ui.field.saved.SavedJourneysUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
internal class FieldViewModel @Inject constructor(
    private val repository: JourneyRepository,
    private val recorder: JourneyRecorder,
    private val gpxImporter: JourneyGpxImporter,
) : ViewModel() {
    private val _importStatus = MutableStateFlow<JourneyImportStatus>(JourneyImportStatus.Idle)
    val importStatus = _importStatus.asStateFlow()

    val uiState = combine(repository.latest, recorder.runtime) { latest, runtime ->
        val journey = latest?.journey
        val active = runtime.active
        val status = when {
            active?.segmentStart != null -> FieldStatus.Recording
            active != null -> FieldStatus.Paused
            journey == null -> FieldStatus.Ready
            journey.endedAtMillis != null -> FieldStatus.Saved
            else -> FieldStatus.Interrupted
        }
        FieldUiState(
            status = status,
            journeyId = active?.id ?: journey?.id,
            route = latest?.takeIf { active == null || active.id == journey?.id }
                ?.points.orEmpty().toRoute(),
            savedElapsedMillis = journey?.elapsedMillis ?: 0,
            active = active,
            busy = runtime.busy,
            failed = runtime.failed,
        )
    }.flowOn(Dispatchers.Default).catch { error ->
        if (error !is SQLiteException) throw error
        emit(FieldUiState(status = FieldStatus.Unavailable))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FieldUiState())

    val savedJourneys = repository.savedJourneys
        .distinctUntilChanged()
        .map<List<SavedJourneySummary>, SavedJourneysUiState> { saved ->
            val pointsByJourney = if (saved.isEmpty()) {
                emptyMap()
            } else {
                repository.loadSavedJourneyPoints().groupBy { it.journeyId }
            }
            SavedJourneysUiState.Content(saved.map { summary ->
                SavedJourneyListItem(summary, pointsByJourney[summary.id].orEmpty().toRoute().distanceMeters())
            })
        }
        .flowOn(Dispatchers.Default)
        .catch { error ->
            if (error !is SQLiteException) throw error
            emit(SavedJourneysUiState.Unavailable)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavedJourneysUiState.Loading)

    fun beginImport(): Boolean {
        when (importStatus.value) {
            JourneyImportStatus.ChoosingFile, JourneyImportStatus.Importing -> return false
            else -> _importStatus.value = JourneyImportStatus.ChoosingFile
        }
        return true
    }

    fun importGpx(source: Uri?) {
        if (importStatus.value == JourneyImportStatus.Importing) return
        if (source == null) {
            _importStatus.value = JourneyImportStatus.Idle
            return
        }

        _importStatus.value = JourneyImportStatus.Importing
        viewModelScope.launch {
            _importStatus.value = try {
                JourneyImportStatus.Imported(gpxImporter.importFrom(source))
            } catch (error: Exception) {
                when (error) {
                    is IOException, is SecurityException, is SQLiteException -> JourneyImportStatus.Failed
                    else -> throw error
                }
            }
        }
    }

    fun onImportPickerUnavailable() {
        _importStatus.value = JourneyImportStatus.Failed
    }

    fun startOrResume() {
        val state = uiState.value
        when (state.status) {
            FieldStatus.Ready, FieldStatus.Saved -> recorder.request(RecordingAction.Begin, null)
            FieldStatus.Interrupted -> recorder.request(RecordingAction.Begin, state.journeyId)
            FieldStatus.Paused -> recorder.request(RecordingAction.Resume, state.journeyId)
            else -> Unit
        }
    }

    fun pause() {
        val state = uiState.value
        if (state.status == FieldStatus.Recording) recorder.request(RecordingAction.Pause, state.journeyId)
    }

    fun stop() {
        val state = uiState.value
        val id = state.journeyId ?: return
        when (state.status) {
            FieldStatus.Recording, FieldStatus.Paused -> recorder.request(RecordingAction.Stop, id)
            FieldStatus.Interrupted -> finishInterrupted(id)
            else -> Unit
        }
    }

    private fun finishInterrupted(id: Long) {
        if (!recorder.beginAction()) return
        viewModelScope.launch {
            var failed = false
            try {
                repository.finishInterrupted(id)
            } catch (_: SQLiteException) {
                failed = true
            } finally {
                recorder.update(RecordingRuntime(failed = failed))
            }
        }
    }
}
