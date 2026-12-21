package com.niks0n.movieforevening.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.local.SavedDetails
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.ui.history.SavedMovieContent
import com.niks0n.movieforevening.ui.theme.appColors
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Prevent focus and accessibility actions from reaching a card behind its details. */
internal fun Modifier.behindDetails(visible: Boolean) =
    if (visible) clearAndSetSemantics { }.focusProperties { canFocus = false } else this

/** Use Material's scrolling and drag gestures without attaching a new dialog window on each tap. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MovieDetails(
    movie: Movie,
    savedDetails: SavedDetails? = null,
    dismiss: () -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = {
        if (sheet.isVisible) scope.launch { sheet.hide() } else dismiss()
    }
    BackHandler(onBack = close)
    if (sheet.hasExpandedState) {
        LaunchedEffect(sheet) { sheet.show() }
    }
    // A user gesture can interrupt show(). Observe dismissal independently of that animation.
    LaunchedEffect(sheet) {
        snapshotFlow { sheet.isVisible }.dropWhile { !it }.first { !it }
        dismiss()
    }

    val title = stringResource(R.string.details)
    BottomSheetScaffold(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .semantics { paneTitle = title },
        scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheet),
        containerColor = Color.Transparent,
        sheetContainerColor = appColors.surface,
        sheetContentColor = appColors.onSurface,
        sheetPeekHeight = 0.dp,
        sheetSwipeEnabled = sheet.isVisible,
        sheetShadowElevation = 0.dp,
        sheetContent = {
            if (savedDetails != null && movie.id.startsWith("tmdb:")) {
                SavedMovieContent(movie, savedDetails, close)
            } else {
                MovieDetailsContent(movie, close)
            }
        },
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    alpha = if (sheet.hasExpandedState && size.height > 0) {
                        val revealed = (size.height - sheet.requireOffset()) / size.height
                        (revealed * .5f).coerceIn(0f, .34f)
                    } else 0f
                }
                .background(Color.Black)
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClickLabel = stringResource(R.string.close_details),
                    onClick = close,
                ),
        )
    }
}
