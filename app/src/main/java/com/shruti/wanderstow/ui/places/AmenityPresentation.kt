package com.shruti.wanderstow.ui.places

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import com.shruti.wanderstow.R
import com.shruti.wanderstow.places.amenity.AmenityType

internal val AmenityType.label: Int
    get() = when (this) {
        AmenityType.Campsite -> R.string.amenity_campsite
        AmenityType.Parking -> R.string.amenity_parking
        AmenityType.Toilets -> R.string.amenity_toilets
        AmenityType.DrinkingWater -> R.string.amenity_drinking_water
        AmenityType.Shower -> R.string.amenity_shower
    }

@Composable
internal fun OpenStreetMapAttribution() {
    val text = stringResource(R.string.amenity_attribution)
    val style = TextLinkStyles(
        style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline),
    )
    Text(
        buildAnnotatedString {
            withLink(LinkAnnotation.Url("https://www.openstreetmap.org/copyright", style)) { append(text) }
        },
        style = MaterialTheme.typography.bodySmall,
    )
}
