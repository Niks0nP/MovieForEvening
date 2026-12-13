package com.niks0n.movieforevening.ui.artwork

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.random.Random

internal fun DrawScope.skyline(art: String?, r: Random) {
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
