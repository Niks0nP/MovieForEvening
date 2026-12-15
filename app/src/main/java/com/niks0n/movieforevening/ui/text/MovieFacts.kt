package com.niks0n.movieforevening.ui.text

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Movie

@Composable
private fun Double.scoreText() = String.format(LocalMovieText.current.locale, "%.1f", this)

@Composable
internal fun Movie.facts(withRating: Boolean = true): String {
    val duration = durationText(minutes)
    val score = when {
        !withRating -> null
        rating != null -> stringResource(R.string.score_kp, rating.scoreText())
        else -> imdbScore()
    }
    val runtime = if (episodic) stringResource(R.string.per_episode, duration) else duration
    return listOfNotNull(year.toString(), runtime, score).joinToString(stringResource(R.string.meta_separator))
}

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
