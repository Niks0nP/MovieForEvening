package com.niks0n.movieforevening.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.text.displayName
import com.niks0n.movieforevening.ui.text.facts
import com.niks0n.movieforevening.ui.text.genreNames
import com.niks0n.movieforevening.ui.text.label
import com.niks0n.movieforevening.ui.text.scores
import com.niks0n.movieforevening.ui.theme.Lilac
import com.niks0n.movieforevening.ui.theme.Lime
import com.niks0n.movieforevening.ui.theme.Muted
import com.niks0n.movieforevening.ui.theme.Tile
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control
import com.niks0n.movieforevening.ui.theme.headline
import java.text.NumberFormat
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MovieDetails(movie: Movie, dismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = state, containerColor = Tile) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
            .padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(LocalMovieText.current.title(movie), style = headline)
            Text(listOfNotNull(stringResource(movie.kind.label), movie.facts(withRating = false),
                movie.ageRating?.let { stringResource(R.string.age_value, it) })
                .joinToString(stringResource(R.string.meta_separator)), style = control.copy(fontSize = 16.sp), color = Lime)
            val regions = movie.productionRegions.orEmpty().map { it.displayName() }
            if (regions.isNotEmpty()) {
                Text(regions.joinToString(stringResource(R.string.meta_separator)), style = caption, color = Muted)
            }
            val scores = movie.scores()
            if (scores.isNotEmpty()) Text(scores, style = control)
            movie.grossUsd?.let { amount ->
                val value = NumberFormat.getIntegerInstance(LocalMovieText.current.locale).format(amount)
                Text(stringResource(R.string.worldwide_gross, value), style = caption, color = Muted)
            }
            Text(movie.genreNames(), style = control.copy(fontSize = 16.sp), color = Lilac)
            val description = LocalMovieText.current.description(movie)
            Text(
                description.ifBlank { stringResource(R.string.missing_description) },
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 24.sp,
            )
            if (movie.id.startsWith("sample:")) {
                Text(stringResource(R.string.estimated_figures), style = caption, color = Muted)
            }
            Action(stringResource(R.string.got_it)) { scope.launch { state.hide(); if (!state.isVisible) dismiss() } }
        }
    }
}
