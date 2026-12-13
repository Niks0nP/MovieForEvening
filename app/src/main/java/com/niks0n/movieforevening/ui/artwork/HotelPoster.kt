package com.niks0n.movieforevening.ui.artwork

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.random.Random

internal fun DrawScope.hotel() {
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
