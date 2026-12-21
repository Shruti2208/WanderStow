package com.shruti.wanderstow.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.shruti.wanderstow.R

@Composable
internal fun TripActionsMenu(
    tripName: String,
    onEdit: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onPhotoCredit: (() -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                painter = painterResource(R.drawable.ic_trip_more),
                contentDescription = stringResource(R.string.trips_actions_for_trip, tripName),
                tint = tint,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.edit_trip_title)) },
                onClick = {
                    expanded = false
                    onEdit()
                },
            )
            if (onPhotoCredit != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.trips_photo_credit)) },
                    onClick = {
                        expanded = false
                        onPhotoCredit()
                    },
                )
            }
        }
    }
}
