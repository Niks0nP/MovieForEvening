package com.niks0n.movieforevening.ui.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.ui.components.Action
import com.niks0n.movieforevening.ui.theme.appColors

@Composable
internal fun PickActions(
    lastCard: Boolean,
    onContinue: () -> Unit,
    details: () -> Unit,
    finish: () -> Unit,
) {
    Action(
        text = stringResource(if (lastCard) R.string.view_results else R.string.continue_picking),
        click = onContinue,
    )
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        TextButton(details) {
            Text(
                text = stringResource(R.string.details),
                color = appColors.secondary,
                fontSize = 16.sp,
            )
        }
        TextButton(finish) {
            Text(
                text = stringResource(R.string.finish_picking),
                color = appColors.onSurface,
                fontSize = 16.sp,
            )
        }
    }
}
