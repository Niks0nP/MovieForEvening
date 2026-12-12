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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.ui.theme.*
import kotlinx.coroutines.launch
import java.text.NumberFormat
import kotlin.math.abs

@Composable
private fun Double.scoreText() = String.format(LocalMovieText.current.locale, "%.1f", this)

@Composable
internal fun Movie.facts(withRating: Boolean = true): String {
    val duration = durationText(minutes)
    val score = if (withRating) rating?.let { stringResource(R.string.score_kp, it.scoreText()) } else null
    val runtime = if (episodic) stringResource(R.string.per_episode, duration) else duration
    return listOfNotNull(year.toString(), runtime, score).joinToString(stringResource(R.string.meta_separator))
}

@Composable
private fun Movie.scores() = listOfNotNull(
    rating?.let { stringResource(R.string.score_kp, it.scoreText()) },
    imdbRating?.let { stringResource(R.string.score_imdb, it.scoreText()) }
).joinToString(stringResource(R.string.meta_separator))

@Composable
private fun Movie.genreNames(limit: Int = genres.size): String {
    val text = LocalMovieText.current
    return genres.take(limit).joinToString(stringResource(R.string.meta_separator), transform = text::genre)
}

@Composable
internal fun Deck(vm: EveningModel, modifier: Modifier, back: () -> Unit) {
    // Send the decision on release. The departing card remains local to this composition,
    // so a reply from the other phone can interrupt its exit at any frame.
    val movies = vm.movies
    var index by remember { mutableIntStateOf(vm.position) }
    LaunchedEffect(vm.page) {
        if (vm.page == Page.DECK) index = vm.position
    }
    val movie = movies.getOrNull(index) ?: return
    var detail by remember(movie.id) { mutableStateOf(false) }
    val progress = animateFloatAsState((index + 1f) / movies.size, tween(240, easing = Settle), label = "Deck progress")
    BoxWithConstraints(modifier) {
        val short = maxHeight < 525.dp
        Column(if (short) Modifier.verticalScroll(rememberScrollState()).height(570.dp) else Modifier.fillMaxSize()) {
            TopBar(stringResource(if (vm.solo) R.string.solo else R.string.together), back) {
                Text(stringResource(R.string.deck_position, index + 1, movies.size), style = control, color = Lilac,
                    modifier = Modifier.background(Lilac.copy(.11f), CircleShape)
                        .padding(vertical = 7.dp, horizontal = 14.dp))
            }
            Canvas(Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 13.dp).height(5.dp)) {
                val segments = if (movies.size <= 10) movies.size else 1
                val gap = 5.dp.toPx()
                val width = (size.width - gap * (segments - 1)) / segments
                repeat(segments) { i ->
                    val start = Offset(i * (width + gap), 0f)
                    val radius = CornerRadius(size.height / 2)
                    drawRoundRect(Raised, start, size.copy(width = width), radius)
                    val filled = (progress.value * segments - i).coerceIn(0f, 1f)
                    if (filled > 0) drawRoundRect(Lilac, start, size.copy(width = width * filled), radius)
                }
            }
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
                    val shape = RoundedCornerShape(32.dp)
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
                                Symbol(if (like) AppIcons.Heart else AppIcons.Cross, color)
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp)) {
                    VoteButton(stringResource(R.string.skip), AppIcons.Cross, Coral, Ink) { settle(false) }
                    VoteButton(stringResource(R.string.details), AppIcons.Info, Tile, Lilac, small = true) { if (!busy) detail = true }
                    VoteButton(stringResource(R.string.like), AppIcons.Heart, Lime, Ink) { settle(true) }
                }
            }
        }
    }
    if (detail && vm.page == Page.DECK) Details(movie) { detail = false }
}

private val SwipeOut = CubicBezierEasing(.26f, .52f, .52f, 1f)

@Composable
private fun RowScope.VoteButton(
    label: String, icon: ImageVector, fill: Color, tint: Color, small: Boolean = false, click: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(68.dp), contentAlignment = Alignment.Center) {
            FilledIconButton(click, Modifier.size(if (small) 54.dp else 68.dp).pressScale(source, .86f),
                interactionSource = source, shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = fill)) {
                Icon(icon, label, Modifier.size(if (small) 26.dp else 33.dp), tint = tint)
            }
        }
        Text(label, Modifier.clearAndSetSemantics { }.padding(top = 6.dp),
            style = caption.copy(fontWeight = FontWeight.Bold), color = Muted, textAlign = TextAlign.Center)
    }
}

