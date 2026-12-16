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
import com.niks0n.movieforevening.ui.theme.Coral
import com.niks0n.movieforevening.ui.theme.Muted
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control

@Composable
internal fun YearOptions(draft: MovieFilters, currentYear: Int, error: YearError?, onChange: (MovieFilters) -> Unit) {
    SectionTitle(stringResource(if (draft.seriesOnly) R.string.series_start_year else R.string.release_year))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        YearField(stringResource(R.string.year_from), draft.yearFrom, 1880, Modifier.weight(1f), false) {
            onChange(draft.copy(yearFrom = it))
        }
        YearField(stringResource(R.string.year_to), draft.yearTo, currentYear, Modifier.weight(1f), true) {
            onChange(draft.copy(yearTo = it))
        }
    }
    val yearHint = when (error) {
        null -> stringResource(R.string.year_single_hint)
        YearError.OUT_OF_RANGE -> stringResource(R.string.year_out_of_range, currentYear)
        YearError.REVERSED -> stringResource(R.string.year_reversed)
    }
    Text(yearHint,
        Modifier.padding(top = 7.dp), style = caption, color = if (error == null) Muted else Coral)
}

@Composable
private fun YearField(
    label: String, year: Int?, example: Int, modifier: Modifier, last: Boolean, change: (Int?) -> Unit,
) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = year?.toString().orEmpty(),
        onValueChange = { input ->
            if (input.length <= 4 && input.all { it in '0'..'9' }) change(input.toIntOrNull())
        },
        label = { Text(label) }, placeholder = { Text(example.toString()) },
        modifier = modifier, shape = RoundedCornerShape(18.dp), singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number,
            imeAction = if (last) ImeAction.Done else ImeAction.Next),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        textStyle = control
    )
}
