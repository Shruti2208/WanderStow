package com.shruti.wanderstow.ui.field.saved.detail

import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.journey.data.JourneyRepository
import com.shruti.wanderstow.journey.data.JourneyWithPoints
import com.shruti.wanderstow.journey.export.JourneyGpxExporter
import com.shruti.wanderstow.ui.field.route.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal const val JOURNEY_ID_ARGUMENT = "journeyId"

@HiltViewModel
internal class SavedJourneyViewModel @Inject constructor(
    private val repository: JourneyRepository,
    savedStateHandle: SavedStateHandle,
    private val gpxExporter: JourneyGpxExporter,
) : ViewModel() {
    private val journeyId = requireNotNull(savedStateHandle.get<Long>(JOURNEY_ID_ARGUMENT))

    private val _exportStatus = MutableStateFlow(JourneyExportStatus.Idle)
    val exportStatus = _exportStatus.asStateFlow()

    private val _shareStatus = MutableStateFlow<JourneyShareStatus>(JourneyShareStatus.Idle)
    val shareStatus = _shareStatus.asStateFlow()

    private val _deleteStatus = MutableStateFlow(JourneyDeleteStatus.Idle)
    val deleteStatus = _deleteStatus.asStateFlow()

    private val _renameStatus = MutableStateFlow(JourneyRenameStatus.Idle)
    val renameStatus = _renameStatus.asStateFlow()

    val uiState = repository.observeSavedJourney(journeyId)
        .map<JourneyWithPoints?, SavedJourneyUiState> { saved ->
            if (saved == null) {
                SavedJourneyUiState.Unavailable
            } else {
                SavedJourneyUiState.Content(
                    startedAtMillis = saved.journey.startedAtMillis,
                    elapsedMillis = saved.journey.elapsedMillis,
                    imported = saved.journey.imported,
                    name = saved.journey.name,
                    route = saved.points.toRoute(),
                )
            }
        }
        .flowOn(Dispatchers.Default)
        .catch { error ->
            if (error !is SQLiteException) throw error
            emit(SavedJourneyUiState.Unavailable)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavedJourneyUiState.Loading)

    fun beginExport(): String? {
        val journey = uiState.value as? SavedJourneyUiState.Content ?: return null
        if (journey.pointCount == 0 || actionInProgress()) return null

        _exportStatus.value = JourneyExportStatus.ChoosingDestination
        return "wanderstow-journey-$journeyId.gpx"
    }

    fun exportTo(destination: Uri?) {
        if (exportStatus.value == JourneyExportStatus.Writing) return
        if (destination == null) {
            _exportStatus.value = JourneyExportStatus.Idle
            return
        }

        _exportStatus.value = JourneyExportStatus.Writing
        viewModelScope.launch {
            _exportStatus.value = try {
                gpxExporter.export(journeyId, destination)
                JourneyExportStatus.Saved
            } catch (error: Exception) {
                when (error) {
                    is IOException, is SecurityException, is SQLiteException -> JourneyExportStatus.Failed
                    else -> throw error
                }
            }
        }
    }

    fun prepareShare() {
        val journey = uiState.value as? SavedJourneyUiState.Content ?: return
        if (journey.pointCount == 0 || actionInProgress()) return

        _shareStatus.value = JourneyShareStatus.Preparing
        viewModelScope.launch {
            _shareStatus.value = try {
                JourneyShareStatus.Ready(gpxExporter.prepareShare(journeyId))
            } catch (error: Exception) {
                when (error) {
                    is IOException, is SecurityException, is SQLiteException -> JourneyShareStatus.Failed
                    else -> throw error
                }
            }
        }
    }

    fun takeShareAttachment(): Uri? {
        val ready = shareStatus.value as? JourneyShareStatus.Ready ?: return null
        // Consume before launching so rotation cannot reopen the share sheet.
        _shareStatus.value = JourneyShareStatus.Idle
        return ready.attachment
    }

    fun onShareSheetUnavailable() {
        _shareStatus.value = JourneyShareStatus.Failed
    }

    fun beginRename() {
        if (!actionInProgress()) _renameStatus.value = JourneyRenameStatus.Idle
    }

    fun renameJourney(input: String) {
        if (uiState.value !is SavedJourneyUiState.Content || actionInProgress()) return

        _renameStatus.value = JourneyRenameStatus.Saving
        viewModelScope.launch {
            _renameStatus.value = try {
                if (repository.renameSavedJourney(journeyId, input)) JourneyRenameStatus.Saved
                else JourneyRenameStatus.Failed
            } catch (_: SQLiteException) {
                JourneyRenameStatus.Failed
            }
        }
    }

    // Saved detail actions share the selected journey, so only one can write or export at a time.
    private fun actionInProgress() =
        exportStatus.value.busy || shareStatus.value.busy || deleteStatus.value.busy ||
            renameStatus.value == JourneyRenameStatus.Saving

    fun deleteJourney() {
        if (uiState.value !is SavedJourneyUiState.Content || actionInProgress()) return

        _deleteStatus.value = JourneyDeleteStatus.Deleting
        viewModelScope.launch {
            _deleteStatus.value = try {
                if (repository.deleteSavedJourney(journeyId)) JourneyDeleteStatus.Deleted
                else JourneyDeleteStatus.Failed
            } catch (_: SQLiteException) {
                JourneyDeleteStatus.Failed
            }
        }
    }

    fun onExportPickerUnavailable() {
        _exportStatus.value = JourneyExportStatus.Failed
    }
}
