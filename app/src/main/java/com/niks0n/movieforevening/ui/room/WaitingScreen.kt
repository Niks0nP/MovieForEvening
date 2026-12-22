package com.niks0n.movieforevening.ui.room

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.niks0n.movieforevening.R
import com.niks0n.movieforevening.data.room.Invitation
import com.niks0n.movieforevening.ui.SecondaryPagePreview
import com.niks0n.movieforevening.ui.components.AppIcons
import com.niks0n.movieforevening.ui.components.Hint
import com.niks0n.movieforevening.ui.navigation.Page
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.appLetterSpacing
import com.niks0n.movieforevening.ui.theme.caption
import com.niks0n.movieforevening.ui.theme.control
import com.niks0n.movieforevening.ui.theme.headline

@Composable
internal fun WaitingScreen(invite: Invitation) {
    val colors = appColors
    Hint(stringResource(R.string.invite_hint))
    Spacer(Modifier.height(20.dp))
    BoxWithConstraints(
        modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
        contentAlignment = Alignment.TopEnd,
    ) {
        val sheepWidth = maxWidth * .48f
        val sheepHeight = sheepWidth * 2 / 3
        // The fleece ends at 84% of the artwork. Only the hooves hang over the card.
        RoomCard(invite, Modifier.padding(top = sheepHeight * .835f))
        Image(
            painter = painterResource(R.drawable.sheep_peeking),
            contentDescription = null,
            modifier = Modifier
                .padding(end = 10.dp)
                .size(sheepWidth, sheepHeight)
                .drawBehind {
                    fun pawShadow(x: Float) {
                        val center = Offset(size.width * x, size.height * .935f)
                        val radius = size.height * .16f
                        val ink = colors.onSecondaryContainer
                        val shadow = Brush.radialGradient(
                            colors = listOf(ink.copy(.42f), ink.copy(0f)),
                            center = center,
                            radius = radius,
                        )
                        drawCircle(shadow, radius, center)
                    }
                    pawShadow(.277f)
                    pawShadow(.725f)
                },
        )
    }
    Spacer(Modifier.height(26.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.waiting_for_connection),
            style = control,
        )
    }
    Spacer(Modifier.height(14.dp))
    Text(
        text = stringResource(R.string.trusted_wifi_hint),
        style = caption,
        color = colors.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun RoomCard(invite: Invitation, modifier: Modifier) {
    val colors = appColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.secondaryContainer, RoundedCornerShape(28.dp))
            .padding(top = 23.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.room_code),
            color = colors.onSecondaryContainer.copy(.72f),
            style = control,
        )
        Text(
            text = invite.code.chunked(3).joinToString(" "),
            color = colors.onSecondaryContainer,
            style = headline.copy(fontSize = 46.sp, lineHeight = 58.sp, letterSpacing = appLetterSpacing(2f)),
        )
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .drawBehind {
                    val r = 11.dp.toPx()
                    val y = size.height / 2
                    drawCircle(colors.background, r, Offset(0f, y))
                    drawCircle(colors.background, r, Offset(size.width, y))
                    drawLine(
                        colors.onSecondaryContainer.copy(.35f),
                        Offset(r * 2, y),
                        Offset(size.width - r * 2, y),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx())),
                    )
                },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = AppIcons.Wifi,
                contentDescription = null,
                modifier = Modifier.size(21.dp),
                tint = colors.onSecondaryContainer,
            )
            Spacer(Modifier.width(9.dp))
            Text(
                text = stringResource(R.string.room_address, invite.address),
                color = colors.onSecondaryContainer,
                style = control,
            )
        }
    }
}

@Preview(locale = "ru")
@Composable
private fun WaitingScreenPreview() {
    SecondaryPagePreview(Page.WAITING) {
        WaitingScreen(Invitation(code = "123456", address = "192.168.1.20"))
    }
}
