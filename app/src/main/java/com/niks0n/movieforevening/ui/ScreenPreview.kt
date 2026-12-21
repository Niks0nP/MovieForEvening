package com.niks0n.movieforevening.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.niks0n.movieforevening.ui.home.homeBackdrop
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.text.ProvideMovieText
import com.niks0n.movieforevening.ui.theme.MovieForEveningTheme
import com.niks0n.movieforevening.ui.theme.appColors

@Composable
internal fun PreviewTheme(content: @Composable () -> Unit) {
    MovieForEveningTheme {
        ProvideMovieText {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = appColors.background,
                content = content,
            )
        }
    }
}

@Composable
internal fun ScreenPreview(page: Page, content: @Composable (Modifier) -> Unit) {
    PreviewTheme {
        Box(
            modifier = if (page == Page.HOME) Modifier.homeBackdrop(appColors) else Modifier,
            contentAlignment = Alignment.TopCenter,
        ) {
            content(pageFrame(page))
        }
    }
}

@Composable
internal fun SecondaryPagePreview(page: Page, content: @Composable ColumnScope.() -> Unit) {
    ScreenPreview(page) { frame ->
        SecondaryPageLayout(page, back = {}, modifier = frame, content = content)
    }
}
