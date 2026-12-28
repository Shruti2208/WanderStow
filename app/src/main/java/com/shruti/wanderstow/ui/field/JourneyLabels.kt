package com.shruti.wanderstow.ui.field

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.shruti.wanderstow.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun journeyElapsedLabel(elapsedMillis: Long): String =
    stringResource(R.string.field_elapsed, journeyElapsedTime(elapsedMillis))

@Composable
internal fun journeyElapsedTime(elapsedMillis: Long): String {
    val seconds = elapsedMillis / 1_000
    return stringResource(R.string.field_elapsed_time, seconds / 3_600, seconds / 60 % 60, seconds % 60)
}

@Composable
internal fun journeyDistanceLabel(meters: Double): String =
    stringResource(R.string.field_distance, journeyDistanceValue(meters))

@Composable
internal fun journeyDistanceValue(meters: Double): String = if (meters < 1_000) {
    stringResource(R.string.field_distance_meters, meters)
} else {
    stringResource(R.string.field_distance_kilometers, meters / 1_000)
}

@Composable
internal fun journeyStartLabel(startedAtMillis: Long): String =
    rememberJourneyDateFormatter().format(Instant.ofEpochMilli(startedAtMillis))

@Composable
internal fun rememberJourneyDateFormatter(): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    val zone = ZoneId.systemDefault()
    return remember(locale, zone) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.MEDIUM)
            .withLocale(locale)
            .withZone(zone)
    }
}
