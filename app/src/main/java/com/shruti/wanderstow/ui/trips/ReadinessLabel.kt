package com.shruti.wanderstow.ui.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R

internal enum class Readiness {
    Ready,
    Stale,
    NotSaved,
}

@Composable
internal fun ReadinessLabel(readiness: Readiness, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (label, background, foreground) = when (readiness) {
        Readiness.Ready -> Triple(R.string.trip_status_ready, colors.primaryContainer, colors.onPrimaryContainer)
        Readiness.Stale -> Triple(R.string.trip_status_stale, colors.tertiaryContainer, colors.onTertiaryContainer)
        Readiness.NotSaved -> Triple(R.string.trip_status_not_saved, colors.surfaceContainerHigh, colors.onSurface)
    }

    Text(
        text = stringResource(label),
        color = foreground,
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier
            .background(background, MaterialTheme.shapes.small)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}
