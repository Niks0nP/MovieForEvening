package com.niks0n.movieforevening.data.local

import android.content.Context
import androidx.core.content.edit
import com.google.gson.Gson
import com.niks0n.movieforevening.model.Movie
import com.niks0n.movieforevening.model.ThemeMode
import java.security.KeyStore
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

internal class LocalStore(context: Context) {
    private val preferences = context.getSharedPreferences("glyanem", Context.MODE_PRIVATE)
    private val gson by lazy { Gson() }

    // A recreated activity can read the latest selection even before serialization finishes.
    fun history(): List<Movie> {
        pendingHistory.get()?.let { return it }
        return runCatching {
            val saved = preferences.getString("history", null) ?: return emptyList()
            gson.fromJson(saved, Array<Movie>::class.java).filter(Movie::isValid)
        }.getOrDefault(emptyList())
    }

    fun saveHistory(movies: List<Movie>) {
        val snapshot = movies.toList()
        pendingHistory.set(snapshot)
        historyWriter.launch {
            if (pendingHistory.get() !== snapshot) return@launch
            try {
                preferences.edit { putString("history", gson.toJson(snapshot)) }
            } finally {
                pendingHistory.compareAndSet(snapshot, null)
            }
        }
    }

    private companion object {
        // Keep writes ordered across screen rotations and let them finish after the activity closes.
        val historyWriter = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
        val pendingHistory = AtomicReference<List<Movie>?>()
    }

    init {
        // Discard the old encrypted credential on upgrade. Never read or decrypt it.
        if (preferences.contains("catalog")) {
            preferences.edit { remove("catalog") }
            historyWriter.launch {
                runCatching {
                    KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry("glyanem.catalog")
                }
            }
        }
    }

    var themeMode: ThemeMode
        get() {
            val saved = preferences.getString("themeMode", null)
            return ThemeMode.entries.firstOrNull { it.key == saved } ?: ThemeMode.SYSTEM
        }
        set(value) { preferences.edit { putString("themeMode", value.key) } }

    var online: Boolean
        get() = preferences.getBoolean("onlineCatalog", true)
        set(value) { preferences.edit { putBoolean("onlineCatalog", value) } }
}
