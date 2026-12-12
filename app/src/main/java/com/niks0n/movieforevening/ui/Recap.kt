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
            TopBar("Итоги вечера", back)
            Row(
                Modifier.fillMaxWidth().padding(vertical = if (compact) 4.dp else 10.dp)
                    .background(Lime, RoundedCornerShape(24.dp))
                    .padding(if (compact) 12.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(AppIcons.Check, null, Modifier.size(44.dp).background(Ink, CircleShape).padding(10.dp), tint = Lime)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(if (ended) "Выбор завершён" else "Подборка пройдена",
                        style = subheading.copy(fontSize = 19.sp), color = Ink)
                    Text("Карточек за вечер · ${vm.reviewed}", style = caption, color = Ink.copy(.72f))
                }
            }
            if (vm.picks.isEmpty()) {
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    CinemaDuo(Modifier.height(112.dp))
                    Spacer(Modifier.height(16.dp))
                    Text(if (vm.solo) "Вы ничего не выбрали" else "Совпадений нет", style = subheading)
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(vertical = if (compact) 6.dp else 11.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(if (vm.solo) "Ваш выбор" else "Совпадения", style = subheading)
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
    val note = when {
        vm.loadError.isNotEmpty() -> vm.loadError
        state == NextBatch.EXHAUSTED -> if (vm.demo) "Все демо-фильмы с этими фильтрами просмотрены."
            else "Больше фильмов с этими фильтрами нет."
        state == NextBatch.PEER_READY -> "Второй участник готов продолжить."
        state == NextBatch.AVAILABLE && !vm.solo -> "Чтобы продолжить, нажмите кнопку загрузки на обоих телефонах."
        else -> null
    }
    Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        if (note != null) {
            Text(note, Modifier.padding(bottom = 14.dp), style = caption,
                color = if (vm.loadError.isNotEmpty()) Coral else Muted, textAlign = TextAlign.Center)
        }
        when (state) {
            NextBatch.AVAILABLE, NextBatch.PEER_READY ->
                Action(if (vm.loadError.isEmpty()) "Загрузить новые фильмы" else "Повторить загрузку",
                    AppIcons.MovieFilter, click = vm::loadMore)
            NextBatch.LOADING, NextBatch.WAITING -> Row(
                Modifier.heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text(if (state == NextBatch.WAITING) "Ждём второго участника…" else "Загружаем фильмы…")
            }
            NextBatch.EXHAUSTED, NextBatch.ENDED -> Unit
        }
        val onlyAction = state == NextBatch.EXHAUSTED || state == NextBatch.ENDED
        if (!onlyAction) Spacer(Modifier.height(10.dp))
        Action(if (state == NextBatch.ENDED) "На главную" else "Закончить выбор", main = onlyAction) {
            vm.endSelection()
        }
    }
}
