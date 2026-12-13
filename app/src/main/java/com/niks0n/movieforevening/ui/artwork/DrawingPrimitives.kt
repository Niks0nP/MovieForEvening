package com.niks0n.movieforevening.ui.artwork

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.random.Random

internal fun DrawScope.block(color: Color, x: Int, y: Int, w: Int, h: Int) =
    drawRect(color, Offset(x.toFloat(), y.toFloat()), Size(w.toFloat(), h.toFloat()))

internal fun DrawScope.sky(top: Color, middle: Color, horizon: Color, base: Color = horizon) {
    drawRect(Brush.verticalGradient(listOf(top, middle, horizon, base), endY = 580f), size = Size(400f, 580f))
}

internal fun DrawScope.stars(r: Random) {
    repeat(190) {
        drawCircle(Color.White.copy(alpha = r.nextFloat()), r.nextFloat() * 1.5f,
            Offset(r.nextFloat() * 400, r.nextFloat() * 300))
    }
}

internal fun DrawScope.ridge(r: Random, color: Color, y: Int) {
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
