package com.shruti.wanderstow.ui.settings

import com.shruti.wanderstow.settings.AppearanceMode

internal data class AppearanceUiState(
    val mode: AppearanceMode? = null,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
) {
    val canChange: Boolean get() = mode != null && !isSaving
}
