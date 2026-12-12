package com.niks0n.movieforevening

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import kotlin.math.max
import kotlin.random.Random

@Composable
internal fun Artwork(movie: Movie, modifier: Modifier) {
    Box(modifier.clipToBounds()) {
        Canvas(Modifier.fillMaxSize()) {
            val scale = max(size.width / 400, size.height / 580)
            withTransform({
                translate((size.width - 400 * scale) / 2, (size.height - 580 * scale) / 2)
                scale(scale, scale, Offset.Zero)
            }) {
                val rng = Random(movie.id.hashCode())
                when (movie.art) {
                    "space", "gravity", "arrival", "mars" -> cosmos(movie.art, rng)
                    "hotel" -> hotel()
                    else -> skyline(movie.art, rng)
                }
                // Grain softens the flat fills of the miniature screen prints.
                repeat(2100) {
                    drawCircle(Color.White.copy(alpha = rng.nextFloat() * .15f), rng.nextFloat() + .2f,
                        Offset(rng.nextFloat() * 400, rng.nextFloat() * 580))
                }
            }
        }
        if (movie.poster != null) {
            AsyncImage(model = movie.poster, contentDescription = null, modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop)
        }
    }
}

private fun DrawScope.block(color: Color, x: Int, y: Int, w: Int, h: Int) =
    drawRect(color, Offset(x.toFloat(), y.toFloat()), Size(w.toFloat(), h.toFloat()))

private fun DrawScope.sky(top: Color, middle: Color, horizon: Color, base: Color = horizon) {
    drawRect(Brush.verticalGradient(listOf(top, middle, horizon, base), endY = 580f), size = Size(400f, 580f))
}

private fun DrawScope.stars(r: Random) {
    repeat(190) {
        drawCircle(Color.White.copy(alpha = r.nextFloat()), r.nextFloat() * 1.5f,
            Offset(r.nextFloat() * 400, r.nextFloat() * 300))
    }
}

private fun DrawScope.ridge(r: Random, color: Color, y: Int) {
    val contour = Path().apply {
        moveTo(0f, 580f)
        for (i in 0..40) {
            val distance = kotlin.math.abs(20 - i)
            lineTo(i * 10f, y - distance * 3.8f - r.nextInt(26))
        }
        lineTo(400f, 580f)
        close()
    }
    drawPath(contour, color)
}

