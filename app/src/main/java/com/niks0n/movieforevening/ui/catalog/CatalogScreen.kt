package com.niks0n.movieforevening.ui.catalog

import android.content.Intent
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.ui.components.Action
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.Hint
import com.niks0n.movieforevening.ui.components.SectionLabel
import com.niks0n.movieforevening.ui.components.Symbol
import com.niks0n.movieforevening.ui.components.Title
import com.niks0n.movieforevening.ui.text.LocalMovieText
import com.niks0n.movieforevening.ui.theme.Coral
import com.niks0n.movieforevening.ui.theme.Lilac

@Composable
internal fun CatalogScreen(configured: Boolean, onConfigure: (String) -> Boolean) {
    var input by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    val context = LocalContext.current
    Symbol(AppIcons.MovieFilter, Lilac)
    Title(stringResource(if (configured) R.string.catalog_provider else R.string.demo_catalog))
    if (configured) {
        Hint(stringResource(R.string.key_saved_hint))
    } else {
        val count = LocalMovieText.current.samples.movies.size
        Hint(pluralStringResource(R.plurals.demo_catalog_hint, count, count))
    }
    SectionLabel(stringResource(if (configured) R.string.replace_key else R.string.connect_catalog))
    OutlinedTextField(input, { input = it.trim().take(256); failed = false },
        Modifier.fillMaxWidth(), placeholder = { Text(stringResource(R.string.api_key)) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = PasswordVisualTransformation(), shape = RoundedCornerShape(20.dp))
    if (failed) Text(stringResource(R.string.save_key_error), color = Coral)
    Spacer(Modifier.height(14.dp))
    Action(stringResource(R.string.save_key), enabled = input.isNotBlank() && input.all { it.code in 33..126 }) {
        failed = !onConfigure(input)
    }
    TextButton({
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, "https://t.me/poiskkinodev_bot".toUri())) }
            .onFailure { android.widget.Toast.makeText(context, R.string.telegram_bot, android.widget.Toast.LENGTH_LONG).show() }
    }) { Text(stringResource(R.string.get_key)) }
    if (configured) {
        Action(stringResource(R.string.remove_key), main = false) { failed = !onConfigure("") }
    }
    Spacer(Modifier.height(20.dp))
    Hint(stringResource(R.string.key_privacy))
}
