package com.niks0n.movieforevening.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import coil3.imageLoader
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.ui.home.homeBackdrop
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.navigation.PageTransitions
import com.niks0n.movieforevening.ui.result.MatchScreen
import com.niks0n.movieforevening.ui.result.rememberMatchSound
import com.niks0n.movieforevening.ui.text.UserMessage
import com.niks0n.movieforevening.ui.theme.appColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun EveningApp(vm: EveningViewModel) {
    val context = LocalContext.current
    // Initialize Coil while the catalog is in flight, before the first poster is composed.
    if (vm.page == Page.LOADING && (vm.online || !vm.solo)) {
        LaunchedEffect(context) {
            withContext(Dispatchers.IO) { context.applicationContext.imageLoader }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) vm.start() else vm.fail(UserMessage(R.string.error_local_permission))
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
    val playMatchSound = rememberMatchSound(inRoom = vm.inRoom)
    val back: () -> Unit = { if (confirmExit) leave = true else vm.back() }
    if (leave && confirmExit) {
        AlertDialog(
            onDismissRequest = { leave = false },
            title = { Text(stringResource(R.string.leave_room_title)) },
            text = { Text(stringResource(R.string.leave_room_hint)) },
            confirmButton = { TextButton({ leave = false; vm.back() }) { Text(stringResource(R.string.leave)) } },
            dismissButton = { TextButton({ leave = false }) { Text(stringResource(R.string.stay)) } },
        )
    }
    LaunchedEffect(confirmExit) { if (!confirmExit) leave = false }
    Surface(
        color = appColors.background,
        modifier = Modifier.fillMaxSize(),
    ) {
        val preview = if (confirmExit || vm.page in listOf(Page.LOADING, Page.WAITING)) null else vm.backTarget()
        PageTransitions(
            page = vm.page,
            preview = preview,
            back = back,
        ) { page ->
            if (page == Page.MATCH) {
                vm.result?.let { film ->
                    key(film.id) {
                        MatchScreen(
                            movie = film,
                            lastCard = vm.lastCard,
                            onContinue = vm::continueSelection,
                            playMatchSound = playMatchSound,
                        ) { vm.endSelection() }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (page == Page.HOME) Modifier.homeBackdrop(appColors) else Modifier)
                        .safeDrawingPadding()
                        .imePadding(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    EveningContent(
                        vm = vm,
                        page = page,
                        back = back,
                        start = start,
                    )
                }
            }
        }
    }
}
