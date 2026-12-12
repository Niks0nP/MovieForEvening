package com.niks0n.movieforevening

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.niks0n.movieforevening.ui.theme.Coral
import com.niks0n.movieforevening.ui.theme.Ink
import com.niks0n.movieforevening.ui.theme.Lilac
import com.niks0n.movieforevening.ui.theme.Muted
import com.niks0n.movieforevening.ui.theme.Paper
import com.niks0n.movieforevening.ui.theme.Tile
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control
import com.niks0n.movieforevening.ui.theme.headline
import com.niks0n.movieforevening.ui.theme.subheading

@Composable
private fun Label(text: String, compact: Boolean = false) {
    Text(text, Modifier.fillMaxWidth().padding(top = if (compact) 10.dp else 22.dp,
        bottom = if (compact) 6.dp else 10.dp), style = subheading)
}

@Composable
internal fun Choice(
    label: String, selected: Boolean, modifier: Modifier = Modifier,
    horizontalPadding: Dp = 15.dp, click: () -> Unit,
) {
    val fill by animateColorAsState(if (selected) Lilac else Tile, tween(180), label = "Filter fill")
    val text by animateColorAsState(if (selected) Ink else Paper, tween(180), label = "Filter text")
    Box(modifier.heightIn(min = 46.dp).clip(CircleShape).selectable(selected, onClick = click)
        .padding(vertical = 3.dp).background(fill, CircleShape).padding(horizontal = horizontalPadding, vertical = 10.dp),
        contentAlignment = Alignment.Center) {
        Text(label, color = text, style = control.copy(fontSize = 15.sp, lineHeight = 20.sp),
            textAlign = TextAlign.Center)
    }
}

@Composable
internal fun Filters(vm: EveningModel, modifier: Modifier, back: () -> Unit, start: () -> Unit) {
    val count = LocalMovieText.current.samples.movies.count(vm.selection::allows)
    BoxWithConstraints(modifier) {
        val compact = maxHeight < 660.dp
        Column(Modifier.fillMaxSize()) {
            TopBar(stringResource(if (vm.solo) R.string.solo else R.string.new_room), back)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = if (compact) 0.dp else 8.dp)) {
                FilterOptions(vm, compact)
            }
            CatalogStatus(vm, count)
            Action(stringResource(if (vm.solo) R.string.start_picking else R.string.get_code),
                if (vm.solo) Icons.Rounded.PlayArrow else AppIcons.Dialpad,
                enabled = vm.configured || count > 0, click = start)
            Spacer(Modifier.height(if (compact) 10.dp else 16.dp))
        }
    }
}

@Composable
private fun FilterOptions(vm: EveningModel, compact: Boolean) {
    val genreKeys = listOf(
        R.string.api_genre_comedy, R.string.api_genre_scifi, R.string.api_genre_drama,
        R.string.api_genre_romance, R.string.api_genre_mystery, R.string.api_genre_adventure,
        R.string.api_genre_thriller,
    )
    val selection = vm.selection
    val times = buildList {
        if (selection.filters.contentType != ContentType.MOVIE || selection.maxMinutes < 100) {
            add(30)
            add(60)
        }
        addAll(listOf(100, 120, 150, 240))
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (vm.solo) AppIcons.BookmarkBorder else AppIcons.Wifi, null, Modifier.size(22.dp), tint = Lilac)
        Spacer(Modifier.width(10.dp))
        Text(stringResource(if (vm.solo) R.string.likes_saved else R.string.same_wifi),
            color = Muted, style = caption)
    }
    Spacer(Modifier.height(if (compact) 10.dp else 16.dp))
    MoreFiltersRow(selection.filters, vm::editFilters)
    Label(stringResource(R.string.genre_question), compact)
    Text(
        stringResource(if (selection.genres.size > 1) R.string.genre_match_any else R.string.genre_hint),
        Modifier.fillMaxWidth().padding(bottom = if (compact) 4.dp else 10.dp), style = caption, color = Muted
    )
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Choice(stringResource(R.string.genre_any), selection.genres.isEmpty()) { vm.selection = selection.toggleGenre(null) }
        genreKeys.forEach { key ->
            val genre = stringResource(key)
            Choice(LocalMovieText.current.genre(genre), genre in selection.genres) { vm.selection = selection.toggleGenre(genre) }
        }
    }
    Label(stringResource(R.string.time_question), compact)
    if (selection.filters.includesEpisodes) {
        Text(stringResource(R.string.series_time_hint), Modifier.padding(bottom = 6.dp), style = caption, color = Muted)
    }
    times.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (minutes in pair) {
                val label = stringResource(R.string.time_limit, durationText(minutes))
                Choice(label, selection.maxMinutes == minutes, Modifier.weight(1f)) {
                    vm.selection = selection.copy(maxMinutes = minutes)
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
}

@Composable
private fun CatalogStatus(vm: EveningModel, count: Int) {
    val empty = !vm.configured && count == 0
    val note = when {
        vm.configured -> stringResource(R.string.catalog_online_status)
        empty -> stringResource(R.string.demo_empty)
        else -> stringResource(R.string.demo_preview, count, LocalMovieText.current.samples.movies.size)
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 50.dp).clip(CircleShape)
        .clickable(onClickLabel = stringResource(R.string.catalog_settings), onClick = vm::settings)
        .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(if (vm.configured) AppIcons.CloudDone else AppIcons.MovieFilter, null,
            Modifier.size(18.dp), tint = if (empty) Coral else Lilac)
        Text(note, style = caption, color = if (empty) Coral else Muted, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 7.dp).weight(1f, fill = false))
        Icon(AppIcons.ChevronRight, null, tint = Muted, modifier = Modifier.size(16.dp))
    }
}

