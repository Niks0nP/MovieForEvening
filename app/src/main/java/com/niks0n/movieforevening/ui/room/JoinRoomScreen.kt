package com.niks0n.movieforevening.ui.room

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.room.privateAddress
import com.niks0n.movieforevening.ui.SecondaryPagePreview
import com.niks0n.movieforevening.ui.components.Action
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.Hint
import com.niks0n.movieforevening.ui.components.Settle
import com.niks0n.movieforevening.ui.components.Symbol
import com.niks0n.movieforevening.ui.components.Title
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.appLetterSpacing
import com.niks0n.movieforevening.ui.theme.headline

@Composable
internal fun JoinRoomScreen(
    code: String,
    address: String,
    onCodeChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onConnect: () -> Unit,
) {
    var manual by remember { mutableStateOf(address.isNotEmpty()) }
    Symbol(AppIcons.Dialpad, appColors.secondary)
    Title(stringResource(R.string.enter_code))
    Hint(stringResource(R.string.room_code_hint))
    Spacer(Modifier.height(26.dp))
    OutlinedTextField(
        value = code,
        onValueChange = onCodeChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text(stringResource(R.string.six_digits)) },
        textStyle = headline.copy(fontSize = 30.sp, lineHeight = 38.sp, letterSpacing = appLetterSpacing(5f)),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        shape = RoundedCornerShape(20.dp),
    )
    TextButton(
        onClick = {
            manual = !manual
            if (!manual) onAddressChange("")
        },
    ) {
        Text(
            text = stringResource(if (manual) R.string.discover_automatically else R.string.manual_ip),
        )
    }
    AnimatedVisibility(
        visible = manual,
        enter = expandVertically(tween(265, easing = Settle), expandFrom = Alignment.Top) + fadeIn(),
        exit = shrinkVertically(tween(200), shrinkTowards = Alignment.Top) + fadeOut(),
    ) {
        Column {
            OutlinedTextField(
                value = address,
                onValueChange = onAddressChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.host_ip)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(20.dp),
            )
            Spacer(Modifier.height(8.dp))
            Hint(stringResource(R.string.manual_ip_hint))
        }
    }
    Spacer(Modifier.height(20.dp))
    val canConnect = code.length == 6 && (!manual || privateAddress(address) != null)

    Action(
        text = stringResource(R.string.connect),
        enabled = canConnect,
        click = onConnect,
    )
}

@Preview(locale = "ru")
@Composable
private fun JoinRoomScreenPreview() {
    SecondaryPagePreview(Page.JOIN) {
        JoinRoomScreen(
            code = "123456",
            address = "",
            onCodeChange = {},
            onAddressChange = {},
            onConnect = {},
        )
    }
}
