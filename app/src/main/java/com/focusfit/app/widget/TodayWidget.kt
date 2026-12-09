package com.focusfit.app.widget

import com.focusfit.app.domain.tr
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.focusfit.app.MainActivity
import com.focusfit.app.data.DailyRepository
import com.focusfit.app.data.ProfileRepository
import com.focusfit.app.data.SettingsRepository
import com.focusfit.app.domain.DailyTaskGenerator
import com.focusfit.app.domain.Streaks
import com.focusfit.app.domain.TaskProgress
import com.focusfit.app.domain.isDone
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.LocalDate

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun profiles(): ProfileRepository
    fun daily(): DailyRepository
    fun settings(): SettingsRepository
}

private data class WidgetData(
    val done: Int,
    val total: Int,
    val streak: Int,
    val next: List<String>,
    val onboarded: Boolean,
    /** Training, water and habits progress (0..1), as on the Today rings. */
    val rings: List<Float> = emptyList(),
)

/** Same ring colours as the app: brighter on a dark home screen. */
private fun ringColors(context: Context): List<Int> {
    val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    return if (night) listOf(0xFF6FD69C.toInt(), 0xFF7CC4F5.toInt(), 0xFFF5B862.toInt())
    else listOf(0xFF1F9D5C.toInt(), 0xFF2382CC.toInt(), 0xFFE08A1E.toInt())
}

/** Glance can't draw arcs, so the three rings are painted into a bitmap. */
private fun ringsBitmap(progress: List<Float>, colors: List<Int>, sizePx: Int = 240): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val stroke = sizePx * 0.11f
    val gap = sizePx * 0.025f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = stroke; strokeCap = Paint.Cap.ROUND }
    progress.forEachIndexed { i, p ->
        val inset = stroke / 2 + i * (stroke + gap)
        val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)
        val c = colors[i % colors.size]
        paint.color = c
        paint.alpha = 50
        canvas.drawArc(rect, 0f, 360f, false, paint)
        if (p > 0f) {
            paint.alpha = 255
            canvas.drawArc(rect, -90f, 360f * p.coerceIn(0.02f, 1f), false, paint)
        }
    }
    return bmp
}

/** Home-screen widget: today's progress, streak and the next few to-dos. Tap to open the app. */
class TodayWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = load(context)
        val colors = ringColors(context)
        provideContent {
            GlanceTheme {
                Column(
                    GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.widgetBackground)
                        .cornerRadius(16.dp)
                        .padding(12.dp)
                        .clickable(actionStartActivity<MainActivity>()),
                ) {
                    Text(
                        tr("FocusFit · Today", "FocusFit · Hoje"),
                        style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, color = GlanceTheme.colors.onSurface),
                    )
                    if (!data.onboarded) {
                        Text(tr("Open the app to set up your plan.", "Abre a app para criares o teu plano."), style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant))
                        return@Column
                    }
                    Spacer(GlanceModifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            provider = ImageProvider(ringsBitmap(data.rings, colors)),
                            contentDescription = tr("${data.done} of ${data.total} done", "${data.done} de ${data.total} feitas"),
                            modifier = GlanceModifier.size(64.dp),
                        )
                        Spacer(GlanceModifier.width(12.dp))
                        Column {
                            Text(
                                tr("${data.done}/${data.total} done", "${data.done}/${data.total} feitas") + if (data.streak > 0) tr(" · ${data.streak}-day streak", if (data.streak == 1) " · 1 dia seguido" else " · ${data.streak} dias seguidos") else "",
                                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface),
                            )
                            if (data.next.isEmpty()) {
                                Text(tr("All done today!", "Tudo feito hoje!"), style = TextStyle(color = GlanceTheme.colors.primary))
                            } else {
                                data.next.forEach { Text("• $it", maxLines = 1, style = TextStyle(fontSize = 13.sp, color = GlanceTheme.colors.onSurfaceVariant)) }
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun load(context: Context): WidgetData {
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
        val profile = ep.profiles().savedProfile.first() ?: return WidgetData(0, 0, 0, emptyList(), onboarded = false)
        val today = LocalDate.now()
        val settings = ep.settings()
        val tasks = DailyTaskGenerator.tasksFor(
            profile, today, ep.daily().customTasks.first(), settings.stepGoal.first(), settings.notifications.first().bedTime,
        )
        val progress = ep.daily().progress(today).first()
        val doneFlags = tasks.map { it.isDone(progress[it.id] ?: TaskProgress()) }
        val done = doneFlags.count { it }
        fun ratio(pick: (com.focusfit.app.domain.TaskDef) -> Boolean): Float {
            val idx = tasks.indices.filter { pick(tasks[it]) }
            return if (idx.isEmpty()) 0f else idx.count { doneFlags[it] } / idx.size.toFloat()
        }
        val water = tasks.firstOrNull { it.id == "water" }
        val waterTarget = (water?.kind as? com.focusfit.app.domain.TaskKind.Counter)?.target ?: 0
        val rings = listOf(
            ratio { it.id.startsWith("session_") || it.kind is com.focusfit.app.domain.TaskKind.Steps },
            if (waterTarget == 0) 0f else (progress["water"]?.value ?: 0) / waterTarget.toFloat(),
            ratio { !it.id.startsWith("session_") && it.kind == com.focusfit.app.domain.TaskKind.Check },
        )
        val ratios = ep.daily().ratiosSince(today.minusDays(120)).first() +
            (today to if (tasks.isEmpty()) 0.0 else done.toDouble() / tasks.size)
        return WidgetData(
            done = done,
            total = tasks.size,
            streak = Streaks.current(ratios, today, Streaks.SHIELDS_PER_WEEK),
            next = tasks.filterIndexed { i, _ -> !doneFlags[i] }.take(MAX_ITEMS).map { it.title },
            onboarded = true,
            rings = rings,
        )
    }

    companion object {
        private const val MAX_ITEMS = 4

        /** Refreshes every placed widget (call after progress changes). */
        suspend fun refresh(context: Context) = runCatching { TodayWidget().updateAll(context) }
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}
