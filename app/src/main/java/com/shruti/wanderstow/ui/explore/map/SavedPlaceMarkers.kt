package com.shruti.wanderstow.ui.explore.map

import android.content.Context
import android.graphics.RectF
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.shruti.wanderstow.R
import com.shruti.wanderstow.maps.TripMapRegion
import com.shruti.wanderstow.places.SavedPlace
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

private const val SOURCE_ID = "wanderstow-saved-places"
private const val LAYER_ID = "wanderstow-saved-place-pins"
private const val ICON_ID = "wanderstow-saved-place-pin"

internal val worldMapCamera: CameraPosition =
    CameraPosition.Builder().target(LatLng(20.0, 0.0)).zoom(2.0).build()

internal fun tripMapCamera(region: TripMapRegion): CameraPosition =
    CameraPosition.Builder().target(region.center).zoom(13.0).build()

internal fun Style.addSavedPlaceMarkers(context: Context) {
    val icon = requireNotNull(ContextCompat.getDrawable(context, R.drawable.ic_saved_place_pin))
    addImage(ICON_ID, icon.toBitmap())
    addSource(GeoJsonSource(SOURCE_ID))
    addLayer(
        SymbolLayer(LAYER_ID, SOURCE_ID).withProperties(
            PropertyFactory.iconImage(ICON_ID),
            PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
            PropertyFactory.iconAllowOverlap(true),
        ),
    )
}

internal fun MapLibreMap.updateSavedPlaceMarkers(places: List<SavedPlace>) {
    val features = places.map { place ->
        Feature.fromGeometry(Point.fromLngLat(place.longitude, place.latitude), null, place.id.toString())
    }
    style?.getSourceAs<GeoJsonSource>(SOURCE_ID)?.setGeoJson(FeatureCollection.fromFeatures(features))
}

internal fun MapLibreMap.showDraftPin(position: LatLng?) {
    val features = listOfNotNull(position?.let {
        Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude))
    })
    style?.getSourceAs<GeoJsonSource>(SOURCE_ID)?.setGeoJson(FeatureCollection.fromFeatures(features))
}

internal fun MapLibreMap.savedPlaceAt(position: LatLng, padding: Float): String? {
    val pixel = projection.toScreenLocation(position)
    val hitArea = RectF(pixel.x - padding, pixel.y - padding, pixel.x + padding, pixel.y + padding)
    return queryRenderedFeatures(pixel, LAYER_ID).firstOrNull()?.id()
        ?: queryRenderedFeatures(hitArea, LAYER_ID).firstOrNull()?.id()
}

internal fun MapLibreMap.frameSavedPlaces(places: List<SavedPlace>, padding: Int) {
    if (places.isEmpty()) return
    val coordinates = places.map { LatLng(it.latitude, it.longitude) }.distinct()
    val camera = when (coordinates.size) {
        1 -> CameraUpdateFactory.newLatLngZoom(coordinates.first(), 14.0)
        else -> CameraUpdateFactory.newLatLngBounds(LatLngBounds.Builder().includes(coordinates).build(), padding)
    }
    moveCamera(camera)
}
