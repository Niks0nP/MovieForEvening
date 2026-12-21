package com.niks0n.movieforevening.data.network

import androidx.annotation.Keep
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName
import com.niks0n.movieforevening.data.catalog.CatalogPage
import com.niks0n.movieforevening.data.catalog.CloudflareResponse
import com.niks0n.movieforevening.model.TitleDetails
import com.niks0n.movieforevening.model.TitleInfo
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

internal interface CatalogApi {
    @Headers("Accept: application/json")
    @POST("movies")
    suspend fun movies(@Body filters: JsonObject): Response<CatalogPage>

    @Headers("Accept: application/json")
    @POST("moods")
    suspend fun moods(@Body choice: JsonObject): Response<CatalogPage>

    @GET("stats")
    suspend fun stats(): CatalogStatsResponse

    @GET("movies/{id}?extended=1")
    suspend fun details(@Path("id") id: String, @Query("language") language: String): TitleResponse
}

@Keep
internal class TitleResponse(
    val movie: CloudflareResponse.Card?,
    val details: TitleInfo?,
) {
    fun forId(id: String): TitleDetails? {
        val card = movie ?: return null
        val title = card.movie(testData = false)?.takeIf { it.id == id } ?: return null
        return TitleDetails(title, card.countries.orEmpty(), details ?: return null)
    }
}

internal class CatalogStatsResponse(
    @SerializedName("stats") val stats: CatalogStats,
)

internal class CatalogStats(
    @SerializedName("catalogTotal") val catalogTotal: Int,
)
