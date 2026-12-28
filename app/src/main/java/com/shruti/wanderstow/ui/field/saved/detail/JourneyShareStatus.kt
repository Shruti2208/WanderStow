package com.shruti.wanderstow.ui.field.saved.detail

import android.net.Uri

internal sealed interface JourneyShareStatus {
    data object Idle : JourneyShareStatus
    data object Preparing : JourneyShareStatus
    data class Ready(val attachment: Uri) : JourneyShareStatus
    data object Failed : JourneyShareStatus

    val busy: Boolean get() = this == Preparing || this is Ready
}
