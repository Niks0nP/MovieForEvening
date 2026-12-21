package com.niks0n.movieforevening.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.ui.SecondaryPagePreview
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.text.UserMessage
import com.niks0n.movieforevening.ui.text.localized
import com.niks0n.movieforevening.ui.theme.appColors

internal enum class CatalogNotice(
    @param:DrawableRes @get:DrawableRes val image: Int,
    @param:StringRes @get:StringRes val title: Int,
) {
    EMPTY(R.drawable.wolf_empty, R.string.empty_selection_title),
    OFFLINE(R.drawable.wolf_offline, R.string.catalog_offline_title),
}

internal val UserMessage.catalogNotice: CatalogNotice?
    get() = when (text) {
        R.string.error_empty -> CatalogNotice.EMPTY
        R.string.error_offline -> CatalogNotice.OFFLINE
        else -> null
    }

@Composable
internal fun CatalogIllustration(notice: CatalogNotice, modifier: Modifier) {
    Image(
        painter = painterResource(notice.image),
        contentDescription = null,
        modifier = modifier,
    )
}

@Composable
internal fun ColumnScope.ErrorContent(error: UserMessage, onBack: () -> Unit) {
    val notice = error.catalogNotice
    if (notice == null) {
        Symbol(AppIcons.ErrorOutline, appColors.error)
    } else {
        Spacer(Modifier.weight(.7f))
        CatalogIllustration(notice, Modifier.fillMaxWidth().height(214.dp))
    }
    Title(stringResource(notice?.title ?: R.string.something_wrong))
    Hint(error.localized())
    Spacer(Modifier.height(32.dp))
    Action(
        text = stringResource(R.string.return_to_previous),
        click = onBack,
    )
    if (notice != null) Spacer(Modifier.weight(1f))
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

@Preview(locale = "ru")
@Composable
private fun LoadingPreview() {
    SecondaryPagePreview(Page.LOADING) {
        LoadingContent(finishing = false)
    }
}

@Preview(locale = "ru")
@Composable
private fun FinishingPreview() {
    SecondaryPagePreview(Page.FINISHING) {
        LoadingContent(finishing = true)
    }
}

@Preview(locale = "ru")
@Composable
private fun OfflinePreview() {
    SecondaryPagePreview(Page.ERROR) {
        ErrorContent(UserMessage(R.string.error_offline), onBack = {})
    }
}

@Preview(locale = "ru")
@Composable
private fun EmptySelectionPreview() {
    SecondaryPagePreview(Page.ERROR) {
        ErrorContent(UserMessage(R.string.error_empty), onBack = {})
    }
}
