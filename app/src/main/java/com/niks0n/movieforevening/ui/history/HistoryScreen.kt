package com.niks0n.movieforevening.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.local.SavedDetails
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.ScreenPreview
import com.niks0n.movieforevening.ui.components.Action
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.CinemaDuo
import com.niks0n.movieforevening.ui.components.FilmRow
import com.niks0n.movieforevening.ui.components.Hint
import com.niks0n.movieforevening.ui.components.MovieDetails
import com.niks0n.movieforevening.ui.components.RoundIcon
import com.niks0n.movieforevening.ui.components.Title
import com.niks0n.movieforevening.ui.components.TopBar
import com.niks0n.movieforevening.ui.components.behindDetails
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.control

@Composable
internal fun HistoryScreen(
    history: List<Movie>,
    onForget: (Set<String>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    savedDetails: SavedDetails? = null,
) {
    var details by remember { mutableStateOf<Movie?>(null) }
    var selectedIds by rememberSaveable { mutableStateOf<Set<String>?>(null) }
    val selection = selectedIds

    if (!LocalInspectionMode.current) {
        BackHandler(enabled = selection != null) { selectedIds = null }
    }

    Column(
        modifier = modifier.behindDetails(details != null),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HistoryTopBar(
            count = history.size,
            selectedCount = selection?.size,
            onBack = { if (selection == null) onBack() else selectedIds = null },
            onSelect = { all ->
                selectedIds = if (all) history.mapTo(mutableSetOf(), Movie::id) else emptySet()
            },
        )
        if (history.isEmpty()) {
            Spacer(Modifier.weight(1f))
            CinemaDuo(Modifier.height(156.dp))
            Title(stringResource(R.string.nothing_saved))
            Hint(stringResource(R.string.saved_hint))
            Spacer(Modifier.weight(1.6f))
        } else {
            Box {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(
                        top = 12.dp,
                        bottom = if (selection == null) 12.dp else 82.dp,
                    ),
                ) {
                    items(history, key = Movie::id) { movie ->
                        FilmRow(
                            movie = movie,
                            imdbOnly = true,
                            modifier = Modifier.animateItem(),
                            selected = selection?.contains(movie.id),
                            onClick = {
                                when {
                                    selection == null -> details = movie
                                    movie.id in selection -> selectedIds = selection - movie.id
                                    else -> selectedIds = selection + movie.id
                                }
                            },
                        ) {
                            RoundIcon(
                                icon = AppIcons.Bookmark,
                                label = stringResource(R.string.unsave),
                                tint = appColors.primary,
                            ) { onForget(setOf(movie.id)) }
                        }
                    }
                }
                if (selection != null) {
                    Column(modifier = Modifier.align(Alignment.BottomCenter)) {
                        Action(
                            text = stringResource(R.string.remove_selected),
                            icon = AppIcons.Trash,
                            enabled = selection.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = appColors.errorContainer,
                                contentColor = appColors.onErrorContainer,
                            ),
                        ) {
                            selectedIds = null
                            onForget(selection)
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }
    details?.let { movie ->
        MovieDetails(movie.copy(rating = null), savedDetails = savedDetails) { details = null }
    }
}

@Composable
private fun HistoryTopBar(
    count: Int,
    selectedCount: Int?,
    onBack: () -> Unit,
    onSelect: (all: Boolean) -> Unit,
) {
    TopBar(
        label = if (selectedCount == null) {
            stringResource(R.string.saved_titles)
        } else {
            stringResource(R.string.selected_count, selectedCount, count)
        },
        back = onBack,
    ) {
        if (selectedCount != null) {
            val allSelected = selectedCount == count
            TextButton(onClick = { onSelect(!allSelected) }) {
                Text(
                    text = stringResource(if (allSelected) R.string.deselect_all else R.string.select_all),
                    style = control.copy(fontSize = 15.sp),
                    color = appColors.secondary,
                )
            }
        } else if (count > 0) {
            RoundIcon(
                icon = AppIcons.Trash,
                label = stringResource(R.string.select_for_removal),
            ) { onSelect(false) }
        }
    }
}

@Preview(locale = "ru")
@Composable
private fun HistoryScreenPreview() {
    ScreenPreview(Page.HISTORY) { frame ->
        HistoryScreen(
            history = LocalMovieText.current.samples.movies.take(5),
            onForget = {},
            onBack = {},
            modifier = frame,
        )
    }
}
