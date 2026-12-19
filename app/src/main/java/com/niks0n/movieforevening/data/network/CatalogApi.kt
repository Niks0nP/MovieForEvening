package com.niks0n.movieforevening.data.network

import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName
import com.niks0n.movieforevening.data.catalog.CatalogPage
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST

internal interface CatalogApi {
    @Headers("Accept: application/json")
    @POST("movies")
    suspend fun movies(@Body filters: JsonObject): Response<CatalogPage>

    @Headers("Accept: application/json")
    @POST("moods")
    suspend fun moods(@Body choice: JsonObject): Response<CatalogPage>

    @GET("stats")
    suspend fun stats(): CatalogStatsResponse
}

internal class CatalogStatsResponse(
    @SerializedName("stats") val stats: CatalogStats,
)

internal class CatalogStats(
    @SerializedName("catalogTotal") val catalogTotal: Int,
)
