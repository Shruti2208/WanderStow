package com.shruti.wanderstow.maps

internal enum class OfflineMapStatus {
    Checking,
    NotSaved,
    Starting,
    Downloading,
    Paused,
    Ready,
    Failed,
    LimitReached;

    val canDownload: Boolean
        get() = this == NotSaved || this == Paused || this == Failed
}
