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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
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
private fun Choice(label: String, selected: Boolean, modifier: Modifier = Modifier, click: () -> Unit) {
    val fill by animateColorAsState(if (selected) Lilac else Tile, tween(180), label = "Filter fill")
    val text by animateColorAsState(if (selected) Ink else Paper, tween(180), label = "Filter text")
    Box(modifier.heightIn(min = 46.dp).clip(CircleShape).selectable(selected, onClick = click)
        .padding(vertical = 3.dp).background(fill, CircleShape).padding(horizontal = 15.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center) {
        Text(label, color = text, style = control.copy(fontSize = 15.sp, lineHeight = 20.sp),
            textAlign = TextAlign.Center)
    }
}

@Composable
internal fun Filters(vm: EveningModel, modifier: Modifier, back: () -> Unit, start: () -> Unit) {
    val count = SampleCatalog.movies.count(vm.selection::allows)
    BoxWithConstraints(modifier) {
        val compact = maxHeight < 660.dp
        Column(Modifier.fillMaxSize()) {
            TopBar(if (vm.solo) "Для себя" else "Новая комната", back)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = if (compact) 0.dp else 12.dp)) {
                FilterOptions(vm, count, compact)
            }
            Spacer(Modifier.height(if (compact) 10.dp else 16.dp))
            Action(if (vm.solo) "Начать подбор" else "Получить код",
                if (vm.solo) Icons.Rounded.PlayArrow else AppIcons.Dialpad,
                enabled = vm.configured || count > 0, click = start)
            Spacer(Modifier.height(if (compact) 10.dp else 16.dp))
        }
    }
}

@Composable
private fun FilterOptions(vm: EveningModel, count: Int, compact: Boolean) {
    val genres = listOf("Комедия", "Фантастика", "Драма", "Мелодрама", "Детектив", "Приключения", "Триллер")
    val times = listOf(100 to "До 1 ч 40 мин", 120 to "До 2 ч", 150 to "До 2 ч 30 мин", 240 to "До 4 ч")
    val selection = vm.selection
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (vm.solo) AppIcons.BookmarkBorder else AppIcons.Wifi, null, Modifier.size(22.dp), tint = Lilac)
        Spacer(Modifier.width(10.dp))
            Text(if (vm.solo) "Каждый лайк сохранит фильм" else "Оба телефона в одной сети Wi-Fi",
            color = Muted, style = caption)
    }
    Label("Что хочется посмотреть?", compact)
    Text(
        if (selection.genres.size > 1) "Подойдёт любой из выбранных жанров" else "Можно выбрать несколько жанров",
        Modifier.fillMaxWidth().padding(bottom = if (compact) 4.dp else 10.dp), style = caption, color = Muted
    )
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Choice("Любой", selection.genres.isEmpty()) { vm.selection = selection.toggleGenre(null) }
        genres.forEach { genre ->
            Choice(genre, genre in selection.genres) { vm.selection = selection.toggleGenre(genre) }
        }
    }
    Label("Сколько есть времени?", compact)
    times.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((minutes, label) in pair) {
                Choice(label, selection.maxMinutes == minutes, Modifier.weight(1f)) {
                    vm.selection = selection.copy(maxMinutes = minutes)
                }
            }
        }
    }
    val available = vm.configured || count > 0
    Spacer(Modifier.height(if (compact) 10.dp else 20.dp))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Tile)
        .clickable(onClickLabel = "Настройки каталога", onClick = vm::settings)
        .padding(horizontal = 14.dp, vertical = if (compact) 9.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).background(Lilac.copy(.13f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(if (vm.configured) AppIcons.CloudDone else AppIcons.MovieFilter, null, tint = Lilac)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(if (vm.configured) "ПоискКино" else "Демо-подборка", style = control)
            val note = when {
                vm.configured -> "Рейтинг от 6,5"
                count == 0 -> "Смените жанр или длительность"
                count > 5 -> "$count из ${SampleCatalog.movies.size} · по 5 за раз"
                else -> "Подходит $count из ${SampleCatalog.movies.size}"
            }
            Text(note, style = caption, color = if (available) Muted else Coral)
        }
        Icon(AppIcons.ChevronRight, null, tint = Muted, modifier = Modifier.size(20.dp))
    }
}

