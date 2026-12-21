package com.niks0n.movieforevening

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.network.NetworkFetcher
import com.niks0n.movieforevening.data.local.SavedDetails
import com.niks0n.movieforevening.data.local.SavedPosters
import com.niks0n.movieforevening.data.network.MovieNetwork
import com.niks0n.movieforevening.data.network.RetrofitPosterClient

class GlyanemApplication : Application(), SingletonImageLoader.Factory {
    internal val savedPosters by lazy { SavedPosters(this) }
    internal val savedDetails by lazy { SavedDetails(this, savedPosters) }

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
