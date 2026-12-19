package com.niks0n.movieforevening.data.network

import com.niks0n.movieforevening.data.catalog.CloudflareResponse
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

internal class MovieNetwork(baseUrl: String) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(14, TimeUnit.SECONDS)
        .build()

    // Both clients share a connection pool. Only the image CDN may redirect requests.
    private val catalogClient = client.newBuilder()
        .followRedirects(false)
        .retryOnConnectionFailure(false)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(catalogClient)
        .addConverterFactory(CloudflareResponse)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val catalog: CatalogApi = retrofit.create(CatalogApi::class.java)
    val posters: PosterApi = retrofit.newBuilder()
        .client(client)
        .build()
        .create(PosterApi::class.java)

    companion object {
        val shared by lazy { MovieNetwork("https://glyanem-api.nikita-niko40.workers.dev/v1/") }
    }
}
