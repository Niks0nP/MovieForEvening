package com.niks0n.movieforevening

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import com.google.gson.Gson
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal class LocalStore(context: Context) {
    private val samples = SampleCatalog(context::getString)
    private val preferences = context.getSharedPreferences("glyanem", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun history() = runCatching {
        gson.fromJson(preferences.getString("history", "[]"), Array<Movie>::class.java)
            .filter(Movie::isValid)
    }.getOrDefault(emptyList())

    fun saveHistory(movies: List<Movie>) {
        preferences.edit { putString("history", gson.toJson(movies.take(50))) }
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

    fun catalog(): MovieCatalog {
        val saved = preferences.getString("catalog", null) ?: return samples
        return runCatching {
            val bytes = Base64.decode(saved, Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secret(), GCMParameterSpec(128, bytes, 0, 12))
            PoiskKinoCatalog(cipher.doFinal(bytes, 12, bytes.size - 12).toString(Charsets.UTF_8))
        }.getOrElse { throw CatalogError(CatalogIssue.REENTER_KEY) }
    }
}
