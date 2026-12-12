package com.niks0n.movieforevening

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.ui.theme.*
import kotlinx.coroutines.launch
import java.time.Year
import kotlin.math.roundToInt

private val grossOptions = listOf(10L, 50L, 100L, 500L, 1000L).map { it * 1_000_000 }
@Composable
private fun Long.grossThreshold() = if (this == 1_000_000_000L) stringResource(R.string.gross_billion)
    else stringResource(R.string.gross_millions, this / 1_000_000)

@Composable
private fun MovieFilters.summary(): String {
    val text = LocalMovieText.current
    val entries = mutableListOf(stringResource(contentType?.label ?: R.string.type_any))
    minKp?.let { entries += stringResource(R.string.summary_kp, text.threshold(it)) }
    minImdb?.let { entries += stringResource(R.string.summary_imdb, text.threshold(it)) }
    when {
        yearFrom != null && yearFrom == yearTo -> entries += yearFrom.toString()
        yearFrom != null && yearTo != null -> entries += stringResource(R.string.summary_years, yearFrom, yearTo)
        yearFrom != null -> entries += stringResource(R.string.summary_from_year, yearFrom)
        yearTo != null -> entries += stringResource(R.string.summary_to_year, yearTo)
    }
    maxAge?.let { entries += stringResource(R.string.summary_age, it) }
    minGrossUsd?.let { entries += stringResource(R.string.summary_gross, it.grossThreshold().replace(' ', '\u202f')) }
    return entries.joinToString(stringResource(R.string.meta_separator))
}

@Composable
internal fun MoreFiltersRow(filters: MovieFilters, edit: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Lilac.copy(.12f))
        .clickable(onClick = edit).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(AppIcons.Tune, null, tint = Lilac)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(stringResource(R.string.more_filters), style = control, color = Lilac)
            Text(filters.summary(), style = caption, color = Paper)
        }
        Icon(AppIcons.ChevronRight, null, tint = Lilac, modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun ExtraFilters(vm: EveningModel, modifier: Modifier, back: () -> Unit) {
    val draft = vm.filterDraft
    val currentYear = Year.now().value
    val error = draft.yearError(currentYear)
    val focus = LocalFocusManager.current
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    Column(modifier) {
        TopBar(stringResource(R.string.filters), back) {
            TextButton(onClick = {
                focus.clearFocus()
                vm.filterDraft = MovieFilters()
                scope.launch { scroll.animateScrollTo(0) }
            }) { Text(stringResource(R.string.reset), style = control.copy(fontSize = 15.sp), color = Lilac) }
        }
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(top = 12.dp, bottom = 16.dp)) {
            SectionTitle(stringResource(R.string.content_type))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Choice(stringResource(R.string.type_any), draft.contentType == null, horizontalPadding = 9.dp) {
                    vm.filterDraft = draft.copy(contentType = null)
                }
                ContentType.entries.forEach { type ->
                    Choice(stringResource(type.label), draft.contentType == type, horizontalPadding = 9.dp) {
                        vm.filterDraft = draft.copy(contentType = type)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionTitle(stringResource(R.string.minimum_rating))
            Column(Modifier.fillMaxWidth().background(Tile, RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp)) {
                RatingControl(stringResource(R.string.kinopoisk), draft.minKp) { vm.filterDraft = draft.copy(minKp = it) }
                HorizontalDivider(color = Raised)
                RatingControl(stringResource(R.string.imdb), draft.minImdb) { vm.filterDraft = draft.copy(minImdb = it) }
            }

            Spacer(Modifier.height(20.dp))
            SectionTitle(stringResource(R.string.release_year))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                YearField(stringResource(R.string.year_from), draft.yearFrom, 1880, Modifier.weight(1f), false) {
                    vm.filterDraft = draft.copy(yearFrom = it)
                }
                YearField(stringResource(R.string.year_to), draft.yearTo, currentYear, Modifier.weight(1f), true) {
                    vm.filterDraft = draft.copy(yearTo = it)
                }
            }
            val yearHint = when (error) {
                null -> stringResource(R.string.year_single_hint)
                R.string.year_out_of_range -> stringResource(error, currentYear)
                else -> stringResource(error)
            }
            Text(yearHint,
                Modifier.padding(top = 7.dp), style = caption, color = if (error == null) Muted else Coral)

            Spacer(Modifier.height(20.dp))
            SectionTitle(stringResource(R.string.age_limit), stringResource(R.string.age_limit_hint))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Choice(stringResource(R.string.age_any), draft.maxAge == null) { vm.filterDraft = draft.copy(maxAge = null) }
                listOf(0, 6, 12, 16, 18).forEach { age ->
                    Choice(stringResource(R.string.age_value, age), draft.maxAge == age) { vm.filterDraft = draft.copy(maxAge = age) }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionTitle(stringResource(R.string.box_office), stringResource(R.string.box_office_hint))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Choice(stringResource(R.string.box_office_any), draft.minGrossUsd == null) { vm.filterDraft = draft.copy(minGrossUsd = null) }
                grossOptions.forEach { amount ->
                    Choice(amount.grossThreshold(), draft.minGrossUsd == amount) {
                        vm.filterDraft = draft.copy(minGrossUsd = amount)
                    }
                }
            }
            if (draft.minGrossUsd != null) {
                Text(stringResource(R.string.missing_gross_hint),
                    Modifier.padding(top = 6.dp), color = Muted, style = caption)
            }
        }
        val selection = vm.selection.copy(filters = draft)
        val samples = LocalMovieText.current.samples.movies
        val count = if (vm.configured) null else samples.count(selection::allows)
        val note = when {
            error != null -> stringResource(R.string.check_year)
            count == null -> null
            count == 0 -> stringResource(R.string.demo_no_results)
            else -> stringResource(R.string.demo_results, count, samples.size)
        }
        if (note != null) {
            Text(note, Modifier.fillMaxWidth().padding(top = 8.dp), style = caption,
                textAlign = TextAlign.Center, color = if (error != null || count == 0) Coral else Muted)
        }
        Spacer(Modifier.height(10.dp))
        Action(stringResource(R.string.apply), AppIcons.Check, enabled = error == null) {
            focus.clearFocus()
            vm.applyFilters()
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SectionTitle(title: String, hint: String? = null) {
    Text(title, Modifier.semantics { heading() }, style = subheading)
    if (hint != null) Text(hint, Modifier.padding(top = 3.dp), style = caption, color = Muted)
    Spacer(Modifier.height(7.dp))
}

@Composable
private fun RatingControl(name: String, rating: Double?, onRating: (Double?) -> Unit) {
    val label = stringResource(R.string.minimum_rating_accessibility, name)
    val value = rating?.let { stringResource(R.string.rating_min, LocalMovieText.current.threshold(it)) }
        ?: stringResource(R.string.rating_any)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), style = control)
        Text(value, style = control, color = Lilac)
    }
    Slider(
        value = rating?.toFloat() ?: 0f, valueRange = 0f..10f, steps = 19,
        onValueChange = { raw -> onRating(((raw * 2).roundToInt() / 2.0).takeIf { it > 0 }) },
        modifier = Modifier.fillMaxWidth().semantics {
            contentDescription = label
            stateDescription = value
        },
        colors = SliderDefaults.colors(thumbColor = Lilac, activeTrackColor = Lilac,
            inactiveTrackColor = Raised, activeTickColor = Ink.copy(.35f), inactiveTickColor = Muted.copy(.4f))
    )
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