@Composable
private fun FilmFace(movie: Movie, demo: Boolean, modifier: Modifier) {
    Box(modifier) {
        Artwork(movie, Modifier.fillMaxSize())
        Row(Modifier.padding(16.dp).background(Ink.copy(.74f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(AppIcons.MovieFilter, null, Modifier.size(16.dp), tint = Lime)
            Spacer(Modifier.width(6.dp))
            val source = stringResource(if (demo) R.string.demo else R.string.catalog_provider)
            Text(if (movie.kind == ContentType.MOVIE) source else stringResource(R.string.card_source, source, stringResource(movie.kind.label)),
                style = caption.copy(fontWeight = FontWeight.Bold))
        }
        movie.ageRating?.let { age ->
            Text(stringResource(R.string.age_value, age), Modifier.align(Alignment.TopEnd).padding(16.dp).background(Ink.copy(.74f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 7.dp), style = caption.copy(fontWeight = FontWeight.ExtraBold))
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(
            0f to Color.Transparent, .35f to Color(0x960B0910), 1f to Color(0xFB0D0B13)
        )).padding(start = 20.dp, end = 20.dp, top = 72.dp, bottom = 20.dp)) {
            Text(movie.genreNames(2), color = Lime,
                style = control.copy(fontSize = 15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Text(LocalMovieText.current.title(movie), style = headline.copy(fontSize = 32.sp, lineHeight = 34.sp),
                maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(10.dp))
            Text(movie.facts(withRating = false), style = caption.copy(fontSize = 15.sp), color = Paper.copy(.9f))
            val scores = movie.scores()
            if (scores.isNotEmpty()) {
                Spacer(Modifier.height(5.dp))
                Text(scores, style = caption.copy(fontWeight = FontWeight.ExtraBold), color = Lilac)
            }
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
            Text(LocalMovieText.current.title(movie), style = headline)
            Text(listOfNotNull(stringResource(movie.kind.label), movie.facts(withRating = false),
                movie.ageRating?.let { stringResource(R.string.age_value, it) })
                .joinToString(stringResource(R.string.meta_separator)), style = control.copy(fontSize = 16.sp), color = Lime)
            val scores = movie.scores()
            if (scores.isNotEmpty()) Text(scores, style = control)
            movie.grossUsd?.let { amount ->
                val value = NumberFormat.getIntegerInstance(LocalMovieText.current.locale).format(amount)
                Text(stringResource(R.string.worldwide_gross, value), style = caption, color = Muted)
            }
            Text(movie.genreNames(), style = control.copy(fontSize = 16.sp), color = Lilac)
            Text(LocalMovieText.current.description(movie).ifBlank { stringResource(R.string.missing_description) }, style = MaterialTheme.typography.bodyMedium,
                lineHeight = 24.sp)
            if (movie.id.startsWith("sample:")) {
                Text(stringResource(R.string.estimated_figures), style = caption, color = Muted)
            }
            Action(stringResource(R.string.got_it)) { scope.launch { state.hide(); if (!state.isVisible) dismiss() } }
        }
    }
}

@Composable
internal fun Result(vm: EveningModel, modifier: Modifier, back: () -> Unit) {
    val film = vm.result ?: return
    var detail by remember(film.id) { mutableStateOf(false) }
    BoxWithConstraints(modifier) {
        val compact = maxHeight < 670.dp
        val poster = minOf(maxWidth * .6f, ((maxHeight - 355.dp) * .68f).coerceIn(126.dp, 232.dp))
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
            .padding(bottom = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            TopBar(stringResource(R.string.your_pick), back)
            Spacer(Modifier.weight(1f))
            val shape = RoundedCornerShape(22.dp)
            Box(Modifier.padding(top = 20.dp, bottom = 31.dp).width(poster).aspectRatio(.68f),
                contentAlignment = Alignment.BottomCenter) {
                Box(Modifier.matchParentSize().rotate(-6f).background(Lilac, shape))
                Artwork(film, Modifier.fillMaxSize().clip(shape).border(2.dp, Paper, shape)
                    .clickable(onClickLabel = stringResource(R.string.details)) { detail = true })
                Icon(AppIcons.Heart, null, Modifier.offset(y = 18.dp).size(44.dp)
                    .background(Lime, CircleShape).padding(10.dp), tint = Ink)
            }
            Text(LocalMovieText.current.title(film), style = if (compact) subheading else MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center)
            Text(film.facts(), style = MaterialTheme.typography.bodyMedium, color = Muted,
                modifier = Modifier.padding(vertical = 6.dp))
            Text(stringResource(R.string.saved_status), color = Lilac, style = caption)
            Spacer(Modifier.weight(1.3f))
            Spacer(Modifier.height(18.dp))
            PickActions(vm.lastCard, vm::continueSelection, { detail = true }) { vm.endSelection() }
        }
    }
    if (detail) Details(film) { detail = false }
}

@Composable
internal fun PickActions(lastCard: Boolean, onContinue: () -> Unit, details: () -> Unit, finish: () -> Unit) {
    Action(stringResource(if (lastCard) R.string.view_results else R.string.continue_picking), click = onContinue)
    FlowRow(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        TextButton(details) { Text(stringResource(R.string.details), color = Lilac, fontSize = 16.sp) }
        TextButton(finish) { Text(stringResource(R.string.finish_picking), color = Paper, fontSize = 16.sp) }
    }
}

@Composable
internal fun FilmRow(
    movie: Movie,
    modifier: Modifier,
    open: () -> Unit,
    compact: Boolean = false,
    trailing: @Composable () -> Unit,
) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Tile)
        .clickable(onClick = open).padding(if (compact) 8.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
        val poster = if (compact) Modifier.size(49.dp, 70.dp) else Modifier.size(66.dp, 94.dp)
        Artwork(movie, poster.clip(RoundedCornerShape(12.dp)))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(LocalMovieText.current.title(movie), style = control)
            Spacer(Modifier.height(4.dp))
            Text(movie.facts(), color = Muted, style = caption.copy(fontSize = 13.sp))
        }
        trailing()
    }
}

@Composable
internal fun History(vm: EveningModel, modifier: Modifier) {
    var selected by remember { mutableStateOf<Movie?>(null) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        TopBar(stringResource(R.string.saved_titles), vm::back)
        if (vm.history.isEmpty()) {
            Spacer(Modifier.weight(1f))
            CinemaDuo(Modifier.height(156.dp))
            Title(stringResource(R.string.nothing_saved))
            Hint(stringResource(R.string.saved_hint))
            Spacer(Modifier.weight(1.6f))
        } else {
            LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp)) {
                items(vm.history, key = Movie::id) { movie ->
                    FilmRow(movie, Modifier.animateItem(), { selected = movie }) {
                        RoundIcon(AppIcons.Bookmark, stringResource(R.string.unsave), Lime) { vm.forget(movie) }
                    }
                }
            }
        }
    }
    selected?.let { Details(it) { selected = null } }
}
