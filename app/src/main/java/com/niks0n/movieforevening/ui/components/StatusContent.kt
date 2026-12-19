package com.niks0n.movieforevening.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.ui.text.UserMessage
import com.niks0n.movieforevening.ui.text.localized
import com.niks0n.movieforevening.ui.theme.appColors

@Composable
internal fun ErrorContent(error: UserMessage, onBack: () -> Unit) {
    Symbol(AppIcons.ErrorOutline, appColors.error)
    Title(stringResource(R.string.something_wrong))
    Hint(error.localized())
    Spacer(Modifier.height(32.dp))
    Action(
        text = stringResource(R.string.return_to_previous),
        click = onBack,
    )
}

@Composable
internal fun LoadingContent(finishing: Boolean) {
    Spacer(Modifier.height(84.dp))
    CircularProgressIndicator()
    Title(
        text = stringResource(if (finishing) R.string.finished_picking else R.string.please_wait),
    )
    Hint(
        text = stringResource(if (finishing) R.string.waiting_for_partner else R.string.preparing_deck),
    )
}
