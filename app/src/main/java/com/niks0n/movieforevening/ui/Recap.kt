package com.niks0n.movieforevening

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.ui.theme.*

@Composable
internal fun Recap(vm: EveningModel, modifier: Modifier, back: () -> Unit) {
    var selected by remember { mutableStateOf<Movie?>(null) }
    val ended = vm.nextBatch == NextBatch.ENDED
    BoxWithConstraints(modifier) {
        val short = maxHeight < 540.dp
        val compact = maxHeight < 650.dp
        Column(if (short) Modifier.verticalScroll(rememberScrollState()).height(640.dp) else Modifier.fillMaxSize()) {
            TopBar(stringResource(R.string.evening_recap), back)
            Row(
                Modifier.fillMaxWidth().padding(vertical = if (compact) 4.dp else 10.dp)
                    .background(Lime, RoundedCornerShape(24.dp))
                    .padding(if (compact) 12.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(AppIcons.Check, null, Modifier.size(44.dp).background(Ink, CircleShape).padding(10.dp), tint = Lime)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(stringResource(if (ended) R.string.session_finished else R.string.deck_finished),
                        style = subheading.copy(fontSize = 19.sp), color = Ink)
                    Text(stringResource(R.string.reviewed_count, vm.reviewed), style = caption, color = Ink.copy(.72f))
                }
            }
            if (vm.picks.isEmpty()) {
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    CinemaDuo(Modifier.height(112.dp))
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(if (vm.solo) R.string.no_picks else R.string.no_matches), style = subheading)
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(vertical = if (compact) 6.dp else 11.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(if (vm.solo) R.string.your_picks else R.string.matches), style = subheading)
                    Text(vm.picks.size.toString(), Modifier.padding(start = 9.dp)
                        .background(Lilac.copy(.16f), CircleShape).padding(horizontal = 10.dp, vertical = 3.dp),
                        fontWeight = FontWeight.ExtraBold, color = Lilac)
                }
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)) {
                    items(vm.picks.asReversed(), key = Movie::id) { movie ->
                        FilmRow(movie, Modifier, { selected = movie }, compact = true) {
                            Icon(AppIcons.ChevronRight, null, tint = Lilac)
                        }
                    }
                }
            }
            RecapActions(vm)
        }
    }
    selected?.let { Details(it) { selected = null } }
}

@Composable
private fun RecapActions(vm: EveningModel) {
    val state = vm.nextBatch
    val error = vm.loadError
    val note = when {
        error != null -> error.localized()
        state == NextBatch.EXHAUSTED -> stringResource(if (vm.demo) R.string.demo_exhausted else R.string.filters_exhausted)
        state == NextBatch.PEER_READY -> stringResource(R.string.partner_ready)
        state == NextBatch.AVAILABLE && !vm.solo -> stringResource(R.string.load_both_hint)
        else -> null
    }
    Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        if (note != null) {
            Text(note, Modifier.padding(bottom = 14.dp), style = caption,
                color = if (error != null) Coral else Muted, textAlign = TextAlign.Center)
        }
        when (state) {
            NextBatch.AVAILABLE, NextBatch.PEER_READY ->
                Action(stringResource(if (error == null) R.string.load_more else R.string.retry),
                    AppIcons.MovieFilter, click = vm::loadMore)
            NextBatch.LOADING, NextBatch.WAITING -> Row(
                Modifier.heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(if (state == NextBatch.WAITING) R.string.waiting_for_other else R.string.loading_movies))
            }
            NextBatch.EXHAUSTED, NextBatch.ENDED -> Unit
        }
        val onlyAction = state == NextBatch.EXHAUSTED || state == NextBatch.ENDED
        if (!onlyAction) Spacer(Modifier.height(10.dp))
        Action(stringResource(if (state == NextBatch.ENDED) R.string.go_home else R.string.finish_picking), main = onlyAction) {
            vm.endSelection()
        }
    }
}
