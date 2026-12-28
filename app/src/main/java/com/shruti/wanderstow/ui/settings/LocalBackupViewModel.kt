package com.shruti.wanderstow.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.backup.LocalBackupRepository
import com.shruti.wanderstow.backup.RecordingInProgress
import com.shruti.wanderstow.backup.UnsupportedBackupVersion
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
internal class LocalBackupViewModel @Inject constructor(
    private val repository: LocalBackupRepository,
) : ViewModel() {
    private val mutableStatus = MutableStateFlow(LocalBackupStatus.Idle)
    val status = mutableStatus.asStateFlow()

    fun export(uri: Uri) = perform(
        LocalBackupStatus.Exporting, LocalBackupStatus.Exported, LocalBackupStatus.ExportFailed,
    ) { repository.export(uri) }

    fun restore(uri: Uri) = perform(
        LocalBackupStatus.Restoring, LocalBackupStatus.Restored, LocalBackupStatus.RestoreFailed,
    ) { repository.restore(uri) }

    private fun perform(
        working: LocalBackupStatus,
        success: LocalBackupStatus,
        failure: LocalBackupStatus,
        action: suspend () -> Unit,
    ) {
        if (mutableStatus.value.isWorking) return
        mutableStatus.value = working
        viewModelScope.launch {
            mutableStatus.value = try {
                action()
                success
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: UnsupportedBackupVersion) {
                LocalBackupStatus.UnsupportedVersion
            } catch (_: RecordingInProgress) {
                LocalBackupStatus.Recording
            } catch (_: Exception) {
                failure
            }
        }
    }
}

internal val LocalBackupStatus.isWorking: Boolean
    get() = this == LocalBackupStatus.Exporting || this == LocalBackupStatus.Restoring