private fun DrawScope.cosmos(art: String, r: Random) {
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

private fun DrawScope.hotel() {
    val red = Color(0xFF963247)
    val pink = Color(0xFFFF99A4)
    val cream = Color(0xFFFFE6B4)
    val roof = Color(0xFF6D3349)
    sky(Color(0xFFFFC5BD), Color(0xFFFFE2C2), pink)
    drawCircle(cream, 115f, Offset(200f, 175f))
    ridge(Random(9), Color(0xFFC67C93), 280)
    for ((x, y, w) in listOf(Triple(8, 255, 384), Triple(43, 211, 314), Triple(129, 151, 142))) {
        block(roof, x + 7, y - 28, w - 14, 33)
        block(pink, x, y, w, 394 - y)
        block(red, x, y, w, 8)
        block(cream, x, y + 9, w, 5)
    }
    for (x in listOf(60, 200, 340)) {
        val y = if (x == 200) 119 else 179
        block(roof, x - 2, y - 62, 4, 69)
        block(red, x, y - 62, 32, 18)
    }
    for (y in 180..372 step 43) {
        for (x in 20..380 step 30) {
            if ((y < 210 && x !in 140..260) || (y < 245 && x !in 50..350)) continue
            block(cream, x - 10, y - 12, 20, 29)
            block(red, x - 7, y - 9, 14, 23)
            block(roof, x - 4, y - 7, 8, 21)
        }
    }
    block(red, 0, 389, 400, 191)
    block(cream, 0, 394, 400, 10)
    block(roof, 162, 393, 76, 80)
    drawCircle(roof, 38f, Offset(200f, 391f))
    block(cream, 0, 470, 400, 110)
    for (i in 0..5) block(red, 144 - i * 7, 470 + i * 8, 112 + i * 14, 4)
    for (x in listOf(30, 95, 305, 370)) {
        drawOval(Color(0xFF275050), Offset(x - 25f, 350f), Size(50f, 123f))
    }
}

private fun DrawScope.skyline(art: String?, r: Random) {
    val colors = when (art) {
        "jazz" -> listOf(0xFF191466, 0xFF8154CE, 0xFFFF9E76)
        "truman" -> listOf(0xFF096B9D, 0xFF91E0F5, 0xFFFFF1D0)
        "moon" -> listOf(0xFF377773, 0xFFA8B87C, 0xFFFFCB60)
        "sunrise" -> listOf(0xFF882961, 0xFFF67564, 0xFFFFDC9E)
        "train" -> listOf(0xFF213855, 0xFF9DABB2, 0xFFFFDAAA)
        "island" -> listOf(0xFF09233A, 0xFF10545A, 0xFFA5A68B)
        "heist" -> listOf(0xFF75275E, 0xFFE45052, 0xFFFFB754)
        "rope" -> listOf(0xFF320C24, 0xFFAE243E, 0xFFFA8442)
        "paris" -> listOf(0xFF2E3576, 0xFF2C78AC, 0xFFFFD488)
        "london" -> listOf(0xFF292544, 0xFF426571, 0xFFEACD94)
        "emotions" -> listOf(0xFF5636AC, 0xFFF4749D, 0xFFFFA841)
        "pines" -> listOf(0xFF213F51, 0xFF488380, 0xFFFBD09B)
        "spirits" -> listOf(0xFF911A47, 0xFFFF785B, 0xFFF8D6A9)
        "journey" -> listOf(0xFF455CAD, 0xFF78B4B7, 0xFFFAEFB2)
        else -> listOf(0xFF192045, 0xFF417299, 0xFFACCCCA)
    }.map { Color(it) }
    val dark = Color(0xFF0F1128)
    val warm = Color(0xFFFFEAAD)
    sky(colors[0], colors[1], colors[2], dark)
    stars(r)
    val sun = Offset(100 + r.nextFloat() * 210, 125 + r.nextFloat() * 120)
    drawCircle(warm, if (art == "jazz") 45f else 82f, sun)
    if (art == "jazz") drawCircle(colors[1], 43f, sun + Offset(16f, -12f))
    if (art == "pines" || art == "journey") {
        ridge(r, colors[0], 350)
        ridge(r, dark, 415)
        for (x in -20..420 step 25) {
            val top = 315f + r.nextFloat() * 85f
            drawPath(Path().apply {
                moveTo(x.toFloat(), top)
                lineTo(x - 24f, top + 110f)
                lineTo(x + 24f, top + 110f)
                close()
            }, dark)
        }
    } else if (art == "moon" || art == "island") {
        ridge(r, colors[0], 350)
        ridge(r, dark, 420)
        block(colors[1], 0, 420, 400, 160)
        block(warm, 195, 234, 21, 166)
        block(dark, 189, 225, 33, 14)
        block(warm, 194, 206, 23, 18)
        block(dark, 190, 200, 31, 6)
    } else {
        repeat(2) { layer ->
            for (x in 0..400 step 20) {
                val top = 260 + layer * 68 + r.nextInt(105)
                val width = 24 + r.nextInt(30)
                block(if (layer == 0) colors[0].copy(.73f) else dark, x, top, width, 580 - top)
                for (y in top + 8..457 step 12) {
                    if (r.nextBoolean()) block(warm.copy(.65f), x + 6, y, 6, 4)
                }
            }
        }
        if (art == "dream") rotate(180f, Offset(200f, 180f)) {
            for (x in 0..400 step 24) block(dark, x, 175 + r.nextInt(130), 25, 260)
        }
        if (art == "jazz" || art == "sunrise" || art == "paris") {
            val glow = Offset(87f, 173f)
            drawCircle(Brush.radialGradient(listOf(warm.copy(.7f), Color.Transparent), glow, 80f), 80f, glow)
            block(dark, 83, 189, 8, 290)
            drawCircle(warm, 19f, glow)
            block(dark, 63, 149, 48, 6)
            block(dark, 66, 191, 42, 8)
            block(dark, 84, 134, 6, 18)
            for (x in listOf(183f, 245f)) {
                val y = if (x == 183f) 269f else 252f
                drawCircle(dark, 14f, Offset(x, y))
                drawLine(dark, Offset(x, y + 12), Offset(x, y + 75), 24f)
                drawLine(dark, Offset(x, y + 25), Offset(214f, 211f), 8f)
                drawLine(dark, Offset(x, y + 24), Offset(2 * x - 214, 320f), 8f)
                if (x == 183f) drawPath(Path().apply {
                    moveTo(x, 289f); lineTo(139f, 366f); lineTo(219f, 366f); close()
                }, dark)
                drawLine(dark, Offset(x, y + 70), Offset(x - 25, 414f), 10f)
                drawLine(dark, Offset(x, y + 70), Offset(x + 24, 414f), 10f)
            }
        }
    }
}
