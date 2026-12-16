package com.niks0n.movieforevening.ui.result

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.niks0n.movieforevening.ui.components.Settle
import com.niks0n.movieforevening.ui.theme.Lilac
import com.niks0n.movieforevening.ui.theme.Lime
import com.niks0n.movieforevening.ui.theme.appColors
import com.niks0n.movieforevening.ui.theme.isLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Mint = Color(0xFFA8FFD6)
private val Violet = Color(0xFFA378FF)
private val WhiteLight = Color(0xFFFFFFF6)

internal fun Modifier.matchBackdrop(colors: ColorScheme) = drawWithCache {
    val light = colors.isLight
    val purple = Brush.radialGradient(
        if (light) listOf(Color(0xFFE4D5FF), Color(0xFFF6EFFF), colors.background)
        else listOf(Color(0xFF362251), Color(0xFF1E182F), colors.background),
        center = Offset(size.width * .28f, size.height * .34f), radius = size.height * .58f
    )
    val green = Brush.radialGradient(
        listOf(Lime.copy(if (light) .27f else .15f), Color.Transparent),
        center = Offset(size.width * .92f, size.height * .48f), radius = size.minDimension * .65f
    )
    onDrawBehind {
        drawRect(purple)
        drawRect(green)
    }
}

// Cached separately from the moving light so the halo never needs a per-frame blur.
@Composable
internal fun BoxScope.PosterGlow(time: State<Float>) {
    val colors = appColors
    Spacer(Modifier.matchParentSize().drawWithCache {
        val rim = Brush.linearGradient(
            0f to Lilac, .28f to Violet, .53f to Mint, .74f to Lime, 1f to WhiteLight,
            start = Offset(0f, size.height * .72f), end = Offset(size.width, size.height * .31f)
        )
        val radius = CornerRadius(23.dp.toPx())
        val halo = listOf(96f to .026f, 68f to .04f, 46f to .06f, 30f to .09f, 18f to .13f, 10f to .21f, 6f to .34f)
            .map { (width, strength) -> Stroke(width.dp.toPx()) to strength }
        onDrawBehind {
            halo.forEach { (stroke, alpha) -> drawRoundRect(rim, cornerRadius = radius, alpha = alpha, style = stroke) }
            drawRoundRect(rim, cornerRadius = radius)
            drawRoundRect(WhiteLight, cornerRadius = radius, style = Stroke(1.2.dp.toPx()), alpha = .87f)
        }
    })
    Spacer(Modifier.matchParentSize().drawWithCache {
        val dust = List(36) { i ->
            val theta = i * 2.4f
            val radius = .61f + (i * 13 % 17) / 85f
            Offset(cos(theta) * size.width, sin(theta) * size.height) * radius
        }
        val spark = star()
        onDrawBehind {
            val t = time.value
            val burst = Settle.transform(t.phase(95, 1350))
            val energy = sin(t.phase(100, 1460) * PI).toFloat().coerceAtLeast(0f)
            dust.forEachIndexed { i, ray ->
                val color = when (i % 3) { 0 -> colors.secondary; 1 -> colors.primary; else -> WhiteLight }
                val pos = center + ray * (.58f + .42f * burst)
                val intensity = (.35f + .65f * energy) * t.phase(95, 390)
                if (i % 5 == 0) {
                    glint(spark, pos, (3 + i % 4).dp.toPx() * (1f + energy), color, intensity)
                } else {
                    drawCircle(color, (1 + i % 3 * .32f).dp.toPx(), pos, alpha = intensity)
                }
            }
        }
    })
}

@Composable
internal fun BoxScope.FrameLights(time: State<Float>) {
    val colors = appColors
    Spacer(Modifier.matchParentSize().drawWithCache {
        val r = 23.dp.toPx()
        val frame = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, r, r)) }
        val measure = PathMeasure().apply { setPath(frame, true) }
        val spark = star()
        val shine = Brush.radialGradient(listOf(WhiteLight.copy(.85f), WhiteLight.copy(.15f), Color.Transparent),
            center = Offset.Zero, radius = 30.dp.toPx())
        val twinkles = listOf(
            Offset(-size.width * .135f, size.height * .18f) to 10.dp.toPx(),
            Offset(size.width * 1.14f, size.height * .68f) to 12.dp.toPx(),
            Offset(size.width * 1.09f, size.height * .74f) to 5.dp.toPx(),
        )
        onDrawBehind {
            val t = time.value
            val sweep = Settle.transform(t.phase(155, 1800))
            val pulse = sin(t.phase(180, 1770) * PI).toFloat().coerceAtLeast(0f)
            val alpha = t.phase(130, 315)
            // Two highlights follow the actual rounded outline. They settle on opposite corners.
            repeat(2) { side ->
                val fraction = (.012f + side * .5f + .5f * sweep) % 1f
                val point = measure.getPosition(measure.length * fraction)
                if (pulse > 0f) {
                    for (i in 1..22) {
                        val tail = (fraction - .0025f * i + 1f) % 1f
                        drawCircle(WhiteLight, 1.84.dp.toPx(), measure.getPosition(tail * measure.length),
                            alpha = (1 - i / 23f) * pulse * alpha)
                    }
                }
                withTransform({ translate(point.x, point.y) }) {
                    drawCircle(shine, 30.dp.toPx(), Offset.Zero, alpha = alpha * (.6f + .4f * pulse))
                }
                glint(spark, point, (12 + pulse * 8).dp.toPx(), WhiteLight, alpha)
            }
            twinkles.forEachIndexed { i, (pos, radius) ->
                glint(spark, pos, radius * (1f + .42f * pulse), if (i == 0) colors.secondary else colors.primary, alpha)
            }
        }
    })
}

private fun star() = Path().apply {
    moveTo(0f, -1f)
    quadraticTo(.045f, -.06f, .8f, 0f)
    quadraticTo(.045f, .06f, 0f, 1f)
    quadraticTo(-.045f, .06f, -.8f, 0f)
    quadraticTo(-.045f, -.06f, 0f, -1f)
    close()
}

private fun DrawScope.glint(path: Path, pos: Offset, radius: Float, color: Color, strength: Float) {
    withTransform({
        translate(pos.x, pos.y)
        scale(radius, radius, pivot = Offset.Zero)
    }) { drawPath(path, color, alpha = strength) }
}
