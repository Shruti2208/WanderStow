package com.shruti.wanderstow.ui.field.saved

internal sealed interface JourneyImportStatus {
    data object Idle : JourneyImportStatus
    data object ChoosingFile : JourneyImportStatus
    data object Importing : JourneyImportStatus
    data class Imported(val count: Int) : JourneyImportStatus
    data object Failed : JourneyImportStatus
}
