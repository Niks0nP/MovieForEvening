package com.niks0n.movieforevening.ui.result

import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.niks0n.movieforevening.R
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch

/** Preload once per room. A fast first match can wait for decoding without delaying the animation. */
@Composable
internal fun rememberMatchSound(inRoom: Boolean): () -> Unit {
    if (!inRoom) return {}

    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val ready = remember { CompletableDeferred<() -> Unit>() }
    DisposableEffect(Unit) {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val pool = SoundPool.Builder().setMaxStreams(1).setAudioAttributes(attributes).build()
        pool.setOnLoadCompleteListener { player, sample, status ->
            if (status == 0) ready.complete { player.play(sample, 1f, 1f, 1, 0, 1f) }
            else ready.cancel()
        }
        if (pool.load(context, R.raw.match_confirm, 1) == 0) ready.cancel()
        onDispose {
            ready.cancel()
            pool.setOnLoadCompleteListener(null)
            pool.release()
        }
    }
    return { scope.launch { ready.await().invoke() } }
}
