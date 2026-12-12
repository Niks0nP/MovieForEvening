package com.niks0n.movieforevening

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.ui.theme.*
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

internal fun Movie.facts() = listOfNotNull(year.toString(), "${minutes / 60} ч ${minutes % 60} мин",
    rating?.let { "КП " + String.format(Locale.forLanguageTag("ru"), "%.1f", it) }).joinToString("   •   ")

@Composable
internal fun Deck(vm: EveningModel, modifier: Modifier, back: () -> Unit) {
    // Send the decision on release. The departing card remains local to this composition,
    // so a reply from the other phone can interrupt its exit at any frame.
    val movies = remember { vm.movies }
    var index by remember { mutableIntStateOf(vm.position) }
    val movie = movies.getOrNull(index) ?: return
    var detail by remember(movie.id) { mutableStateOf(false) }
    val progress = animateFloatAsState((index + 1f) / movies.size, tween(240, easing = Settle), label = "Deck progress")
    BoxWithConstraints(modifier) {
        val short = maxHeight < 525.dp
        Column(if (short) Modifier.verticalScroll(rememberScrollState()).height(570.dp) else Modifier.fillMaxSize()) {
            TopBar(if (vm.solo) "Для себя" else "Вдвоём", back) {
                Text("${index + 1} / ${movies.size}", fontWeight = FontWeight.Bold, color = Muted)
            }
            LinearProgressIndicator(progress = { progress.value },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), color = Lilac, trackColor = Tile)
            Spacer(Modifier.height(9.dp))
            key(movie.id) {
                val scope = rememberCoroutineScope()
                var offset by remember { mutableFloatStateOf(0f) }
                var busy by remember { mutableStateOf(false) }
                var width by remember { mutableIntStateOf(1) }
                fun settle(yes: Boolean?, velocity: Float = 0f) {
                    if (busy || vm.page != Page.DECK) return
                    busy = true
                    if (yes != null) vm.swipe(movie.id, yes)
                    scope.launch {
                        if (yes == null) {
                            animate(offset, 0f, initialVelocity = velocity.coerceIn(-width * 2f, width * 2f),
                                animationSpec = spring(.74f, 520f)) { value, _ -> offset = value }
                        } else {
                            val target = width * if (yes) 1.53f else -1.53f
                            val duration = (225 - 17 * abs(velocity) / width).toInt().coerceIn(125, 225)
                            animate(offset, target, animationSpec = tween(duration, easing = SwipeOut)) { value, _ -> offset = value }
                            if (vm.page == Page.DECK) index = vm.position
                        }
                        busy = false
                    }
                }
                Box(Modifier.fillMaxWidth().weight(1f).onSizeChanged { width = it.width }.pointerInput(movie.id) {
                    val tracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = { tracker.resetTracking() },
                        onDragCancel = { settle(null) },
                        onDragEnd = {
                            val choice = if (abs(offset) >= width * .23f) offset > 0 else null
                            settle(choice, tracker.calculateVelocity().x)
                        }
                    ) { change, amount ->
                        change.consume()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        if (!busy) offset += amount
                    }
                }) {
                    val shape = RoundedCornerShape(28.dp)
                    movies.getOrNull(index + 1)?.let { next ->
                        FilmFace(next, vm.demo, Modifier.fillMaxSize().graphicsLayer {
                            val lifted = (abs(offset) / width).coerceIn(0f, 1f)
                            scaleX = .935f + .065f * lifted
                            scaleY = scaleX
                            translationY = 12.dp.toPx() * (1f - lifted)
                            alpha = .58f + .42f * lifted
                        }.clip(shape))
                    }
                    Box(Modifier.fillMaxSize().graphicsLayer {
                        translationX = offset
                        rotationZ = 11 * offset / width
                        translationY = -abs(offset) * .046f
                    }.clip(shape).clickable { if (!busy) detail = true }) {
                        FilmFace(movie, vm.demo, Modifier.fillMaxSize())
                        for (like in listOf(false, true)) {
                            val color = if (like) Lime else Coral
                            Box(Modifier.fillMaxSize().graphicsLayer {
                                val amount = (if (like) offset else -offset) / width
                                alpha = (amount / .23f).coerceIn(0f, 1f)
                            }.background(color.copy(.18f)), contentAlignment = Alignment.Center) {
                                Symbol(if (like) Icons.Rounded.Favorite else Icons.Rounded.Close, color)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    val pass = remember { MutableInteractionSource() }
                    val like = remember { MutableInteractionSource() }
                    FilledIconButton({ settle(false) }, Modifier.size(66.dp).pressScale(pass, .86f),
                        interactionSource = pass, colors = IconButtonDefaults.filledIconButtonColors(containerColor = Tile)) {
                        Icon(Icons.Rounded.Close, "Пропустить", Modifier.size(34.dp), tint = Coral)
                    }
                    RoundIcon(Icons.Rounded.Info, "О фильме", Lilac) { if (!busy) detail = true }
                    FilledIconButton({ settle(true) }, Modifier.size(66.dp).pressScale(like, .86f), interactionSource = like) {
                        Icon(Icons.Rounded.Favorite, "Нравится", Modifier.size(32.dp))
                    }
                }
            }
            Text("Влево — пропустить    •    Вправо — нравится", color = Muted, fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp), textAlign = TextAlign.Center)
        }
    }
    if (detail && vm.page == Page.DECK) Details(movie) { detail = false }
}

