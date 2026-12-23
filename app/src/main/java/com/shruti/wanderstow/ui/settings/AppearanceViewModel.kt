package com.shruti.wanderstow.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shruti.wanderstow.settings.AppearanceMode
import com.shruti.wanderstow.settings.data.AppearancePreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class AppearanceViewModel @Inject constructor(
    private val preferences: AppearancePreferences,
) : ViewModel() {
    private val mutableState = MutableStateFlow(AppearanceUiState())
    val uiState = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.appearance.collect { mode -> mutableState.update { it.copy(mode = mode) } }
        }
    }

    fun setAppearance(mode: AppearanceMode) {
        val current = mutableState.value
        if (!current.canChange || current.mode == mode) return

        mutableState.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            try {
                preferences.setAppearance(mode)
                mutableState.update { it.copy(mode = mode) }
            } catch (_: IOException) {
                mutableState.update { it.copy(saveFailed = true) }
            } finally {
                mutableState.update { it.copy(isSaving = false) }
            }
        }
    }
}
