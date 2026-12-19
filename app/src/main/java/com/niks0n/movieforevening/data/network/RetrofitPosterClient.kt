package com.niks0n.movieforevening.data.network

import coil3.network.NetworkClient
import coil3.network.NetworkHeaders
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.network.NetworkResponseBody
import okhttp3.Headers

/** Leave cache validation and decoding to Coil, streaming the response only while it is in use. */
internal class RetrofitPosterClient(private val api: PosterApi) : NetworkClient {
    override suspend fun <T> executeRequest(
        request: NetworkRequest,
        block: suspend (NetworkResponse) -> T,
    ): T {
        require(request.method == "GET" && request.body == null)
        val headers = Headers.Builder()
        request.headers.asMap().forEach { (name, values) ->
            values.forEach { headers.add(name, it) }
        }

        val response = api.poster(
            url = request.url,
            headers = headers.build(),
        )
        val raw = response.raw()
        val received = NetworkHeaders.Builder()
        raw.headers.forEach { (name, value) -> received.add(name, value) }

        return (response.body() ?: response.errorBody()).use { body ->
            val result = NetworkResponse(
                code = response.code(),
                requestMillis = raw.sentRequestAtMillis,
                responseMillis = raw.receivedResponseAtMillis,
                headers = received.build(),
                body = body?.let { NetworkResponseBody(it.source()) },
                delegate = raw,
            )
            block(result)
        }
    }
}
