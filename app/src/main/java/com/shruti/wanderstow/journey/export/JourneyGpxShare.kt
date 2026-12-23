package com.shruti.wanderstow.journey.export

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.shruti.wanderstow.journey.gpx.GPX_MIME_TYPE

internal class JourneyGpxFileProvider : FileProvider()

internal fun Uri.gpxShareChooser(): Intent {
    val attachment = this
    val send = Intent(Intent.ACTION_SEND).apply {
        type = GPX_MIME_TYPE
        putExtra(Intent.EXTRA_STREAM, attachment)
        clipData = ClipData.newRawUri("GPX", attachment)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return Intent.createChooser(send, null)
}
