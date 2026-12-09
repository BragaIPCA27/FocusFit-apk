package com.focusfit.app.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class Piece(val x: Float, val delay: Float, val speed: Float, val drift: Float, val spin: Float, val colorIndex: Int, val wide: Boolean)

/**
 * A short burst of falling confetti over its parent, in the theme's colours. Plays once, then calls [onFinished].
 * It doesn't take touches, so the screen underneath keeps working.
 */
@Composable
fun Confetti(onFinished: () -> Unit, modifier: Modifier = Modifier, pieces: Int = 70, durationMillis: Int = 2_200) {
    val colors = with(MaterialTheme.colorScheme) { listOf(primary, secondary, tertiary, primaryContainer, error) }
    val bits = remember {
        List(pieces) {
            Piece(
                x = Random.nextFloat(),
                delay = Random.nextFloat() * 0.35f,
                speed = 0.8f + Random.nextFloat() * 0.6f,
                drift = (Random.nextFloat() - 0.5f) * 0.25f,
                spin = (Random.nextFloat() - 0.5f) * 1_080f,
                colorIndex = it % 5,
                wide = Random.nextBoolean(),
            )
        }
    }
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        time.animateTo(1f, tween(durationMillis, easing = LinearEasing))
        onFinished()
    }
    val pieceSize = with(LocalDensity.current) { 8.dp.toPx() }
    Canvas(modifier.fillMaxSize()) {
        val t = time.value
        bits.forEach { p ->
            val local = ((t - p.delay) / (1f - p.delay)).coerceIn(0f, 1f)
            if (local <= 0f || local >= 1f) return@forEach
            val y = -pieceSize + local * p.speed * (size.height + pieceSize * 2)
            val x = (p.x + p.drift * local + 0.02f * sin(local * 12f + p.x * 6f)) * size.width
            val w = if (p.wide) pieceSize * 1.6f else pieceSize * 0.8f
            val h = pieceSize * (0.6f + 0.4f * cos(local * 10f + p.spin))
            rotate(p.spin * local, pivot = Offset(x, y)) {
                drawRect(
                    color = colors[p.colorIndex].copy(alpha = 1f - local * local),
                    topLeft = Offset(x - w / 2, y - h / 2),
                    size = Size(w, h),
                )
            }
        }
    }
}
