package com.niks0n.movieforevening.ui.filters

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.MovieFilters
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.control
import kotlin.math.roundToInt

@Composable
internal fun RatingOptions(
    draft: MovieFilters,
    online: Boolean,
    onChange: (MovieFilters) -> Unit,
) {
    SectionTitle(stringResource(R.string.minimum_rating))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(appColors.surfaceContainer, RoundedCornerShape(24.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        if (!online) {
            RatingControl(stringResource(R.string.kinopoisk), draft.minKp) { onChange(draft.copy(minKp = it)) }
            HorizontalDivider(color = appColors.outlineVariant)
        }
        RatingControl(stringResource(R.string.imdb), draft.minImdb) { onChange(draft.copy(minImdb = it)) }
    }
}

@Composable
private fun RatingControl(
    name: String,
    rating: Double?,
    onRating: (Double?) -> Unit,
) {
    val label = stringResource(R.string.minimum_rating_accessibility, name)
    val value = rating?.let { stringResource(R.string.rating_min, LocalMovieText.current.threshold(it)) }
        ?: stringResource(R.string.rating_any)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            modifier = Modifier.weight(1f),
            style = control,
        )
        Text(
            text = value,
            style = control,
            color = appColors.secondary,
        )
    }
    Slider(
        value = rating?.toFloat() ?: 0f,
        valueRange = 0f..10f,
        steps = 19,
        onValueChange = { raw -> onRating(((raw * 2).roundToInt() / 2.0).takeIf { it > 0 }) },
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = label
                stateDescription = value
            },
        colors = SliderDefaults.colors(
            thumbColor = appColors.secondary,
            activeTrackColor = appColors.secondary,
            inactiveTrackColor = appColors.outlineVariant,
            activeTickColor = appColors.onSecondary.copy(.35f),
            inactiveTickColor = appColors.onSurfaceVariant.copy(.4f),
        ),
    )
}