@Composable
internal fun Catalog(vm: EveningModel) {
    var input by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    val context = LocalContext.current
    Symbol(AppIcons.MovieFilter, Lilac)
    Title(if (vm.configured) "ПоискКино" else "Демо-подборка")
    Hint(if (vm.configured) "Ключ сохранён на этом телефоне. Проверим его при загрузке фильмов."
        else "15 фильмов доступны без интернета. Подключите ПоискКино, чтобы выбирать из полного каталога.")
    Label(if (vm.configured) "Заменить API-ключ" else "Подключить ПоискКино")
    OutlinedTextField(input, { input = it.trim().take(256); failed = false },
        Modifier.fillMaxWidth(), placeholder = { Text("API-ключ") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = PasswordVisualTransformation(), shape = RoundedCornerShape(20.dp))
    if (failed) Text("Не удалось сохранить ключ.", color = Coral)
    Spacer(Modifier.height(14.dp))
    Action("Сохранить ключ", enabled = input.isNotBlank() && input.all { it.code in 33..126 }) {
        failed = !vm.configure(input)
    }
    TextButton({
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, "https://t.me/poiskkinodev_bot".toUri())) }
            .onFailure { android.widget.Toast.makeText(context, "Бот в Telegram — @poiskkinodev_bot", android.widget.Toast.LENGTH_LONG).show() }
    }) { Text("Получить ключ в Telegram") }
    if (vm.configured) {
        Action("Удалить ключ и включить демо", main = false) { failed = !vm.configure("") }
    }
    Spacer(Modifier.height(20.dp))
    Hint("В комнате ключ нужен только создателю. Он хранится зашифрованным на устройстве и отправляется только в ПоискКино.")
}

@Composable
internal fun Waiting(invite: Invitation) {
    CinemaDuo(Modifier.height(135.dp))
    Spacer(Modifier.height(15.dp))
    Hint("На втором телефоне выберите «Войти по коду» и введите шесть цифр.")
    Spacer(Modifier.height(24.dp))
    Column(
        Modifier.widthIn(max = 400.dp).fillMaxWidth().background(Lilac, RoundedCornerShape(28.dp))
            .padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Код комнаты", color = Ink.copy(.72f), style = control)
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
            Text("IP  ${invite.address}", color = Ink, style = control)
        }
    }
    Spacer(Modifier.height(26.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(10.dp))
        Text("Ждём подключения…", style = control)
    }
    Spacer(Modifier.height(14.dp))
    Text("Оставьте экран открытым и используйте доверенную сеть Wi-Fi.",
        style = caption, color = Muted, textAlign = TextAlign.Center)
}

@Composable
internal fun Join(vm: EveningModel, start: () -> Unit) {
    var manual by remember { mutableStateOf(vm.address.isNotEmpty()) }
    Symbol(AppIcons.Dialpad, Lilac)
    Title("Введите код")
    Hint("Код появится на первом телефоне. Подключите оба телефона к одной сети Wi-Fi.")
    Spacer(Modifier.height(26.dp))
    OutlinedTextField(vm.code, { vm.code = it.filter { ch -> ch in '0'..'9' }.take(6) },
        Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("6 цифр") },
        textStyle = headline.copy(fontSize = 30.sp, lineHeight = 38.sp, letterSpacing = 5.sp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        shape = RoundedCornerShape(20.dp))
    TextButton({
        manual = !manual
        if (!manual) vm.address = ""
    }) { Text(if (manual) "Искать автоматически" else "Указать IP вручную") }
    AnimatedVisibility(
        visible = manual,
        enter = expandVertically(tween(265, easing = Settle), expandFrom = Alignment.Top) + fadeIn(),
        exit = shrinkVertically(tween(200), shrinkTowards = Alignment.Top) + fadeOut()
    ) {
        Column {
            OutlinedTextField(vm.address, { vm.address = it.filter { c -> c.isDigit() || c == '.' }.take(15) },
                Modifier.fillMaxWidth(), singleLine = true, label = { Text("IP первого телефона") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(20.dp))
            Spacer(Modifier.height(8.dp))
            Hint("Введите адрес под кодом комнаты, если автоматический поиск не сработал.")
        }
    }
    Spacer(Modifier.height(20.dp))
    Action("Подключиться", enabled = vm.code.length == 6 && (!manual || privateAddress(vm.address) != null), click = start)
}
