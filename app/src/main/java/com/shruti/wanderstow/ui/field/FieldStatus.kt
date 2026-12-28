package com.shruti.wanderstow.ui.field

internal enum class FieldStatus {
    Loading, Ready, Recording, Paused, Interrupted, Saved, Unavailable;

    val hasRecordingActions: Boolean
        get() = this == Recording || this == Paused || this == Interrupted
}
