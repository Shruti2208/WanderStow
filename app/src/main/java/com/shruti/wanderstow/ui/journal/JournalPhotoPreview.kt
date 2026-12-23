package com.shruti.wanderstow.ui.journal

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import java.util.UUID

@Composable
internal fun JournalPhotoPreview(
    id: UUID,
    draft: Boolean,
    description: String,
    loadPhoto: suspend (UUID, Boolean) -> Bitmap?,
    modifier: Modifier = Modifier,
) {
    val result by produceState<PhotoPreviewState>(PhotoPreviewState.Loading, id, draft) {
        value = loadPhoto(id, draft)?.let { PhotoPreviewState.Ready(it) } ?: PhotoPreviewState.Missing
    }
    when (val preview = result) {
        PhotoPreviewState.Loading -> Text(
            stringResource(R.string.journal_photo_loading),
            modifier,
            style = MaterialTheme.typography.bodySmall,
        )
        PhotoPreviewState.Missing -> Text(
            stringResource(R.string.journal_photo_unavailable),
            modifier,
            style = MaterialTheme.typography.bodySmall,
        )
        is PhotoPreviewState.Ready -> Image(
            bitmap = preview.bitmap.asImageBitmap(),
            contentDescription = description,
            modifier = modifier.fillMaxWidth().heightIn(max = if (draft) 128.dp else 280.dp),
        )
    }
}

private sealed interface PhotoPreviewState {
    data object Loading : PhotoPreviewState
    data object Missing : PhotoPreviewState
    data class Ready(val bitmap: Bitmap) : PhotoPreviewState
}