@Composable
internal fun Catalog(vm: EveningModel) {
    var input by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    val context = LocalContext.current
    Symbol(AppIcons.MovieFilter, Lilac)
    Title(stringResource(if (vm.configured) R.string.catalog_provider else R.string.demo_catalog))
    Hint(if (vm.configured) stringResource(R.string.key_saved_hint)
        else stringResource(R.string.demo_catalog_hint, LocalMovieText.current.samples.movies.size))
    Label(stringResource(if (vm.configured) R.string.replace_key else R.string.connect_catalog))
    OutlinedTextField(input, { input = it.trim().take(256); failed = false },
        Modifier.fillMaxWidth(), placeholder = { Text(stringResource(R.string.api_key)) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = PasswordVisualTransformation(), shape = RoundedCornerShape(20.dp))
    if (failed) Text(stringResource(R.string.save_key_error), color = Coral)
    Spacer(Modifier.height(14.dp))
    Action(stringResource(R.string.save_key), enabled = input.isNotBlank() && input.all { it.code in 33..126 }) {
        failed = !vm.configure(input)
    }
    TextButton({
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, "https://t.me/poiskkinodev_bot".toUri())) }
            .onFailure { android.widget.Toast.makeText(context, R.string.telegram_bot, android.widget.Toast.LENGTH_LONG).show() }
    }) { Text(stringResource(R.string.get_key)) }
    if (vm.configured) {
        Action(stringResource(R.string.remove_key), main = false) { failed = !vm.configure("") }
    }
    Spacer(Modifier.height(20.dp))
    Hint(stringResource(R.string.key_privacy))
}

@Composable
internal fun Waiting(invite: Invitation) {
    CinemaDuo(Modifier.height(135.dp))
    Spacer(Modifier.height(15.dp))
    Hint(stringResource(R.string.invite_hint))
    Spacer(Modifier.height(24.dp))
    Column(
        Modifier.widthIn(max = 400.dp).fillMaxWidth().background(Lilac, RoundedCornerShape(28.dp))
            .padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(stringResource(R.string.room_code), color = Ink.copy(.72f), style = control)
        Text(invite.code.chunked(3).joinToString(" "), color = Ink,
            style = headline.copy(fontSize = 46.sp, lineHeight = 58.sp, letterSpacing = 2.sp))
        Spacer(Modifier.fillMaxWidth().height(36.dp).drawBehind {
            val r = 11.dp.toPx()
            val y = size.height / 2
            drawCircle(Ink, r, Offset(0f, y))
            drawCircle(Ink, r, Offset(size.width, y))
            drawLine(Ink.copy(.35f), Offset(r * 2, y), Offset(size.width - r * 2, y),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())))
        })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(AppIcons.Wifi, null, Modifier.size(21.dp), tint = Ink)
            Spacer(Modifier.width(9.dp))
            Text(stringResource(R.string.room_address, invite.address), color = Ink, style = control)
        }
    }
    Spacer(Modifier.height(26.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.waiting_for_connection), style = control)
    }
    Spacer(Modifier.height(14.dp))
    Text(stringResource(R.string.trusted_wifi_hint),
        style = caption, color = Muted, textAlign = TextAlign.Center)
}

@Composable
internal fun Join(vm: EveningModel, start: () -> Unit) {
    var manual by remember { mutableStateOf(vm.address.isNotEmpty()) }
    Symbol(AppIcons.Dialpad, Lilac)
    Title(stringResource(R.string.enter_code))
    Hint(stringResource(R.string.room_code_hint))
    Spacer(Modifier.height(26.dp))
    OutlinedTextField(vm.code, { vm.code = it.filter { ch -> ch in '0'..'9' }.take(6) },
        Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text(stringResource(R.string.six_digits)) },
        textStyle = headline.copy(fontSize = 30.sp, lineHeight = 38.sp, letterSpacing = 5.sp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        shape = RoundedCornerShape(20.dp))
    TextButton({
        manual = !manual
        if (!manual) vm.address = ""
    }) { Text(stringResource(if (manual) R.string.discover_automatically else R.string.manual_ip)) }
    AnimatedVisibility(
        visible = manual,
        enter = expandVertically(tween(265, easing = Settle), expandFrom = Alignment.Top) + fadeIn(),
        exit = shrinkVertically(tween(200), shrinkTowards = Alignment.Top) + fadeOut()
    ) {
        Column {
            OutlinedTextField(vm.address, { vm.address = it.filter { c -> c.isDigit() || c == '.' }.take(15) },
                Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(R.string.host_ip)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(20.dp))
            Spacer(Modifier.height(8.dp))
            Hint(stringResource(R.string.manual_ip_hint))
        }
    }
    Spacer(Modifier.height(20.dp))
    Action(stringResource(R.string.connect), enabled = vm.code.length == 6 && (!manual || privateAddress(vm.address) != null), click = start)
}
