package com.niks0n.movieforevening.ui.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.MovieFilters
import com.niks0n.movieforevening.model.YearError
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control

@Composable
internal fun YearOptions(
    draft: MovieFilters,
    currentYear: Int,
    error: YearError?,
    onChange: (MovieFilters) -> Unit,
) {
    SectionTitle(
        title = stringResource(if (draft.seriesOnly) R.string.series_start_year else R.string.release_year),
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        YearField(
            label = stringResource(R.string.year_from),
            year = draft.yearFrom,
            example = 1880,
            modifier = Modifier.weight(1f),
            last = false,
        ) {
            onChange(draft.copy(yearFrom = it))
        }
        YearField(
            label = stringResource(R.string.year_to),
            year = draft.yearTo,
            example = currentYear,
            modifier = Modifier.weight(1f),
            last = true,
        ) {
            onChange(draft.copy(yearTo = it))
        }
    }
    val yearHint = when (error) {
        null -> stringResource(R.string.year_single_hint)
        YearError.OUT_OF_RANGE -> stringResource(R.string.year_out_of_range, currentYear)
        YearError.REVERSED -> stringResource(R.string.year_reversed)
    }
    Text(
        text = yearHint,
        modifier = Modifier.padding(top = 7.dp),
        style = caption,
        color = if (error == null) appColors.onSurfaceVariant else appColors.error,
    )
}

@Composable
private fun YearField(
    label: String,
    year: Int?,
    example: Int,
    modifier: Modifier,
    last: Boolean,
    change: (Int?) -> Unit,
) {
    val focus = LocalFocusManager.current

    OutlinedTextField(
        value = year?.toString().orEmpty(),
        onValueChange = { input ->
            if (input.length <= 4 && input.all { it in '0'..'9' }) change(input.toIntOrNull())
        },
        label = { Text(label) },
        placeholder = { Text(example.toString()) },
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = if (last) ImeAction.Done else ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        textStyle = control,
    )
}
