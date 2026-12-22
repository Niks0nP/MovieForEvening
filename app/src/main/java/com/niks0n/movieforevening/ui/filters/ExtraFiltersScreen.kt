package com.niks0n.movieforevening.ui.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.model.MovieFilters
import com.niks0n.movieforevening.model.Selection
import com.niks0n.movieforevening.ui.ScreenPreview
import com.niks0n.movieforevening.ui.components.Action
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.CatalogIllustration
import com.niks0n.movieforevening.ui.components.CatalogNotice
import com.niks0n.movieforevening.ui.components.TopBar
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption
import java.time.Year
import kotlinx.coroutines.launch

@Composable
internal fun ExtraFiltersScreen(
    modifier: Modifier = Modifier,
    selection: Selection,
    draft: MovieFilters,
    online: Boolean,
    onChange: (MovieFilters) -> Unit,
    onBack: () -> Unit,
    onApply: () -> Unit,
) {
    val currentYear = Year.now().value
    val error = draft.yearError(currentYear)
    val focus = LocalFocusManager.current
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()

    Column(modifier) {
        TopBar(
            label = stringResource(R.string.filters),
            titleStyle = filterHeading,
            back = onBack
        ) {
            TextButton(
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                onClick = {
                    focus.clearFocus()
                    onChange(MovieFilters.defaults(online))
                    scope.launch { scroll.animateScrollTo(0) }
                }) {
                Text(
                    text = stringResource(R.string.reset),
                    style = filterControl.copy(fontSize = 15.sp),
                    color = appColors.secondary
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .padding(top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column { ContentTypeOptions(draft, online, onChange) }
            Column { RegionOptions(draft, onChange) }
            Column { RatingOptions(draft, online, onChange) }
            Column { YearOptions(draft, currentYear, error, onChange) }
            Column { AgeOptions(draft, onChange) }
            if (!draft.seriesOnly) Column { GrossOptions(draft, onChange) }
        }

        val samples = if (online) emptyList() else LocalMovieText.current.samples.movies
        val count = if (online) null else samples.count(selection.copy(filters = draft)::allows)

        val note = when {
            error != null -> stringResource(R.string.check_year)
            count == null -> null
            count == 0 -> stringResource(R.string.demo_no_results)
            else -> stringResource(R.string.demo_results, count, samples.size)
        }

        if (note != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (error == null && count == 0) {
                    CatalogIllustration(CatalogNotice.EMPTY, Modifier.size(50.dp, 40.dp))
                }
                Text(
                    text = note,
                    style = caption,
                    textAlign = TextAlign.Center,
                    color = if (error != null || count == 0) appColors.error else appColors.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Action(
            text = stringResource(R.string.apply),
            icon = AppIcons.Check,
            enabled = error == null
        ) {
            focus.clearFocus()
            onApply()
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Preview(locale = "ru")
@Composable
private fun ExtraFiltersScreenPreview() {
    ScreenPreview(Page.EXTRA_FILTERS) { frame ->
        val selection = Selection()
        ExtraFiltersScreen(
            modifier = frame,
            selection = selection,
            draft = selection.filters,
            online = true,
            onChange = {},
            onBack = {},
            onApply = {},
        )
    }
}
