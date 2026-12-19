package com.shruti.wanderstow.ui.trips.form

internal enum class TripFormStatus {
    Loading,
    Editing,
    Saving,
    Saved,
    Archiving,
    Archived,
    LoadFailed,
    SaveFailed,
    ArchiveFailed,
    Unavailable,
}
