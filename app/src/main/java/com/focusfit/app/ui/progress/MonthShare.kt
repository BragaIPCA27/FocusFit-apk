package com.focusfit.app.ui.progress

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.focusfit.app.domain.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class MonthSummary(
    val month: LocalDate,
    val daysSoFar: Int,
    val goodDays: Int,
    /** Average completion of the days so far (0–1). */
    val averageRatio: Double,
    val homeSessions: Int,
    val sportSessions: Int,
    val readingMinutes: Int,
    val bestStreak: Int,
    val weightChange: Double?,
    val achievements: Int,
)

/** Draws the month as a 1080×1350 image and opens the share sheet. Nothing is uploaded by the app. */
object MonthShare {

    suspend fun share(context: Context, s: MonthSummary) {
        val file = withContext(Dispatchers.Default) {
            val bmp = draw(s)
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            File(dir, "focusfit-${s.month.year}-${s.month.monthValue}.png").also { f ->
                f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("image/png")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(send, tr("Share your month", "Partilhar o teu mês")))
    }

    fun draw(s: MonthSummary): Bitmap {
        val w = 1080f
        val h = 1350f
        val bmp = Bitmap.createBitmap(w.toInt(), h.toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val green = 0xFF6FD69C.toInt()
        val blue = 0xFF7CC4F5.toInt()
        val amber = 0xFFF5B862.toInt()
        val white = 0xFFFFFFFF.toInt()
        val grey = 0xFFB8C4BD.toInt()

        c.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, h, 0xFF16382A.toInt(), 0xFF0A0C0B.toInt(), Shader.TileMode.CLAMP) })
        fun text(t: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT) =
            c.drawText(t, x, y, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size; this.color = color; textAlign = align
                typeface = Typeface.create(Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
            })

        val monthName = s.month.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault()).replaceFirstChar { it.titlecase() }
        text("FOCUSFIT", 80f, 130f, 38f, green, bold = true)
        text("$monthName ${s.month.year}", 80f, 210f, 76f, white, bold = true)

        // Rings: good days, average completion, sessions (out of ~3 a week).
        val cx = w / 2
        val cy = 560f
        val sessions = s.homeSessions + s.sportSessions
        val rings = listOf(
            green to s.goodDays / s.daysSoFar.coerceAtLeast(1).toFloat(),
            blue to s.averageRatio.toFloat(),
            amber to (sessions / (s.daysSoFar / 7f * 3f).coerceAtLeast(1f)).coerceAtMost(1f),
        )
        rings.forEachIndexed { i, (color, value) ->
            val r = 250f - i * 62f
            val oval = RectF(cx - r, cy - r, cx + r, cy + r)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 50f; strokeCap = Paint.Cap.ROUND }
            c.drawArc(oval, 0f, 360f, false, p.apply { this.color = color; alpha = 50 })
            if (value > 0f) c.drawArc(oval, -90f, 360f * value.coerceIn(0.01f, 1f), false, p.apply { this.color = color; alpha = 255 })
        }
        text("${(s.averageRatio * 100).roundToInt()}%", cx, cy + 30f, 84f, white, bold = true, align = Paint.Align.CENTER)

        // Legend under the rings.
        val legend = listOf(
            green to tr("${s.goodDays} good days", "${s.goodDays} dias cumpridos"),
            blue to tr("${(s.averageRatio * 100).roundToInt()}% of to-dos", "${(s.averageRatio * 100).roundToInt()}% das tarefas"),
            amber to tr("$sessions sessions", "$sessions sessões"),
        )
        legend.forEachIndexed { i, (color, label) ->
            val x = 110f + i * 300f
            c.drawCircle(x, 893f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
            text(label, x + 28f, 905f, 34f, white)
        }

        // Stat tiles.
        val tiles = listOf(
            "${s.bestStreak}" to tr("best streak", "melhor sequência"),
            "${s.readingMinutes}" to tr("min reading", "min a ler"),
            (s.weightChange?.let { (if (it > 0) "+" else if (it < 0) "−" else "") + "%.1f".format(abs(it)) } ?: "–") to tr("kg trend", "kg tendência"),
            "${s.achievements}" to tr("achievements", "conquistas"),
        )
        tiles.forEachIndexed { i, (value, label) ->
            val col = i % 2
            val row = i / 2
            val left = 80f + col * 470f
            val top = 980f + row * 160f
            c.drawRoundRect(RectF(left, top, left + 450f, top + 140f), 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF })
            text(value, left + 36f, top + 76f, 60f, white, bold = true)
            text(label, left + 36f, top + 118f, 32f, grey)
        }
        return bmp
    }
}
