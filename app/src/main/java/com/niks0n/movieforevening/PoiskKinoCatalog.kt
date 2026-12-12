package com.niks0n.movieforevening

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection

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
                401 -> throw CatalogError("Ключ ПоискКино не подошёл. Проверьте его в настройках.")
                403, 429 -> throw CatalogError("ПоискКино ограничил доступ. Проверьте ключ и лимит запросов.")
                else -> throw CatalogError("ПоискКино вернул ошибку HTTP $status. Попробуйте позже.")
            }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        internal fun urlFor(selection: Selection, cursor: String? = null): String {
            val params = mutableListOf("limit" to ONLINE_BATCH_SIZE.toString(), "type" to "movie", "status" to "completed",
                "rating.kp" to "6.5-10", "votes.kp" to "1000-100000000",
                "movieLength" to "65-${selection.maxMinutes}", "notNullFields" to "name",
                "notNullFields" to "poster.url", "notNullFields" to "description")
            // Repeated plain values mean OR. A '+' prefix would require every selected genre.
            selection.genres.forEach { params += "genres.name" to it.lowercase() }
            listOf("id", "name", "year", "movieLength", "genres", "description", "poster", "rating")
                .forEach { params += "selectFields" to it }
            if (cursor != null) params += "next" to cursor
            return "https://api.poiskkino.dev/v1.5/movie?" +
                params.joinToString("&") { (k, v) -> "$k=${URLEncoder.encode(v, "UTF-8")}" }
        }

        internal fun parse(json: String): CatalogPage {
            val response = JsonParser.parseString(json).asJsonObject
            val docs = response.getAsJsonArray("docs") ?: throw CatalogError("Не удалось прочитать ответ ПоискКино.")
            val movies = docs.mapNotNull { item ->
                runCatching {
                    val doc = item.asJsonObject
                    val genres = doc["genres"]?.takeIf { it.isJsonArray }?.asJsonArray?.mapNotNull {
                        if (it.isJsonObject) it.asJsonObject.string("name")?.replaceFirstChar(Char::uppercase) else null
                    }.orEmpty().take(10)
                    Movie(
                        id = "kp:" + doc["id"].asLong,
                        title = doc.string("name") ?: return@mapNotNull null,
                        year = doc["year"].asInt,
                        minutes = doc["movieLength"].asInt,
                        genres = genres,
                        description = doc.string("description")?.take(1800).orEmpty(),
                        poster = doc["poster"]?.takeIf { it.isJsonObject }?.asJsonObject
                            ?.let { it.string("url") ?: it.string("previewUrl") }?.takeIf { it.startsWith("https://") },
                        rating = doc["rating"]?.takeIf { it.isJsonObject }?.asJsonObject?.string("kp")?.toDoubleOrNull(),
                    ).takeIf(Movie::isValid)
                }.getOrNull()
            }.distinctBy { it.id }
            if (movies.isEmpty() && docs.size() > 0) throw CatalogError("В ответе ПоискКино нет подходящих карточек.")
            val next = response.string("next")?.takeUnless { response.string("hasNext") == "false" }
            return CatalogPage(movies, next)
        }

        private fun JsonObject.string(key: String) =
            get(key)?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf(String::isNotEmpty)
    }
}
