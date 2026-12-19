package com.niks0n.movieforevening

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.network.NetworkFetcher
import com.niks0n.movieforevening.data.network.MovieNetwork
import com.niks0n.movieforevening.data.network.RetrofitPosterClient

class GlyanemApplication : Application(), SingletonImageLoader.Factory {
    @OptIn(ExperimentalCoilApi::class)
    override fun newImageLoader(context: Context): ImageLoader {
        val posters = NetworkFetcher.Factory(
            networkClient = { RetrofitPosterClient(MovieNetwork.shared.posters) },
        )

        return ImageLoader.Builder(context)
            .components { add(posters) }
            .build()
    }
}
