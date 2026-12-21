package com.niks0n.movieforevening.data.catalog

import androidx.annotation.Keep
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.niks0n.movieforevening.model.ContentType
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.ProductionRegion
import com.niks0n.movieforevening.model.SeriesInfo
import okhttp3.ResponseBody
import retrofit2.Converter
import retrofit2.Retrofit
import java.io.Reader
import java.lang.reflect.Type

internal object CloudflareResponse : Converter.Factory() {
    private val gson = Gson()

    override fun responseBodyConverter(
        type: Type,
        annotations: Array<out Annotation>,
        retrofit: Retrofit,
    ): Converter<ResponseBody, CatalogPage>? {
        if (type != CatalogPage::class.java) return null
        return Converter { body -> body.charStream().use(::parse) }
    }

    @Keep
    private class Page(
        val movies: List<Card?>?,
        val nextCursor: String?,
        val hasMore: Boolean?,
        val demo: Boolean,
    )

    @Keep
    internal class Card(
        val id: String?,
        val title: String?,
        val englishTitle: String?,
        val description: String?,
        val year: Int,
        val minutes: Int,
        val genres: List<String?>?,
        val countries: List<String>?,
        val productionRegions: List<String?>?,
        val type: String?,
        val poster: String?,
        val imdbRating: Double?,
        val ageRating: Int?,
        val grossUsd: Long?,
        val series: SeriesInfo?,
    ) {
        fun movie(testData: Boolean): Movie? {
            val kind = type?.let(ContentType::fromApi) ?: return null
            if (kind.episodic != (series != null)) return null
            val regions = productionRegions.orEmpty().mapNotNull { name ->
                ProductionRegion.entries.find { it.name == name }
            }.toSet()
            return Movie(
                id = id ?: return null,
                title = title?.trim() ?: return null,
                englishTitle = englishTitle?.trim()?.takeIf(String::isNotEmpty),
                year = year,
                minutes = minutes,
                genres = genres.orEmpty().filterNotNull(),
                description = description.orEmpty(),
                poster = poster?.takeIf { it.startsWith("https://") && it.length < 2048 },
                imdbRating = imdbRating,
                ageRating = ageRating,
                grossUsd = grossUsd,
                type = kind,
                isSeries = kind.episodic,
                series = series,
                productionRegions = regions.ifEmpty { null },
                testData = testData,
            ).takeIf(Movie::isValid)
        }
    }

    fun parse(reader: Reader): CatalogPage {
        val page = try {
            gson.fromJson(reader, Page::class.java)
        } catch (_: JsonParseException) {
            throw CatalogError(CatalogIssue.CATALOG_RESPONSE)
        }
        val raw = page?.movies ?: throw CatalogError(CatalogIssue.CATALOG_RESPONSE)
        val movies = raw.mapNotNull { it?.movie(page.demo) }.distinctBy { it.id }
        if (raw.size > ONLINE_BATCH_SIZE || (raw.isNotEmpty() && movies.isEmpty())) {
            throw CatalogError(CatalogIssue.CATALOG_RESPONSE)
        }
        val cursor = page.nextCursor?.takeIf { it.isNotBlank() && it.length <= 80 }
        if (page.hasMore == true && cursor == null) throw CatalogError(CatalogIssue.CATALOG_RESPONSE)
        return CatalogPage(movies, cursor.takeUnless { page.hasMore == false })
    }
}
