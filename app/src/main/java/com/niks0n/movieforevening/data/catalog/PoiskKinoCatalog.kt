package com.niks0n.movieforevening.data.catalog

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.niks0n.movieforevening.model.ContentType
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.Selection
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PoiskKinoCatalog(private val token: String) : MovieCatalog {
    override suspend fun load(selection: Selection, cursor: String?) = withContext(Dispatchers.IO) {
        val connection = URL(urlFor(selection, cursor)).openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 14_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("X-API-KEY", token)
            connection.setRequestProperty("Accept", "application/json")
            when (val status = connection.responseCode) {
                200 -> connection.inputStream.bufferedReader().use { parse(it.readText()) }
                401 -> throw CatalogError(CatalogIssue.INVALID_KEY)
                403, 429 -> throw CatalogError(CatalogIssue.QUOTA)
                else -> throw CatalogError(CatalogIssue.HTTP, status)
            }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        internal fun urlFor(selection: Selection, cursor: String? = null): String {
            val filters = selection.filters
            val params = mutableListOf("limit" to ONLINE_BATCH_SIZE.toString(),
                "votes.kp" to "1000-100000000", "notNullFields" to "name",
                "notNullFields" to "poster.url", "notNullFields" to "description")
            filters.contentType?.let { params += "type" to it.apiValue }
            if (!filters.includesEpisodes) params += "status" to "completed"
            when (filters.contentType) {
                ContentType.MOVIE -> params += "movieLength" to "${selection.minMovieMinutes}-${selection.maxMinutes}"
                ContentType.CARTOON -> params += "movieLength" to "1-${selection.maxMinutes}"
                ContentType.SERIES, ContentType.ANIMATED_SERIES ->
                    params += "seriesLength" to "1-${selection.maxMinutes}"
                // Anime and mixed searches can contain both films and series. MoviePool
                // checks the appropriate duration after decoding each title.
                ContentType.ANIME, null -> Unit
            }
            filters.minKp?.let { params += "rating.kp" to "$it-10" }
            filters.minImdb?.let { params += "rating.imdb" to "$it-10" }
            if (filters.yearFrom != null || filters.yearTo != null) {
                val from = filters.yearFrom ?: 1880
                val to = filters.yearTo ?: java.time.Year.now().value
                params += "year" to if (from == to) "$from" else "$from-$to"
            }
            filters.maxAge?.let { params += "ageRating" to if (it == 0) "0" else "0-$it" }
            filters.minGrossUsd?.let { params += "fees.world.value" to "$it-999999999999" }
            // Repeated plain values mean OR. A '+' prefix would require every selected genre.
            selection.genres.forEach { params += "genres.name" to it.lowercase() }
            listOf("id", "name", "enName", "year", "movieLength", "genres", "countries", "description", "poster", "rating",
                "ageRating", "type", "isSeries", "seriesLength", "fees")
                .forEach { params += "selectFields" to it }
            if (cursor != null) params += "next" to cursor
            val base = "https://api.poiskkino.dev/v1.5/movie?" +
                params.joinToString("&") { (k, v) -> "$k=${URLEncoder.encode(v, "UTF-8")}" }
            if (filters.regions.isEmpty()) return base

            val countries = ProductionCountries.names(filters.regions).joinToString("") {
                "&countries.name=${URLEncoder.encode(it, "UTF-8")}"
            }
            // Never truncate a region. For long URLs MoviePool filters complete pages locally.
            return if (base.length + countries.length <= 7600) base + countries else base
        }

        internal fun parse(json: String): CatalogPage {
            val response = JsonParser.parseString(json).asJsonObject
            val docs = response.getAsJsonArray("docs") ?: throw CatalogError(CatalogIssue.CATALOG_RESPONSE)
            val movies = docs.mapNotNull { item ->
                runCatching {
                    val doc = item.asJsonObject
                    val type = doc.string("type")?.let { ContentType.fromApi(it) ?: return@mapNotNull null }
                    val seriesMinutes = doc.minutes("seriesLength")
                    val filmMinutes = doc.minutes("movieLength")
                    val episodic = type?.episodic == true || doc.string("isSeries") == "true" ||
                        (type == ContentType.ANIME && filmMinutes == null && seriesMinutes != null)
                    val ratings = doc.child("rating")
                    val world = doc.child("fees")?.child("world")
                    val genres = doc["genres"]?.takeIf { it.isJsonArray }?.asJsonArray?.mapNotNull {
                        if (it.isJsonObject) it.asJsonObject.string("name")?.replaceFirstChar(Char::uppercase) else null
                    }.orEmpty().take(10)
                    Movie(
                        id = "kp:" + doc["id"].asLong,
                        title = doc.string("name") ?: return@mapNotNull null,
                        englishTitle = doc.string("enName")?.take(256),
                        year = doc["year"].asInt,
                        minutes = (if (episodic) seriesMinutes ?: filmMinutes else filmMinutes) ?: return@mapNotNull null,
                        genres = genres,
                        productionRegions = doc["countries"]?.takeIf { it.isJsonArray }?.asJsonArray
                            ?.mapNotNull { country ->
                                country.takeIf { it.isJsonObject }?.asJsonObject?.string("name")
                                    ?.let(ProductionCountries::region)
                            }?.toSet()?.ifEmpty { null },
                        description = doc.string("description")?.take(1800).orEmpty(),
                        poster = doc["poster"]?.takeIf { it.isJsonObject }?.asJsonObject
                            ?.let { it.string("url") ?: it.string("previewUrl") }?.takeIf { it.startsWith("https://") },
                        rating = ratings?.score("kp"),
                        imdbRating = ratings?.score("imdb"),
                        type = type ?: if (episodic) ContentType.SERIES else ContentType.MOVIE,
                        isSeries = episodic,
                        ageRating = doc.string("ageRating")?.removeSuffix("+")?.toIntOrNull()?.takeIf { it in 0..21 },
                        grossUsd = world?.takeIf { it.string("currency")?.uppercase() in setOf("$", "USD", "US$") }
                            ?.string("value")?.toLongOrNull()?.takeIf { it > 0 },
                    ).takeIf(Movie::isValid)
                }.getOrNull()
            }.distinctBy { it.id }
            val next = response.string("next")?.takeUnless { response.string("hasNext") == "false" }
            return CatalogPage(movies, next)
        }

        private fun JsonObject.child(key: String) = get(key)?.takeIf { it.isJsonObject }?.asJsonObject

        private fun JsonObject.minutes(key: String) = string(key)?.toIntOrNull()?.takeIf { it > 0 }

        private fun JsonObject.score(key: String) =
            string(key)?.toDoubleOrNull()?.takeIf { it > 0 && it <= 10 }

        private fun JsonObject.string(key: String) =
            get(key)?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf(String::isNotEmpty)
    }
}
