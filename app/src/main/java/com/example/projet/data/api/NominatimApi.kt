package com.example.projet.data.api

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Nominatim API (OpenStreetMap) pour le géocodage gratuit
 * Documentation: https://nominatim.org/release-docs/latest/api/Search/
 */
interface NominatimApi {
    @GET("search")
    suspend fun searchAddress(
        @Query("q") query: String,
        @Query("format") format: String = "json",
        @Query("addressdetails") addressDetails: Int = 1,
        @Query("limit") limit: Int = 5
    ): List<NominatimPlace>
}

data class NominatimPlace(
    val place_id: Long,
    val display_name: String,
    val lat: String,
    val lon: String,
    val address: NominatimAddress?
)

data class NominatimAddress(
    val road: String?,
    val suburb: String?,
    val city: String?,
    val state: String?,
    val country: String?,
    val postcode: String?
)

