package com.niks0n.movieforevening.ui.recap

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.ui.components.Action
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.CatalogIllustration
import com.niks0n.movieforevening.ui.components.catalogNotice
import com.niks0n.movieforevening.ui.text.UserMessage
import com.niks0n.movieforevening.ui.text.localized
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.caption

@Composable
internal fun RecapActions(
    state: NextBatch,
    error: UserMessage?,
    solo: Boolean,
    demo: Boolean,
    onMore: () -> Unit,
    onFinish: () -> Unit,
) {
    val note = when {
        error != null -> error.localized()
        state == NextBatch.EXHAUSTED -> stringResource(if (demo) R.string.demo_exhausted else R.string.filters_exhausted)
        state == NextBatch.PEER_READY -> stringResource(R.string.partner_ready)
        state == NextBatch.AVAILABLE && !solo -> stringResource(R.string.load_both_hint)
        else -> null
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (note != null) {
            Row(
                modifier = Modifier.padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                error?.catalogNotice?.let {
                    CatalogIllustration(it, Modifier.size(75.dp, 60.dp))
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = note,
                    style = caption,
                    color = if (error != null) appColors.error else appColors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        when (state) {
            NextBatch.AVAILABLE, NextBatch.PEER_READY ->
                Action(
                    text = stringResource(if (error == null) R.string.load_more else R.string.retry),
                    icon = AppIcons.MovieFilter,
                    click = onMore,
                )
            NextBatch.LOADING, NextBatch.WAITING -> Row(
                modifier = Modifier.heightIn(min = 60.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(if (state == NextBatch.WAITING) R.string.waiting_for_other else R.string.loading_movies),
                )
            }
            NextBatch.EXHAUSTED, NextBatch.ENDED -> Unit
        }
        val onlyAction = state == NextBatch.EXHAUSTED || state == NextBatch.ENDED
        if (!onlyAction) Spacer(Modifier.height(10.dp))
        Action(
            text = stringResource(if (state == NextBatch.ENDED) R.string.go_home else R.string.finish_picking),
            main = onlyAction,
        ) {
            onFinish()
        }
    }
}
