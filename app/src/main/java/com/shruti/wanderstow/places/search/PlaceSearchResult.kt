package com.shruti.wanderstow.places.search

internal data class PlaceSearchResult(
    val name: String,
    val address: String?,
    val latitude: Double,
    val longitude: Double,
    val countryCode: String? = null,
)
