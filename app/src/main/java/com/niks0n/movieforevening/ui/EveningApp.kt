package com.niks0n.movieforevening

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.ui.theme.*

@Composable
internal fun EveningApp(vm: EveningModel) {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) vm.start() else vm.fail("Для комнаты нужен доступ к локальной сети. Его можно разрешить в настройках Android.")
    }
    val start: () -> Unit = {
        if (!vm.solo && Build.VERSION.SDK_INT >= 37 &&
            context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK) else vm.start()
    }
    val view = LocalView.current
    val playing = vm.page in listOf(Page.WAITING, Page.DECK, Page.FINISHING)
    DisposableEffect(playing) {
        view.keepScreenOn = playing
        onDispose { view.keepScreenOn = false }
    }
    var leave by remember { mutableStateOf(false) }
    val confirmExit = !vm.solo && (vm.page == Page.DECK || vm.page == Page.FINISHING)
    val back: () -> Unit = { if (confirmExit) leave = true else vm.back() }
    if (leave && confirmExit) {
        AlertDialog(
            onDismissRequest = { leave = false },
            title = { Text("Выйти из комнаты?") },
            text = { Text("Подбор завершится для обоих участников.") },
            confirmButton = { TextButton({ leave = false; vm.back() }) { Text("Выйти") } },
            dismissButton = { TextButton({ leave = false }) { Text("Остаться") } }
        )
    }
    LaunchedEffect(confirmExit) { if (!confirmExit) leave = false }
    Surface(color = Ink, modifier = Modifier.fillMaxSize()) {
        val preview = if (confirmExit || vm.page in listOf(Page.LOADING, Page.WAITING)) null else vm.backTarget()
        PageTransitions(vm.page, preview, back) { page ->
            if (page == Page.MATCH) {
                val film = remember { vm.result }
                if (film != null) MatchScreen(film, vm::back)
            } else {
                Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
                    PageBody(vm, page, back, start)
                }
            }
        }
    }
}

@Composable
private fun PageBody(vm: EveningModel, page: Page, back: () -> Unit, start: () -> Unit) {
    val frame = Modifier.widthIn(max = 530.dp).fillMaxSize().padding(horizontal = 22.dp)
    when (page) {
        Page.HOME -> Home(vm, frame)
        Page.DECK -> Deck(vm, frame, back)
        Page.HISTORY -> History(vm, frame)
        else -> Column(frame.verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            TopBar(when (page) {
                Page.CATALOG -> "Каталог"
                Page.FILTERS -> if (vm.solo) "Для себя" else "Новая комната"
                Page.JOIN -> "Вход в комнату"
                Page.WAITING -> "Ваша комната"
                Page.RESULT -> "Результат"
                else -> "Глянем"
            }, back)
            Spacer(Modifier.height(20.dp))
            when (page) {
                Page.CATALOG -> Catalog(vm)
                Page.FILTERS -> Filters(vm, start)
                Page.JOIN -> Join(vm, start)
                Page.WAITING -> remember { vm.invite }?.let { Waiting(it) }
                Page.RESULT -> Result(vm)
                Page.ERROR -> {
                    Symbol(AppIcons.ErrorOutline, Coral)
                    Title("Что-то пошло не так")
                    Hint(vm.error)
                    Spacer(Modifier.height(32.dp))
                    Action("Вернуться", click = vm::back)
                }
                Page.LOADING, Page.FINISHING -> {
                    Spacer(Modifier.height(84.dp))
                    CircularProgressIndicator()
                    Title(if (page == Page.FINISHING) "Ваш выбор готов" else "Секунду…")
                    Hint(if (page == Page.FINISHING) "Ждём, пока второй участник закончит выбор."
                        else "Готовим подборку и проверяем подключение.")
                }
                else -> Unit
            }
        }
    }
}

@Composable
internal fun TopBar(label: String, back: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(Icons.AutoMirrored.Rounded.ArrowBack, "Назад", click = back)
        Spacer(Modifier.width(14.dp))
        Text(label, Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        trailing()
    }
}

@Composable
internal fun RoundIcon(icon: ImageVector, label: String, tint: Color = Paper, click: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    IconButton(click, Modifier.size(46.dp).pressScale(source, .87f).background(Tile, CircleShape),
        interactionSource = source) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(23.dp))
    }
}

@Composable
internal fun Symbol(icon: ImageVector, tint: Color = Lime) {
    Box(Modifier.size(78.dp).background(tint.copy(.12f), CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(38.dp))
    }
}

