package com.niks0n.movieforevening.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.local.SavedDetails
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.RelatedTitle
import com.niks0n.movieforevening.model.TitleDetails
import com.niks0n.movieforevening.model.TitleInfo
import com.niks0n.movieforevening.ui.PreviewTheme
import com.niks0n.movieforevening.ui.components.Action
import com.niks0n.movieforevening.ui.components.SeriesFacts
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.text.displayName
import com.niks0n.movieforevening.ui.text.facts
import com.niks0n.movieforevening.ui.text.genreNames
import com.niks0n.movieforevening.ui.text.label
import com.niks0n.movieforevening.ui.theme.Ink
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control
import com.niks0n.movieforevening.ui.theme.headline
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
internal fun SavedMovieContent(bookmark: Movie, store: SavedDetails, close: () -> Unit) {
    val language = LocalMovieText.current.locale.language
    var related by remember(bookmark.id) { mutableStateOf<RelatedTitle?>(null) }
    val id = related?.id ?: bookmark.id
    val bookmarkScroll = rememberScrollState()
    var bookmarkData by remember(bookmark.id, language) { mutableStateOf<TitleDetails?>(null) }
    val back: () -> Unit = { related = null }
    BackHandler(enabled = related != null, onBack = back)

    key(id, language) {
        var data by remember { mutableStateOf(bookmarkData?.takeIf { it.movie.id == id }) }
        var attempt by remember { mutableIntStateOf(0) }
        var loading by remember { mutableStateOf(data == null) }
        LaunchedEffect(attempt) {
            if (data != null) return@LaunchedEffect
            loading = true
            data = store.load(id, language)
            if (id == bookmark.id) bookmarkData = data
            loading = false
        }
        val movie = data?.movie ?: bookmark.takeIf { it.id == id }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(if (id == bookmark.id) bookmarkScroll else rememberScrollState())
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            DetailHeader(
                id = id,
                url = data?.info?.backdrop,
                poster = movie?.poster ?: related?.poster,
                store = store,
                back = back.takeIf { related != null },
                close = close,
            )
            Column(
                modifier = Modifier.padding(horizontal = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (movie != null) {
                    MovieSummary(movie, data)
                } else {
                    Text(related?.title.orEmpty(), style = headline)
                }
                if (loading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else if (data == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.details_unavailable),
                            style = caption,
                            color = appColors.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { attempt++ }) { Text(stringResource(R.string.retry)) }
                    }
                }
            }
            data?.let { full ->
                CreditSections(full, store)
                if (related == null && full.info.related.isNotEmpty()) {
                    RelatedTitles(full, store) { related = it }
                }
            }
            Box(modifier = Modifier.padding(horizontal = 22.dp)) {
                if (related == null) {
                    Action(text = stringResource(R.string.got_it), click = close)
                } else {
                    Action(text = stringResource(R.string.back), click = back)
                }
            }
        }
    }
}

@Composable
private fun MovieSummary(movie: Movie, data: TitleDetails?) {
    val text = LocalMovieText.current
    val locale = text.locale
    val info = data?.info
    val title = text.title(movie)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = headline)
        info?.originalTitle?.takeUnless { it.equals(title, ignoreCase = true) }?.let {
            Text(it, style = caption, color = appColors.onSurfaceVariant)
        }
        Text(
            text = listOfNotNull(
                stringResource(movie.kind.label),
                movie.facts(withRating = false),
                movie.ageRating?.let { stringResource(R.string.age_value, it) },
            ).joinToString(stringResource(R.string.meta_separator)),
            style = control.copy(fontSize = 16.sp),
            color = appColors.primary,
        )
        movie.genreNames().takeIf(String::isNotBlank)?.let {
            Text(it, style = caption, color = appColors.onSurfaceVariant)
        }
    }
    movie.series?.let { SeriesFacts(it) }
    movie.imdbRating?.let { score ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.score_imdb, String.format(locale, "%.1f", score)),
                style = control,
                color = Ink,
                modifier = Modifier
                    .background(Color(0xFFF6CA45), RoundedCornerShape(9.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
            info?.imdbVotes?.let { count ->
                Spacer(Modifier.width(10.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.details_votes, count.toInt(), NumberFormat.getIntegerInstance(locale).format(count),
                    ),
                    style = caption,
                    color = appColors.onSurfaceVariant,
                )
            }
        }
    }
    Text(
        text = text.description(movie).ifBlank { stringResource(R.string.missing_description) },
        style = MaterialTheme.typography.bodyMedium,
        lineHeight = 24.sp,
    )
    val countries = data?.countries.orEmpty().mapNotNull { code ->
        runCatching { Locale.Builder().setRegion(code).build().getDisplayCountry(locale) }
            .getOrNull()?.takeIf(String::isNotBlank)
    }
    val locations = countries.ifEmpty { movie.productionRegions.orEmpty().map { it.displayName() } }
    val date = info?.releaseDate?.let {
        runCatching { LocalDate.parse(it).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)) }
            .getOrNull()
    }
    val language = info?.originalLanguage?.let {
        Locale.forLanguageTag(it).getDisplayLanguage(locale).replaceFirstChar { c -> c.titlecase(locale) }
    }
    if (locations.isNotEmpty() || date != null || !language.isNullOrBlank()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (locations.isNotEmpty()) FactLine(stringResource(R.string.details_countries), locations.joinToString())
            if (date != null) FactLine(stringResource(R.string.details_release), date)
            if (!language.isNullOrBlank()) FactLine(stringResource(R.string.details_language), language)
        }
    }
    if (info?.budgetUsd != null || movie.grossUsd != null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(appColors.surfaceContainerHigh, RoundedCornerShape(18.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            info?.budgetUsd?.let { Money(stringResource(R.string.details_budget), it) }
            movie.grossUsd?.let { Money(stringResource(R.string.details_gross), it) }
        }
    }
}

@Composable
private fun FactLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, style = caption, color = appColors.onSurfaceVariant, modifier = Modifier.weight(0.42f))
        Text(value, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(0.58f))
    }
}

@Composable
private fun RowScope.Money(label: String, amount: Long) {
    val value = NumberFormat.getIntegerInstance(LocalMovieText.current.locale).format(amount)
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, style = caption, color = appColors.onSurfaceVariant)
        Text("$$value", style = MaterialTheme.typography.titleSmall)
    }
}

@Preview(locale = "ru")
@Composable
private fun SavedMovieSummaryPreview() {
    PreviewTheme {
        val movie = LocalMovieText.current.samples.movies.first()
        val details = TitleDetails(
            movie = movie,
            countries = listOf("US", "GB"),
            info = TitleInfo(originalLanguage = "en", imdbVotes = 120_000),
        )
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MovieSummary(movie, details)
        }
    }
}
