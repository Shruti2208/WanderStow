package com.shruti.wanderstow.ui.trips.readiness

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.annotation.StringRes
import com.shruti.wanderstow.R

internal enum class Readiness(@param:StringRes val label: Int) {
    Ready(R.string.trip_status_ready),
    Stale(R.string.trip_status_stale),
    Partial(R.string.trip_status_partial),
    NotSaved(R.string.trip_status_not_saved),
}

@Composable
internal fun ReadinessLabel(
    readiness: Readiness,
    modifier: Modifier = Modifier,
    @StringRes label: Int = readiness.label,
    showReadyIcon: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val (background, foreground) = when (readiness) {
        Readiness.Ready -> colors.primaryContainer to colors.onPrimaryContainer
        Readiness.Stale, Readiness.Partial -> colors.tertiaryContainer to colors.onTertiaryContainer
        Readiness.NotSaved -> colors.surfaceContainerHigh to colors.onSurface
    }

    val badgeModifier = modifier.background(background, MaterialTheme.shapes.small)
        .padding(horizontal = 8.dp, vertical = 4.dp)
    if (showReadyIcon && readiness == Readiness.Ready) {
        Row(
            badgeModifier,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(R.drawable.ic_map_ready), contentDescription = null,
                modifier = Modifier.size(14.dp), tint = foreground,
            )
            Text(stringResource(label), color = foreground, style = MaterialTheme.typography.labelLarge)
        }
    } else {
        Text(stringResource(label), color = foreground, style = MaterialTheme.typography.labelLarge, modifier = badgeModifier)
    }
}
