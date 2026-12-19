package com.niks0n.movieforevening.data.network

import okhttp3.Headers
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.HeaderMap
import retrofit2.http.Streaming
import retrofit2.http.Url

private const val FullPoster = "https://image.tmdb.org/t/p/w500/"

internal fun thumbnailUrl(url: String): String =
    if (url.startsWith(FullPoster)) "https://image.tmdb.org/t/p/w185/" + url.removePrefix(FullPoster)
    else url

internal interface PosterApi {
    @Streaming
    @GET
    suspend fun poster(
        @Url url: String,
        @HeaderMap headers: Headers,
    ): Response<ResponseBody>
}
