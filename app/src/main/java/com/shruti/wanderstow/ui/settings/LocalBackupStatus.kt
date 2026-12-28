package com.shruti.wanderstow.ui.settings

internal enum class LocalBackupStatus {
    Idle, Exporting, Restoring, Exported, Restored, ExportFailed, RestoreFailed, UnsupportedVersion, Recording,
}
