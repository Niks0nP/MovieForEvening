package com.niks0n.movieforevening.data.network

import okhttp3.Headers
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.HeaderMap
import retrofit2.http.Streaming
import retrofit2.http.Url

internal interface PosterApi {
    @Streaming
    @GET
    suspend fun poster(
        @Url url: String,
        @HeaderMap headers: Headers,
    ): Response<ResponseBody>
}
