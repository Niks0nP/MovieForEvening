package com.niks0n.movieforevening.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import com.google.gson.Gson
import com.niks0n.movieforevening.model.Movie
import java.security.KeyStore
import java.util.concurrent.atomic.AtomicReference
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

internal class LocalStore(context: Context) {
    private val preferences = context.getSharedPreferences("glyanem", Context.MODE_PRIVATE)
    private val gson = Gson()

    // A recreated activity can read the latest selection even before serialization finishes.
    fun history() = pendingHistory.get() ?: runCatching {
        gson.fromJson(preferences.getString("history", "[]"), Array<Movie>::class.java)
            .filter(Movie::isValid)
    }.getOrDefault(emptyList())

    fun saveHistory(movies: List<Movie>) {
        val snapshot = movies.take(50)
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

    val configured get() = preferences.contains("catalog")

    private fun secret(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = "glyanem.catalog"
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
    }

    fun configure(token: String) {
        if (token.isEmpty()) {
            preferences.edit { remove("catalog") }
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secret())
        val bytes = cipher.iv + cipher.doFinal(token.toByteArray())
        preferences.edit { putString("catalog", Base64.encodeToString(bytes, Base64.NO_WRAP)) }
    }

    fun catalogKey(): String? {
        val saved = preferences.getString("catalog", null) ?: return null
        return runCatching {
            val bytes = Base64.decode(saved, Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(128, bytes, 0, 12))
            cipher.doFinal(bytes, 12, bytes.size - 12).toString(Charsets.UTF_8)
        }.getOrElse { throw IllegalStateException("Cannot decrypt catalog key", it) }
    }
}
