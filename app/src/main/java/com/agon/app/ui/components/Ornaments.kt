package com.agon.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.agon.app.data.MotionLevel
import kotlin.math.cos
import kotlin.math.sin

/** Eight-point star (khatam), the app's geometric signature. */
fun DrawScope.khatam(center: Offset, radius: Float, color: Color, rotation: Float = 0f, strokeWidth: Float = 2f, filled: Boolean = false) {
    val path = Path()
    for (i in 0 until 16) {
        val r = if (i % 2 == 0) radius else radius * 0.765f
        val a = Math.toRadians((i * 22.5 + rotation).toDouble())
        val x = center.x + r * cos(a).toFloat()
        val y = center.y + r * sin(a).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    if (filled) drawPath(path, color) else drawPath(path, color, style = Stroke(strokeWidth))
}

/** Slowly turning star lattice behind the screens; still when motion is reduced. */
@Composable
fun KhatamBackground(color: Color, modifier: Modifier = Modifier) {
    val angle: State<Float> = if (LocalMotion.current == MotionLevel.FULL) {
        rememberInfiniteTransition(label = "bg").animateFloat(
            0f, 45f, infiniteRepeatable(tween(60_000, easing = LinearEasing), RepeatMode.Restart), label = "angle",
        )
    } else remember { mutableFloatStateOf(0f) }
    Canvas(modifier) {
        val step = 132f * density
        var row = 0
        var y = 0f
        while (y < size.height + step) {
            var x = if (row % 2 == 0) 0f else step / 2
            while (x < size.width + step) {
                khatam(Offset(x, y), step * 0.28f, color, if (row % 2 == 0) angle.value else -angle.value, density)
                x += step
            }
            y += step * 0.75f
            row++
        }
    }
}
