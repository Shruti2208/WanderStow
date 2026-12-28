package com.shruti.wanderstow.ui.trips

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.trips.cover.TripCover
import com.shruti.wanderstow.trips.cover.TripCoverCredit

@Composable
internal fun TripCoverPhoto(
    cover: TripCover,
    destination: String,
    modifier: Modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
) {
    Image(
        bitmap = cover.bitmap.asImageBitmap(),
        contentDescription = stringResource(R.string.trips_cover_photo, destination),
        modifier = modifier,
        contentScale = ContentScale.Crop,
    )
}

@Composable
internal fun TripCoverCreditDialog(credit: TripCoverCredit, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.trips_photo_credit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(credit.title)
                Text(stringResource(R.string.trips_photo_creator, credit.creator))
                Text(stringResource(R.string.trips_photo_crop_note))
                TextButton(onClick = { uriHandler.openUri(credit.licenceUrl) }) { Text(credit.licence) }
                TextButton(onClick = { uriHandler.openUri(credit.sourceUrl) }) {
                    Text(stringResource(R.string.trips_photo_source))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) }
        },
    )
}
