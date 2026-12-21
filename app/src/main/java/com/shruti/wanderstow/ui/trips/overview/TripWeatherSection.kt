package com.shruti.wanderstow.ui.trips.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.weather.TripWeatherStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun TripWeatherSection(state: TripWeatherUiState, onRefresh: () -> Unit, allowRefresh: Boolean = true) {
    val forecast = state.forecast
    val refreshing = state.status == TripWeatherStatus.Refreshing
    val locale = LocalConfiguration.current.locales[0]
    val updatedFormat = remember(locale) {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withLocale(locale)
            .withZone(ZoneId.systemDefault())
    }
    val dayFormat = remember(locale) {
        DateTimeFormatter.ofPattern("EEE, d MMM", locale)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.trip_weather_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            if (forecast != null) {
                Text(forecast.resolvedPlace, style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(R.string.trip_weather_updated, updatedFormat.format(forecast.updatedAt)),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                val freshness = if (state.isStale(Instant.now())) R.string.trip_weather_stale
                else R.string.trip_weather_saved
                Text(stringResource(freshness), style = MaterialTheme.typography.bodySmall)
                forecast.days.forEach { day ->
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Text(dayFormat.format(day.date), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.trip_weather_temperatures, day.highCelsius, day.lowCelsius),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        val chance = day.precipitationChance?.let {
                            stringResource(R.string.trip_weather_precipitation, it)
                        } ?: stringResource(R.string.trip_weather_precipitation_unavailable)
                        Text(chance, style = MaterialTheme.typography.bodySmall)
                    }
                }
                WeatherAttribution()
            }

            val message = when (state.status) {
                TripWeatherStatus.Idle -> R.string.trip_weather_empty.takeIf { forecast == null }
                TripWeatherStatus.Refreshing -> R.string.trip_weather_refreshing
                TripWeatherStatus.DestinationNotFound -> R.string.trip_weather_destination_not_found
                TripWeatherStatus.OutsideForecastWindow -> R.string.trip_weather_outside_window
                TripWeatherStatus.Failed -> if (forecast == null) R.string.trip_weather_failed
                else R.string.trip_weather_cached_failed
            }
            if (message != null) {
                Text(
                    stringResource(message),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (refreshing) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            OutlinedButton(
                onClick = onRefresh,
                enabled = !refreshing && allowRefresh,
                shape = MaterialTheme.shapes.small,
            ) {
                val action = if (forecast == null) R.string.trip_weather_get else R.string.trip_weather_refresh
                Text(stringResource(action))
            }
        }
    }
}

@Composable
private fun WeatherAttribution() {
    val provider = stringResource(R.string.trip_weather_attribution)
    val license = stringResource(R.string.trip_weather_license)
    val styles = TextLinkStyles(
        style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline),
    )
    Text(
        buildAnnotatedString {
            withLink(LinkAnnotation.Url("https://open-meteo.com/", styles)) { append(provider) }
            append(" · ")
            withLink(LinkAnnotation.Url("https://creativecommons.org/licenses/by/4.0/", styles)) { append(license) }
        },
        style = MaterialTheme.typography.bodySmall,
    )
}
