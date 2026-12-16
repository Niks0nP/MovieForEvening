package com.niks0n.movieforevening.data.catalog

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Mood
import com.niks0n.movieforevening.model.Selection
import java.net.ConnectException
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

/** One instance per pool so a language change never invalidates its cursor. */
internal class CloudflareCatalog(
    text: (Int) -> String,
    language: String,
    private val mood: Mood? = null,
) : MovieCatalog {
    private val language = if (language == "ru") "ru" else "en"
    private val endpoint = if (mood == null) "movies" else "moods"
    private val genres = mapOf(
        text(R.string.api_genre_comedy) to "comedy",
        text(R.string.api_genre_scifi) to "sci-fi",
        text(R.string.api_genre_drama) to "drama",
        text(R.string.api_genre_romance) to "romance",
        text(R.string.api_genre_mystery) to "mystery",
        text(R.string.api_genre_adventure) to "adventure",
        text(R.string.api_genre_thriller) to "thriller",
    )

    internal fun request(selection: Selection, cursor: String?) = JsonObject().apply {
        addProperty("limit", ONLINE_BATCH_SIZE)
        addProperty("language", language)
        cursor?.let { addProperty("cursor", it) }
        if (mood != null) {
            addProperty("mood", mood.name.lowercase())
            return@apply
        }

        val filters = selection.filters
        if (selection.genres.isNotEmpty()) {
            val codes = JsonArray()
            selection.genres.forEach { codes.add(genres.getValue(it)) }
            add("genres", codes)
        }
        if (filters.regions.isNotEmpty()) {
            val regions = JsonArray()
            filters.regions.forEach { regions.add(it.name) }
            add("regions", regions)
        }
        filters.contentType?.let { addProperty("contentType", it.apiValue) }
        if (filters.contentType == null) addProperty("includeSeries", true)
        if (filters.completedOnly) addProperty("completedOnly", true)
        if (filters.miniSeriesOnly) addProperty("miniSeriesOnly", true)
        addProperty("minMinutes", selection.minMovieMinutes)
        addProperty("maxMinutes", selection.maxMinutes)
        filters.minImdb?.let { addProperty("minImdb", it) }
        filters.yearFrom?.let { addProperty("yearFrom", it) }
        filters.yearTo?.let { addProperty("yearTo", it) }
        filters.maxAge?.let { addProperty("maxAge", it) }
        filters.minGrossUsd?.let { addProperty("minGrossUsd", it) }
    }

    override suspend fun load(selection: Selection, cursor: String?): CatalogPage = withContext(Dispatchers.IO) {
        val payload = request(selection, cursor).toString().toByteArray(Charsets.UTF_8)
        try {
            fetch(payload)
        } catch (_: ConnectException) {
            // Wi-Fi can briefly have no route after wake-up. Retry only connection setup, once.
            delay(450.milliseconds)
            fetch(payload)
        }
    }

    private fun fetch(payload: ByteArray): CatalogPage {
        val connection = URL("$BASE_URL/$endpoint").openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 14_000
            connection.instanceFollowRedirects = false
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setFixedLengthStreamingMode(payload.size)
            connection.outputStream.use { it.write(payload) }
            return when (val status = connection.responseCode) {
                200 -> connection.inputStream.bufferedReader(Charsets.UTF_8).use { CloudflareResponse.parse(it) }
                429 -> throw CatalogError(CatalogIssue.QUOTA)
                else -> throw CatalogError(CatalogIssue.HTTP, status)
            }
        } finally {
            connection.disconnect()
        }
    }

    internal companion object {
        const val BASE_URL = "https://glyanem-api.nikita-niko40.workers.dev/v1"
    }
}