private val SwipeOut = CubicBezierEasing(.26f, .52f, .52f, 1f)

@Composable
private fun FilmFace(movie: Movie, demo: Boolean, modifier: Modifier) {
    Box(modifier) {
        Artwork(movie, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color.Transparent, .43f to Color.Transparent, .83f to Color(0xBE070913), 1f to Color(0xF9090A11)
        )))
        Text(if (demo) "Демо" else "ПоискКино", fontSize = 13.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(16.dp).background(Ink.copy(.72f), CircleShape)
                .padding(horizontal = 13.dp, vertical = 6.dp))
        Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
            Text(movie.genres.take(2).joinToString("  •  "), color = Lime, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(5.dp))
            Text(movie.title, style = headline.copy(fontSize = 30.sp, lineHeight = 33.sp),
                maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(7.dp))
            Text(movie.facts(), fontSize = 15.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Details(movie: Movie, dismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = state, containerColor = Tile) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
            .padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(movie.title, style = headline)
            Text(movie.facts(), color = Lime, fontWeight = FontWeight.Bold)
            Text(movie.genres.joinToString(" • "), color = Lilac)
            Text(movie.description.ifBlank { "У фильма пока нет описания." }, lineHeight = 24.sp)
            Action("Понятно") { scope.launch { state.hide(); if (!state.isVisible) dismiss() } }
        }
    }
}

@Composable
internal fun Result(vm: EveningModel) {
    val film = remember { vm.result }
    var detail by remember { mutableStateOf(false) }
    if (film == null) {
        Symbol(AppIcons.MovieFilter, Lilac)
        Title(if (vm.solo) "Подборка закончилась" else "Пока без совпадений")
        Hint("Попробуйте другой жанр или увеличьте время на просмотр.")
    } else {
        Text("Ваш выбор", color = Lime, style = headline)
        Spacer(Modifier.height(20.dp))
        Artwork(film, Modifier.width(178.dp).aspectRatio(.69f).clip(RoundedCornerShape(20.dp)).clickable { detail = true })
        Text(film.title, style = subheading, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 15.dp))
        Text(film.facts(), color = Muted, modifier = Modifier.padding(vertical = 7.dp))
        TextButton({ detail = true }) { Text("О фильме") }
        Text("Фильм добавлен в сохранённые", color = Muted, fontSize = 14.sp)
        if (detail) Details(film) { detail = false }
    }
    Spacer(Modifier.height(24.dp))
    Action("На главную", click = vm::back)
    if (vm.solo && vm.position < vm.movies.size) {
        TextButton(vm::more) { Text("Продолжить подбор") }
    }
}

@Composable
internal fun History(vm: EveningModel, modifier: Modifier) {
    var selected by remember { mutableStateOf<Movie?>(null) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        TopBar("Сохранённые", vm::back)
        if (vm.history.isEmpty()) {
            Spacer(Modifier.height(88.dp))
            Symbol(AppIcons.BookmarkBorder, Lilac)
            Title("Пока пусто")
            Hint("Здесь будут ваши мэтчи и фильмы, которые вы выбрали для себя.")
        } else {
            LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp)) {
                items(vm.history, key = Movie::id) { movie ->
                    Row(Modifier.animateItem().fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Tile)
                        .clickable { selected = movie }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Artwork(movie, Modifier.size(66.dp, 94.dp).clip(RoundedCornerShape(12.dp)))
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(movie.title, fontWeight = FontWeight.Bold)
                            Text(movie.facts(), color = Muted, fontSize = 13.sp)
                        }
                        RoundIcon(AppIcons.Bookmark, "Убрать из сохранённых", Lime) { vm.forget(movie) }
                    }
                }
            }
        }
    }
    selected?.let { Details(it) { selected = null } }
}
