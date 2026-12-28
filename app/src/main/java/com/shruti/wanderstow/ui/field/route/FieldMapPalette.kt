package com.shruti.wanderstow.ui.field.route

import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.BackgroundLayer
import org.maplibre.android.style.layers.FillExtrusionLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer

internal const val FIELD_MAP_GROUND = "#182C25"

private const val WATER = "#254951"
private const val VEGETATION = "#314C37"
private const val DEVELOPED_LAND = "#304139"
private const val BUILDING = "#40534B"
private const val ROAD = "#68766A"
private const val ROAD_CASING = "#25372F"
private const val BOUNDARY = "#4A6355"
private const val LABEL = "#D3DDD2"

// Restyle the loaded Liberty layers so Field can use the same cached styles and tiles as the saved map.
internal fun Style.applyFieldMapPalette() {
    for (layer in layers) {
        when (layer) {
            is BackgroundLayer -> layer.setProperties(PropertyFactory.backgroundColor(FIELD_MAP_GROUND))
            is FillLayer -> {
                val color = when (layer.sourceLayer) {
                    "water" -> WATER
                    "park", "landcover" -> VEGETATION
                    "building" -> BUILDING
                    else -> DEVELOPED_LAND
                }
                layer.setProperties(PropertyFactory.fillColor(color), PropertyFactory.fillOutlineColor(color))
                if (!layer.fillPattern.isNull) layer.setProperties(PropertyFactory.fillOpacity(0.2f))
            }
            is FillExtrusionLayer -> layer.setProperties(PropertyFactory.fillExtrusionColor(BUILDING))
            is LineLayer -> {
                val color = when {
                    layer.sourceLayer == "waterway" -> WATER
                    "casing" in layer.id -> ROAD_CASING
                    layer.sourceLayer == "transportation" -> ROAD
                    else -> BOUNDARY
                }
                layer.setProperties(PropertyFactory.lineColor(color))
            }
            is SymbolLayer -> layer.setProperties(
                PropertyFactory.textColor(LABEL),
                PropertyFactory.textHaloColor(FIELD_MAP_GROUND),
                PropertyFactory.iconOpacity(0.65f),
            )
            is RasterLayer -> layer.setProperties(
                PropertyFactory.rasterBrightnessMax(0.35f),
                PropertyFactory.rasterSaturation(-0.65f),
            )
        }
    }
}
