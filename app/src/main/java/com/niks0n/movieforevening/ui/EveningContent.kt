package com.niks0n.movieforevening.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.ui.artwork.LocalSavedPosters
import com.niks0n.movieforevening.ui.catalog.CatalogScreen
import com.niks0n.movieforevening.ui.components.ErrorContent
import com.niks0n.movieforevening.ui.components.LoadingContent
import com.niks0n.movieforevening.ui.components.TopBar
import com.niks0n.movieforevening.ui.deck.DeckScreen
import com.niks0n.movieforevening.ui.filters.ExtraFiltersScreen
import com.niks0n.movieforevening.ui.filters.FiltersScreen
import com.niks0n.movieforevening.ui.filters.MoodScreen
import com.niks0n.movieforevening.ui.filters.filtersBackdrop
import com.niks0n.movieforevening.ui.history.HistoryScreen
import com.niks0n.movieforevening.ui.home.HomeScreen
import com.niks0n.movieforevening.ui.home.homeBackdrop
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.recap.RecapScreen
import com.niks0n.movieforevening.ui.result.ResultScreen
import com.niks0n.movieforevening.ui.room.JoinRoomScreen
import com.niks0n.movieforevening.ui.room.WaitingScreen
import com.niks0n.movieforevening.ui.theme.appColors

@Composable
internal fun Modifier.pageBackdrop(page: Page) = when (page) {
    Page.HOME -> homeBackdrop(appColors)
    Page.FILTERS, Page.EXTRA_FILTERS -> filtersBackdrop(appColors)
    else -> this
}

internal fun pageFrame(page: Page) = Modifier
    .widthIn(max = 530.dp)
    .fillMaxSize()
    .padding(horizontal = if (page == Page.DECK) 16.dp else 20.dp)

// Bind the shared evening state to screen inputs and callbacks in one place.
@Composable
internal fun EveningContent(
    vm: EveningViewModel,
    page: Page,
    back: () -> Unit,
    start: () -> Unit,
) {
    val frame = pageFrame(page)
    when (page) {
        Page.HOME -> HomeScreen(
            online = vm.online,
            onSaved = vm::collection,
            onSettings = vm::settings,
            onCreate = { vm.setup(false) },
            onJoin = vm::joinForm,
            onSolo = { vm.setup(true) },
            modifier = frame,
        )
        Page.FILTERS -> FiltersScreen(
            selection = vm.selection,
            solo = vm.solo,
            online = vm.online,
            onSelectionChange = vm::updateSelection,
            onMoods = vm::showMoods,
            onMoreFilters = vm::editFilters,
            onSettings = vm::settings,
            onBack = back,
            onStart = start,
            modifier = frame,
        )
        Page.MOODS -> MoodScreen(
            choice = vm.moodChoice,
            solo = vm.solo,
            online = vm.online,
            onChoose = vm::chooseMood,
            onSettings = vm::settings,
            onBack = back,
            onStart = start,
            modifier = frame,
        )
        Page.EXTRA_FILTERS -> ExtraFiltersScreen(
            selection = vm.selection,
            draft = vm.filterDraft,
            online = vm.online,
            onChange = vm::updateFilters,
            onBack = back,
            onApply = vm::applyFilters,
            modifier = frame,
        )
        Page.DECK -> key(vm.movies) {
            DeckScreen(
                movies = vm.movies,
                position = vm.position,
                active = vm.page == Page.DECK,
                solo = vm.solo,
                demo = vm.demo,
                onSwipe = vm::swipe,
                onBack = back,
                modifier = frame,
            )
        }
        Page.RESULT -> vm.result?.let { movie ->
            ResultScreen(
                film = movie,
                lastCard = vm.lastCard,
                onContinue = vm::continueSelection,
                onFinish = { vm.endSelection() },
                onBack = back,
                modifier = frame,
            )
        }
        Page.RECAP -> RecapScreen(
            picks = vm.picks,
            reviewed = vm.reviewed,
            nextBatch = vm.nextBatch,
            error = vm.loadError,
            solo = vm.solo,
            demo = vm.demo,
            onMore = vm::loadMore,
            onFinish = { vm.endSelection() },
            onBack = back,
            modifier = frame,
        )
        Page.HISTORY -> CompositionLocalProvider(
            LocalSavedPosters provides vm.posterFiles.collectAsState().value,
        ) {
            HistoryScreen(
                history = vm.history,
                savedDetails = vm.savedDetails,
                onForget = vm::forget,
                onBack = back,
                modifier = frame,
            )
        }
        Page.MATCH -> Unit // Full-screen animation is hosted by EveningApp.
        else -> SecondaryPage(
            vm = vm,
            page = page,
            back = back,
            start = start,
            modifier = frame,
        )
    }
}

@Composable
private fun SecondaryPage(
    vm: EveningViewModel,
    page: Page,
    back: () -> Unit,
    start: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SecondaryPageLayout(page, back, modifier) {
        when (page) {
            Page.CATALOG -> CatalogScreen(
                online = vm.online,
                onSelect = vm::selectCatalog,
                themeMode = vm.themeMode,
                onThemeChange = vm::selectTheme,
            )
            Page.JOIN -> JoinRoomScreen(
                code = vm.code,
                address = vm.address,
                onCodeChange = vm::updateCode,
                onAddressChange = vm::updateAddress,
                onConnect = start,
            )
            Page.WAITING -> remember { vm.invite }?.let { WaitingScreen(it) }
            Page.ERROR -> ErrorContent(vm.error, vm::back)
            Page.LOADING, Page.FINISHING -> LoadingContent(page == Page.FINISHING)
            else -> Unit
        }
    }
}

@Composable
internal fun SecondaryPageLayout(
    page: Page,
    back: () -> Unit,
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val title = when (page) {
            Page.CATALOG -> R.string.catalog_settings
            Page.JOIN -> R.string.join_room
            Page.WAITING -> R.string.your_room
            else -> R.string.app_name
        }
        TopBar(
            label = stringResource(title),
            back = back,
        )
        Spacer(Modifier.height(18.dp))
        content()
    }
}
