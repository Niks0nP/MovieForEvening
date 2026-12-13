package com.niks0n.movieforevening.ui.artwork

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.random.Random

internal fun DrawScope.cosmos(art: String, r: Random) {
    val ember = art == "mars"
    val bright = if (ember) Color(0xFFFFCF84) else Color(0xFFCEFCFF)
    val mid = if (ember) Color(0xFFE06136) else Color(0xFF478998)
    val dark = if (ember) Color(0xFF501F29) else Color(0xFF10283A)
    sky(Color(0xFF050C19), mid, bright, dark)
    stars(r)
    val c = Offset(200f, 181f)
    if (art == "arrival") {
        drawOval(Brush.horizontalGradient(listOf(Color(0xFF05181B), Color(0xFF658B91)), 140f, 260f),
            Offset(140f, 47f), Size(120f, 243f))
    } else if (art == "space") {
        drawCircle(Brush.radialGradient(listOf(Color.White, bright.copy(.4f), Color.Transparent), c, 201f), 201f, c)
        rotate(-14f, c) {
            for (i in 1..30) {
                val a = 70 + r.nextFloat() * 32
                drawCircle(bright.copy(.32f), a, c, style = Stroke(r.nextFloat() * 4))
            }
            drawCircle(Color(0xFF051120), 74f, c)
            drawCircle(bright, 75f, c, style = Stroke(3f))
            for (i in 1..46) {
                val h = r.nextFloat() * 14
                drawOval(Color.White.copy(.36f), Offset(-60f, c.y - h), Size(520f, 2 * h), style = Stroke(1.4f))
            }
            drawLine(Color.White, Offset(-70f, c.y), Offset(470f, c.y), 4f)
        }
    } else {
        drawCircle(bright, if (ember) 66f else 143f, c)
        drawCircle(dark.copy(.9f), if (ember) 55f else 149f, c + Offset(32f, -23f))
    }
    ridge(r, bright, 365)
    ridge(r, mid, 395)
    ridge(r, dark, 430)
    block(mid, 0, 427, 400, 153)
    repeat(90) {
        block(bright.copy(.4f), r.nextInt(400), 428 + r.nextInt(152), 4 + r.nextInt(62), 1)
    }
    if (art != "arrival") {
        val suit = Color(0xFFF7EFE2)
        drawLine(dark, Offset(202f, 459f), Offset(245f, 540f), 13f)
        block(dark, 184, 398, 31, 42)
        block(suit, 187, 399, 24, 31)
        block(dark, 183, 401, 6, 25)
        block(suit, 179, 404, 6, 21)
        block(suit, 214, 404, 6, 21)
        block(suit, 188, 432, 9, 26)
        block(suit, 203, 432, 9, 26)
        block(dark, 187, 454, 11, 6)
        block(dark, 203, 454, 11, 6)
        drawCircle(suit, 13f, Offset(199f, 387f))
        drawOval(dark, Offset(188f, 381f), Size(20f, 13f))
        block(mid, 190, 406, 18, 12)
    }
}
