package com.focusfit.app.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.focusfit.app.domain.tr
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Accent colours for the three daily rings, tuned separately for light and dark backgrounds. */
data class RingPalette(val move: Color, val water: Color, val habits: Color)

@Composable
fun ringPalette(): RingPalette =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        RingPalette(move = Color(0xFF6FD69C), water = Color(0xFF7CC4F5), habits = Color(0xFFF5B862))
    } else {
        RingPalette(move = Color(0xFF1F9D5C), water = Color(0xFF2382CC), habits = Color(0xFFE08A1E))
    }

/** One ring: [progress] 0..1 (values above 1 are drawn full). */
data class Ring(val progress: Float, val color: Color)

/** Concentric progress rings, outermost first. Animates when values change. */
@Composable
fun ActivityRings(rings: List<Ring>, modifier: Modifier = Modifier, size: Dp = 120.dp, stroke: Dp = 13.dp, gap: Dp = 3.dp) {
    val animated = rings.mapIndexed { i, r ->
        val p by animateFloatAsState(r.progress.coerceIn(0f, 1f), animationSpec = tween(800), label = "ring $i")
        r.copy(progress = p)
    }
    Canvas(modifier.size(size)) {
        val s = stroke.toPx()
        animated.forEachIndexed { i, r ->
            val inset = s / 2 + i * (s + gap.toPx())
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            drawArc(r.color.copy(alpha = 0.18f), 0f, 360f, false, topLeft, arcSize, style = Stroke(s))
            if (r.progress > 0f) {
                drawArc(r.color, -90f, 360f * r.progress.coerceAtLeast(0.02f), false, topLeft, arcSize, style = Stroke(s, cap = StrokeCap.Round))
            }
        }
    }
}

/** Label + "value" line next to the rings, coloured like its ring. */
@Composable
fun RingLegend(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * A small week bar chart: one rounded bar per value, the last one highlighted (today).
 * [goal] draws a faint dashed-looking guide line when set.
 */
@Composable
fun MiniBars(values: List<Int>, color: Color, modifier: Modifier = Modifier, goal: Int? = null, description: String = "") {
    val max = (listOfNotNull(values.maxOrNull(), goal).maxOrNull() ?: 1).coerceAtLeast(1)
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Canvas(modifier.height(40.dp).fillMaxWidth().semantics { contentDescription = description }) {
        val n = values.size.coerceAtLeast(1)
        val slot = size.width / n
        val w = (slot * 0.5f).coerceAtMost(10.dp.toPx())
        val r = CornerRadius(w / 2, w / 2)
        values.forEachIndexed { i, v ->
            val x = slot * i + (slot - w) / 2
            drawRoundRect(track, Offset(x, 0f), Size(w, size.height), r)
            val h = (v.toFloat() / max * size.height).coerceIn(if (v > 0) w else 0f, size.height)
            if (h > 0f) {
                val c = if (i == values.lastIndex) color else color.copy(alpha = 0.45f)
                drawRoundRect(c, Offset(x, size.height - h), Size(w, h), r)
            }
        }
        goal?.let {
            val y = size.height - it.toFloat() / max * size.height
            var x = 0f
            while (x < size.width) {
                drawLine(color.copy(alpha = 0.6f), Offset(x, y), Offset((x + 6.dp.toPx()).coerceAtMost(size.width), y), 1.5.dp.toPx())
                x += 10.dp.toPx()
            }
        }
    }
}

/** A day in the week strip: [ratio] null = future or no data. */
data class WeekDot(val date: LocalDate, val ratio: Double?, val isToday: Boolean)

/** Mon–Sun circles: a filled check for good days (≥ [goodDay]), today outlined. */
@Composable
fun WeekStrip(days: List<WeekDot>, goodDay: Double, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        days.forEach { d ->
            val good = (d.ratio ?: 0.0) >= goodDay
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val circle = Modifier.size(38.dp).let {
                    when {
                        good -> it.background(scheme.inverseSurface, CircleShape)
                        d.isToday -> it.border(2.dp, scheme.primary, CircleShape)
                        else -> it.background(scheme.onSurface.copy(alpha = 0.06f), CircleShape)
                    }
                }
                Box(circle, contentAlignment = Alignment.Center) {
                    if (good) {
                        Icon(Icons.Outlined.Check, contentDescription = tr("Good day", "Dia cumprido"), tint = scheme.inverseOnSurface, modifier = Modifier.size(20.dp))
                    } else {
                        Text(
                            "${d.date.dayOfMonth}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (d.isToday) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = if (d.ratio == null) 0.5f else 0.9f),
                        )
                    }
                }
                Text(
                    if (d.isToday) tr("TODAY", "HOJE") else d.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).trimEnd('.').take(3).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (d.isToday) FontWeight.Bold else FontWeight.Normal,
                    color = if (d.isToday) scheme.onSurface else scheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** A large 240° gauge with content in the middle (e.g. "75%" and a caption). */
@Composable
fun GaugeArc(progress: Float, modifier: Modifier = Modifier, size: Dp = 220.dp, stroke: Dp = 18.dp, content: @Composable () -> Unit) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), animationSpec = tween(900), label = "gauge")
    val start = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val s = stroke.toPx()
            val tl = Offset(s / 2, s / 2)
            val sz = Size(this.size.width - s, this.size.height - s)
            drawArc(track, 150f, 240f, false, tl, sz, style = Stroke(s, cap = StrokeCap.Round))
            if (p > 0f) {
                drawArc(start, 150f, 240f * p, false, tl, sz, style = Stroke(s, cap = StrokeCap.Round))
            } else {
                // At 0% a dot marks where the arc starts, so the gauge never looks broken.
                val r = sz.width / 2
                val a = Math.toRadians(150.0)
                drawCircle(start, s / 2, Offset(tl.x + r + r * kotlin.math.cos(a).toFloat(), tl.y + sz.height / 2 + r * kotlin.math.sin(a).toFloat()))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 8.dp)) { content() }
    }
}

/** High-contrast "main action" buttons: near-black in light mode, near-white in dark mode. */
@Composable
fun strongButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    containerColor = MaterialTheme.colorScheme.inverseSurface,
    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
)
