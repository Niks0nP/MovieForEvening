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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.ui.theme.*

@Composable
internal fun EveningApp(vm: EveningModel) {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) vm.start() else vm.fail(Message(R.string.error_local_permission))
    }
    val start: () -> Unit = {
        if (!vm.solo && Build.VERSION.SDK_INT >= 37 &&
            context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK) else vm.start()
    }
    val view = LocalView.current
    val playing = vm.inRoom || vm.page == Page.WAITING || vm.page == Page.DECK
    DisposableEffect(playing) {
        view.keepScreenOn = playing
        onDispose { view.keepScreenOn = false }
    }
    var leave by remember { mutableStateOf(false) }
    val confirmExit = vm.inRoom
    val back: () -> Unit = { if (confirmExit) leave = true else vm.back() }
    if (leave && confirmExit) {
        AlertDialog(
            onDismissRequest = { leave = false },
            title = { Text(stringResource(R.string.leave_room_title)) },
            text = { Text(stringResource(R.string.leave_room_hint)) },
            confirmButton = { TextButton({ leave = false; vm.back() }) { Text(stringResource(R.string.leave)) } },
            dismissButton = { TextButton({ leave = false }) { Text(stringResource(R.string.stay)) } }
        )
    }
    LaunchedEffect(confirmExit) { if (!confirmExit) leave = false }
    Surface(color = Ink, modifier = Modifier.fillMaxSize()) {
        val preview = if (confirmExit || vm.page in listOf(Page.LOADING, Page.WAITING)) null else vm.backTarget()
        PageTransitions(vm.page, preview, back) { page ->
            if (page == Page.MATCH) {
                vm.result?.let { film ->
                    key(film.id) {
                        MatchScreen(film, vm.lastCard, vm::continueSelection) { vm.endSelection() }
                    }
                }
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
    val frame = Modifier.widthIn(max = 530.dp).fillMaxSize()
        .padding(horizontal = if (page == Page.DECK) 16.dp else 20.dp)
    when (page) {
        Page.HOME -> Home(vm, frame)
        Page.FILTERS -> Filters(vm, frame, back, start)
        Page.EXTRA_FILTERS -> ExtraFilters(vm, frame, back)
        Page.RESULT -> Result(vm, frame, back)
        Page.DECK -> key(vm.movies) { Deck(vm, frame, back) }
        Page.RECAP -> Recap(vm, frame, back)
        Page.HISTORY -> History(vm, frame)
        else -> Column(frame.verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            TopBar(when (page) {
                Page.CATALOG -> stringResource(R.string.catalog)
                Page.JOIN -> stringResource(R.string.join_room)
                Page.WAITING -> stringResource(R.string.your_room)
                else -> stringResource(R.string.app_name)
            }, back)
            Spacer(Modifier.height(18.dp))
            when (page) {
                Page.CATALOG -> Catalog(vm)
                Page.JOIN -> Join(vm, start)
                Page.WAITING -> remember { vm.invite }?.let { Waiting(it) }
                Page.ERROR -> {
                    Symbol(AppIcons.ErrorOutline, Coral)
                    Title(stringResource(R.string.something_wrong))
                    Hint(vm.error.localized())
                    Spacer(Modifier.height(32.dp))
                    Action(stringResource(R.string.return_to_previous), click = vm::back)
                }
                Page.LOADING, Page.FINISHING -> {
                    Spacer(Modifier.height(84.dp))
                    CircularProgressIndicator()
                    Title(stringResource(if (page == Page.FINISHING) R.string.finished_picking else R.string.please_wait))
                    Hint(stringResource(if (page == Page.FINISHING) R.string.waiting_for_partner else R.string.preparing_deck))
                }
                else -> Unit
            }
        }
    }
}

@Composable
internal fun TopBar(label: String, back: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 66.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(AppIcons.Back, stringResource(R.string.back), click = back)
        Spacer(Modifier.width(12.dp))
        Text(label, Modifier.weight(1f), style = subheading)
        trailing()
    }
}

@Composable
internal fun RoundIcon(icon: ImageVector, label: String, tint: Color = Paper, click: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    IconButton(click, Modifier.size(48.dp).pressScale(source, .87f).background(Tile, CircleShape),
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
    Text(text, style = MaterialTheme.typography.bodyMedium, color = Muted,
        textAlign = if (center) TextAlign.Center else TextAlign.Start)
}

@Composable
internal fun Action(text: String, icon: ImageVector? = null, main: Boolean = true, enabled: Boolean = true, click: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Button(onClick = click, enabled = enabled, shape = CircleShape, interactionSource = source,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (main) Lime else Tile,
            contentColor = if (main) Ink else Paper),
        modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp).pressScale(source)) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(23.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = control, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun CinemaDuo(modifier: Modifier) {
    Image(painterResource(R.drawable.evening_duo), contentDescription = null, modifier = modifier.fillMaxWidth())
}

@Composable
private fun Home(vm: EveningModel, modifier: Modifier) {
    BoxWithConstraints(modifier) {
        val compact = maxHeight < 670.dp
        val showDemo = maxWidth >= 310.dp && !vm.configured
        val posterHeight = (maxHeight * if (compact) .285f else .33f).coerceIn(145.dp, 280.dp)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                .padding(bottom = if (compact) 6.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = 68.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(33.dp), contentAlignment = Alignment.Center) {
                    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(57.dp))
                }
                Text(stringResource(R.string.app_name), Modifier.padding(start = 7.dp).weight(1f),
                    style = headline.copy(fontSize = 26.sp, lineHeight = 30.sp, letterSpacing = (-1).sp))
                RoundIcon(AppIcons.BookmarkBorder, stringResource(R.string.saved_titles), click = vm::collection)
                Spacer(Modifier.width(8.dp))
                val source = remember { MutableInteractionSource() }
                Row(
                    Modifier.heightIn(min = 48.dp).pressScale(source).background(Tile, CircleShape)
                        .clickable(interactionSource = source, indication = null,
                            onClickLabel = stringResource(R.string.catalog_settings), onClick = vm::settings)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showDemo) {
                        Text(stringResource(R.string.demo), style = MaterialTheme.typography.labelMedium, color = Lilac)
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(AppIcons.Tune, stringResource(R.string.catalog_settings), Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.weight(1f))
            CinemaDuo(Modifier.fillMaxWidth().height(posterHeight))
            Spacer(Modifier.height(if (compact) 6.dp else 12.dp))
            Text(stringResource(R.string.home_title), style = headline.copy(
                fontSize = if (compact) 37.sp else 44.sp, lineHeight = if (compact) 38.sp else 45.sp,
                letterSpacing = (-1.6).sp), textAlign = TextAlign.Center)
            Spacer(Modifier.height(if (compact) 10.dp else 14.dp))
            Hint(stringResource(R.string.home_hint))
            Spacer(Modifier.weight(1.3f))
            Spacer(Modifier.height(if (compact) 18.dp else 24.dp))
            Action(stringResource(R.string.create_room), AppIcons.Pair) { vm.setup(false) }
            Spacer(Modifier.height(10.dp))
            Action(stringResource(R.string.join_by_code), AppIcons.Dialpad, false, click = vm::joinForm)
            TextButton({ vm.setup(true) }, Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(top = 4.dp)) {
                Icon(AppIcons.Person, null, Modifier.size(20.dp), tint = Lilac)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.choose_solo), style = control.copy(fontSize = 16.sp), color = Lilac)
            }
        }
    }
}
