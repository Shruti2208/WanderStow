package com.shruti.wanderstow.ui.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
internal fun ReadinessLabel(readiness: Readiness, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (background, foreground) = when (readiness) {
        Readiness.Ready -> colors.primaryContainer to colors.onPrimaryContainer
        Readiness.Stale, Readiness.Partial -> colors.tertiaryContainer to colors.onTertiaryContainer
        Readiness.NotSaved -> colors.surfaceContainerHigh to colors.onSurface
    }

    Text(
        text = stringResource(readiness.label),
        color = foreground,
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier
            .background(background, MaterialTheme.shapes.small)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}
