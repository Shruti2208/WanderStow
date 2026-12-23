package com.shruti.wanderstow.ui.field

internal enum class JourneyDeleteStatus {
    Idle, Deleting, Deleted, Failed;

    val busy: Boolean get() = this == Deleting || this == Deleted
}
