package com.niks0n.movieforevening.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.CinemaDuo
import com.niks0n.movieforevening.ui.components.FilmRow
import com.niks0n.movieforevening.ui.components.Hint
import com.niks0n.movieforevening.ui.components.MovieDetails
import com.niks0n.movieforevening.ui.components.RoundIcon
import com.niks0n.movieforevening.ui.components.Title
import com.niks0n.movieforevening.ui.components.TopBar
import com.niks0n.movieforevening.ui.components.behindDetails
import com.niks0n.movieforevening.ui.theme.appColors

@Composable
internal fun HistoryScreen(
    history: List<Movie>,
    onForget: (Movie) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by remember { mutableStateOf<Movie?>(null) }

    Column(
        modifier = modifier.behindDetails(selected != null),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TopBar(
            label = stringResource(R.string.saved_titles),
            back = onBack,
        )
        if (history.isEmpty()) {
            Spacer(Modifier.weight(1f))
            CinemaDuo(Modifier.height(156.dp))
            Title(stringResource(R.string.nothing_saved))
            Hint(stringResource(R.string.saved_hint))
            Spacer(Modifier.weight(1.6f))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
            ) {
                items(history, key = Movie::id) { movie ->
                    FilmRow(
                        movie = movie,
                        modifier = Modifier.animateItem(),
                        open = { selected = movie },
                    ) {
                        RoundIcon(
                            icon = AppIcons.Bookmark,
                            label = stringResource(R.string.unsave),
                            tint = appColors.primary,
                        ) { onForget(movie) }
                    }
                }
            }
        }
    }
    selected?.let { MovieDetails(it) { selected = null } }
}
