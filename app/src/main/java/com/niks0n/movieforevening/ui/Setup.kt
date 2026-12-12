package com.niks0n.movieforevening

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.core.net.toUri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.ui.theme.*

@Composable
private fun Label(text: String) {
    Text(text, Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 10.dp), style = subheading)
}

@Composable
private fun Options(values: List<String>, isSelected: (Int) -> Boolean, choose: (Int) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEachIndexed { i, label ->
            FilterChip(selected = isSelected(i), onClick = { choose(i) }, label = { Text(label, fontSize = 15.sp) },
                shape = RoundedCornerShape(14.dp), modifier = Modifier.heightIn(min = 45.dp),
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Lilac, selectedLabelColor = Ink))
        }
    }
}

@Composable
internal fun Filters(vm: EveningModel, start: () -> Unit) {
    val genres = listOf("Любой", "Комедия", "Фантастика", "Драма", "Мелодрама", "Детектив", "Приключения", "Триллер")
    val limits = listOf(100, 120, 150, 240)
    val selection = vm.selection
    Row(Modifier.fillMaxWidth().background(Tile, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(if (vm.solo) Icons.Rounded.Person else AppIcons.Wifi, null, Modifier.size(26.dp), tint = Lime)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(if (vm.solo) "Ваш личный выбор" else "Два телефона • один Wi-Fi", fontWeight = FontWeight.Bold)
            Text(if (vm.solo) "Смахните вправо, чтобы сохранить фильм." else "Оба участника получат одну подборку.",
                fontSize = 14.sp, lineHeight = 19.sp, color = Muted)
        }
    }
    Label("Что хочется посмотреть?")
    Text(
        if (selection.genres.size > 1) "Подойдёт любой из выбранных жанров" else "Можно выбрать несколько жанров",
        Modifier.fillMaxWidth().padding(bottom = 6.dp), color = Muted, fontSize = 14.sp, lineHeight = 19.sp
    )
    Options(genres, isSelected = { i ->
        if (i == 0) selection.genres.isEmpty() else genres[i] in selection.genres
    }) { i ->
        vm.selection = vm.selection.toggleGenre(genres[i].takeUnless { i == 0 })
    }
    Label("Сколько есть времени?")
    Options(listOf("До 1 ч 40 мин", "До 2 ч", "До 2 ч 30 мин", "До 4 ч"),
        isSelected = { limits[it] == selection.maxMinutes }) {
        vm.selection = vm.selection.copy(maxMinutes = limits[it])
    }
    val count = SampleCatalog.movies.count(selection::allows)
    Spacer(Modifier.height(20.dp))
    TextButton(vm::settings) {
        Text(if (vm.configured) "ПоискКино • рейтинг от 6,5" else "Демо-подборка • $count из ${SampleCatalog.movies.size}",
            color = if (!vm.configured && count == 0) Coral else Muted)
        Icon(AppIcons.ChevronRight, null, Modifier.size(18.dp), tint = Muted)
    }
    if (!vm.configured && count == 0) Hint("Увеличьте длительность или смените жанр.")
    Spacer(Modifier.height(12.dp))
    Action(if (vm.solo) "Начать подбор" else "Получить код", Icons.Rounded.PlayArrow,
        enabled = vm.configured || count > 0, click = start)
}

@Composable
internal fun Catalog(vm: EveningModel) {
    var input by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    val context = LocalContext.current
    Symbol(AppIcons.LocalMovies)
    Title(if (vm.configured) "ПоискКино" else "Демо-подборка")
    Hint(if (vm.configured) "Ключ сохранён на этом телефоне. Проверим его при загрузке фильмов."
        else "15 фильмов без подключения к интернету. Для полного каталога добавьте личный ключ ПоискКино.")
    Label(if (vm.configured) "Заменить API-ключ" else "Подключить ПоискКино")
    OutlinedTextField(input, { input = it.trim().take(256); failed = false },
        Modifier.fillMaxWidth(), placeholder = { Text("API-ключ") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = PasswordVisualTransformation(), shape = RoundedCornerShape(16.dp))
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
    Symbol(AppIcons.Wifi)
    Title("Позовите второго\nучастника")
    Hint("На другом телефоне нажмите «Войти по коду» и введите эти шесть цифр.")
    Spacer(Modifier.height(26.dp))
    Column(Modifier.fillMaxWidth().background(Tile, RoundedCornerShape(26.dp)).padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(invite.code.chunked(3).joinToString(" "), fontSize = 43.sp, fontWeight = FontWeight.Black,
            color = Lime, letterSpacing = 3.sp)
        Spacer(Modifier.height(10.dp))
        Text("IP  ${invite.address}", color = Muted, fontSize = 16.sp)
    }
    Spacer(Modifier.height(26.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(10.dp))
        Text("Ждём подключения…")
    }
    Spacer(Modifier.height(22.dp))
    Hint("Используйте доверенную сеть Wi-Fi. Оставьте этот экран открытым.")
}

@Composable
internal fun Join(vm: EveningModel, start: () -> Unit) {
    var manual by remember { mutableStateOf(vm.address.isNotEmpty()) }
    Symbol(AppIcons.Dialpad, Lilac)
    Title("Введите код")
    Hint("Подключитесь к той же сети Wi-Fi, что и создатель комнаты.")
    Spacer(Modifier.height(26.dp))
    OutlinedTextField(vm.code, { vm.code = it.filter { ch -> ch in '0'..'9' }.take(6) },
        Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("6 цифр") },
        textStyle = subheading.copy(fontSize = 27.sp, letterSpacing = 6.sp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        shape = RoundedCornerShape(16.dp))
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
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(16.dp))
            Spacer(Modifier.height(8.dp))
            Hint("Введите адрес под кодом комнаты, если автоматический поиск не сработал.")
        }
    }
    Spacer(Modifier.height(20.dp))
    Action("Подключиться", enabled = vm.code.length == 6 && (!manual || privateAddress(vm.address) != null), click = start)
}