@Composable
internal fun Title(text: String) {
    Text(text, style = headline, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 22.dp, bottom = 10.dp))
}

@Composable
internal fun Hint(text: String, center: Boolean = true) {
    Text(text, color = Muted, fontSize = 16.sp, lineHeight = 23.sp,
        textAlign = if (center) TextAlign.Center else TextAlign.Start)
}

@Composable
internal fun Action(text: String, icon: ImageVector? = null, main: Boolean = true, enabled: Boolean = true, click: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Button(onClick = click, enabled = enabled, shape = RoundedCornerShape(19.dp), interactionSource = source,
        colors = ButtonDefaults.buttonColors(containerColor = if (main) Lime else Tile,
            contentColor = if (main) Ink else Paper),
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).pressScale(source)) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Home(vm: EveningModel, modifier: Modifier) {
    BoxWithConstraints(modifier) {
        val tall = maxHeight > 740.dp
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
            .padding(bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().height(68.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(58.dp))
                }
                Text("Глянем", Modifier.padding(start = 9.dp).weight(1f), fontSize = 26.sp,
                    fontWeight = FontWeight.Black, letterSpacing = (-1).sp)
                RoundIcon(AppIcons.BookmarkBorder, "Сохранённые", click = vm::collection)
                Spacer(Modifier.width(9.dp))
                RoundIcon(Icons.Rounded.Settings, "Настройки каталога", click = vm::settings)
            }
            Spacer(Modifier.weight(1f))
            PosterFan(if (tall) 268 else 217)
            Text("Что глянем\nсегодня?", style = headline.copy(fontSize = if (tall) 41.sp else 36.sp,
                lineHeight = if (tall) 45.sp else 40.sp), textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Hint("Листайте фильмы на двух телефонах.\nДва лайка — и фильм на вечер найден.")
            Spacer(Modifier.height(if (tall) 34.dp else 22.dp))
            Action("Создать комнату", Icons.Rounded.Add) { vm.setup(false) }
            Spacer(Modifier.height(11.dp))
            Action("Войти по коду", AppIcons.Dialpad, false, click = vm::joinForm)
            TextButton({ vm.setup(true) }, Modifier.padding(top = 6.dp)) {
                Text("Выбрать для себя", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            TextButton(vm::settings) {
                Icon(if (vm.configured) AppIcons.CloudDone else AppIcons.CollectionsBookmark,
                    null, Modifier.size(16.dp), tint = Muted)
                Text(if (vm.configured) "  ПоискКино" else "  Демо-подборка", fontSize = 13.sp, color = Muted)
                Icon(AppIcons.ChevronRight, null, Modifier.size(17.dp), tint = Muted)
            }
        }
    }
}

@Composable
private fun PosterFan(height: Int) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(height.dp), contentAlignment = Alignment.Center) {
        val h = minOf(maxWidth * .595f, maxHeight * .78f)
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Brush.radialGradient(listOf(Lilac.copy(.2f), Color.Transparent), center, size.width * .53f),
                radius = size.width * .53f)
            fun spark(x: Float, y: Float, a: Float, color: Color) {
                val c = Offset(size.width * x, size.height * y)
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(c.x, c.y - a)
                    quadraticTo(c.x, c.y, c.x + a * .78f, c.y)
                    quadraticTo(c.x, c.y, c.x, c.y + a)
                    quadraticTo(c.x, c.y, c.x - a * .78f, c.y)
                    quadraticTo(c.x, c.y, c.x, c.y - a)
                }
                drawPath(path, color)
            }
            spark(.13f, .14f, 14.dp.toPx(), Lime)
            spark(.19f, .08f, 6.dp.toPx(), Lime)
            spark(.89f, .82f, 12.dp.toPx(), Lilac)
        }
        for (index in listOf(1, 2, 0)) {
            val side = listOf(0, -1, 1)[index]
            val shape = RoundedCornerShape(14.dp)
            val posterHeight = if (index == 0) h else h * .88f
            Box(Modifier.offset(x = h * .41f * side, y = if (side == 0) (-7).dp else 6.dp)
                .rotate(14f * side).size(posterHeight * .68f, posterHeight)
                .shadow(15.dp, shape).clip(shape).border(1.dp, Paper.copy(.28f), shape)) {
                Artwork(SampleCatalog.movies[index], Modifier.fillMaxSize())
            }
        }
    }
}
