package com.shruti.wanderstow.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.shruti.wanderstow.R
import com.shruti.wanderstow.ui.theme.ForestPine
import com.shruti.wanderstow.ui.theme.Parchment
import com.shruti.wanderstow.ui.theme.PineShade

@Composable
internal fun TripPageHeader(
    @StringRes title: Int,
    onBack: () -> Unit,
    @StringRes backLabel: Int = R.string.trip_back_to_trips,
    action: @Composable () -> Unit = {},
) = TripPageHeader(stringResource(title), onBack, backLabel, action = action)

@Composable
internal fun TripPageHeader(
    title: String,
    onBack: () -> Unit,
    @StringRes backLabel: Int = R.string.trip_back_to_trips,
    titleStyle: TextStyle = MaterialTheme.typography.headlineLarge,
    action: @Composable () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(ForestPine, PineShade)))
            .padding(start = 20.dp, top = 6.dp, end = 20.dp, bottom = 18.dp),
    ) {
        OutlinedButton(
            onClick = onBack,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.padding(bottom = 8.dp),
            border = BorderStroke(1.dp, Parchment.copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Parchment.copy(alpha = 0.08f),
                contentColor = Parchment,
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_trip_back),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Text(stringResource(backLabel))
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = titleStyle,
                color = Parchment,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            action()
        }
    }
}
