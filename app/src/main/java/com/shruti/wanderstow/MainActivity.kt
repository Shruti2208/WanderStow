package com.shruti.wanderstow

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shruti.wanderstow.journey.JourneyRecorder
import com.shruti.wanderstow.settings.AppearanceMode
import com.shruti.wanderstow.ui.navigation.WanderStowApp
import com.shruti.wanderstow.ui.settings.AppearanceViewModel
import com.shruti.wanderstow.ui.theme.WanderStowTheme
import com.shruti.wanderstow.ui.trips.tripOverviewId

import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val appearanceViewModel: AppearanceViewModel by viewModels()
    private var openField by mutableStateOf(false)
    private var openTripId by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openField = intent.action == JourneyRecorder.OPEN_FIELD_ACTION
        openTripId = intent.tripOverviewId()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openField = savedInstanceState == null && intent.action == JourneyRecorder.OPEN_FIELD_ACTION
        openTripId = if (savedInstanceState == null) {
            intent.tripOverviewId()
        } else {
            savedInstanceState.getString(PENDING_TRIP_ID)
        }
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            val appearance by appearanceViewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = (appearance.mode ?: AppearanceMode.System).usesDarkTheme(isSystemInDarkTheme())
            WanderStowTheme(darkTheme = darkTheme) {
                WanderStowApp(
                    appearance = appearance,
                    onAppearanceChange = appearanceViewModel::setAppearance,
                    openField = openField,
                    onFieldOpened = { openField = false },
                    openTripId = openTripId,
                    onTripOpened = { openTripId = null },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(PENDING_TRIP_ID, openTripId)
    }

    private companion object {
        const val PENDING_TRIP_ID = "pending_trip_id"
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Large text", fontScale = 1.5f)
@Composable
private fun TypographyPreview() {
    WanderStowTheme {
        Surface {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = "Pack light. Wander far.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = stringResource(R.string.nav_trips),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
