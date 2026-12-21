package com.niks0n.movieforevening.ui.text

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.SeriesInfo
import com.niks0n.movieforevening.model.SeriesStatus

@Composable
private fun Double.scoreText() = String.format(LocalMovieText.current.locale, "%.1f", this)

@Composable
internal fun Movie.facts(withRating: Boolean = true, imdbOnly: Boolean = false): String {
    val duration = if (series?.estimatedRuntime == true) stringResource(R.string.estimated_minutes, durationText(minutes))
        else durationText(minutes)
    val score = when {
        !withRating -> null
        rating != null && !imdbOnly -> stringResource(R.string.score_kp, rating.scoreText())
        else -> imdbScore()
    }
    val runtime = if (episodic) stringResource(R.string.per_episode, duration) else duration
    val years = series?.endYear?.takeIf { it != year }?.let { stringResource(R.string.summary_years, year, it) }
        ?: year.toString()
    return listOfNotNull(years, runtime, score).joinToString(stringResource(R.string.meta_separator))
}

@Composable
internal fun SeriesInfo.statusText() = stringResource(when (status) {
    SeriesStatus.ENDED -> R.string.series_ended
    SeriesStatus.CANCELED -> R.string.series_canceled
    SeriesStatus.ONGOING -> R.string.series_ongoing
})

@Composable
private fun Movie.imdbScore() = imdbRating?.let {
    stringResource(if (testData) R.string.score_test else R.string.score_imdb, it.scoreText())
}

@Composable
internal fun Movie.scores() = listOfNotNull(
    rating?.let { stringResource(R.string.score_kp, it.scoreText()) },
    imdbScore(),
).joinToString(stringResource(R.string.meta_separator))

@Composable
internal fun Movie.genreNames(limit: Int = genres.size): String {
    val text = LocalMovieText.current
    return genres.take(limit).joinToString(stringResource(R.string.meta_separator), transform = text::genre)
}
