package com.shruti.wanderstow.places.search

internal interface PlaceSearch {
    suspend fun search(query: String): List<PlaceSearchResult>
}

internal class PlaceSearchUnavailableException : Exception()
