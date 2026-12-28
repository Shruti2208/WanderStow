package com.shruti.wanderstow.ui.field.saved.detail

internal enum class JourneyExportStatus {
    Idle, ChoosingDestination, Writing, Saved, Failed;

    val busy: Boolean get() = this == ChoosingDestination || this == Writing
}
