package com.focusfit.app.ui.progress
import com.focusfit.app.ui.common.HeroCard
import com.focusfit.app.ui.common.StatRow
import com.focusfit.app.ui.common.IconLabel
import com.focusfit.app.ui.common.strongButtonColors
import com.focusfit.app.domain.Streaks
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.outlined.Add
import kotlin.math.roundToInt
import com.focusfit.app.domain.tr
import com.focusfit.app.ui.common.SectionTitle
import com.focusfit.app.ui.common.Bullet
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.ceil
import kotlin.math.floor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.focusfit.app.R
import com.focusfit.app.domain.WeeklyReview
import com.focusfit.app.ui.common.rememberUndoSnackbar
import com.focusfit.app.ui.common.shortLabel
import com.focusfit.app.domain.WeightEntry
import com.focusfit.app.ui.common.InfoCard
import com.focusfit.app.ui.common.ScreenTitle
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

@Composable
fun ProgressScreen(openWeightLog: Boolean = false, onWeightLogOpened: () -> Unit = {}, vm: ProgressViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    var logging by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(openWeightLog) {
        if (openWeightLog) {
            logging = true
            onWeightLogOpened()
        }
    }
    val showUndo = rememberUndoSnackbar()
    val deletedMessage = stringResource(R.string.deleted_weighin)
    LifecycleResumeEffect(Unit) {
        vm.refreshReview()
        onPauseOrDispose { }
    }

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { WeightHero(s, onLog = { logging = true }) }
        if (s.weights.size >= 2) item { WeightChart(s) }
        item { HabitsCard(s) }
        s.review?.let { r -> item { ReviewCard(r, s.reviewIsThisWeek) } }
        item { ProgressExtrasSection() }
        if (s.weights.isNotEmpty()) {
            item { Text(tr("Weigh-ins", "Pesagens"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 16.dp, top = 8.dp)) }
            items(s.weights.takeLast(8).reversed(), key = { it.date }) { w ->
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(w.date.shortLabel(), modifier = Modifier.width(110.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(tr("${w.kg} kg", "${w.kg} kg") + (w.waistCm?.let { tr(" · waist $it cm", " · cintura $it cm") } ?: ""), modifier = Modifier.weight(1f))
                    IconButton(onClick = { vm.deleteWeight(w.date); showUndo(deletedMessage) { vm.undoDelete() } }) { Icon(Icons.Outlined.Delete, contentDescription = tr("Delete weigh-in ${w.date.shortLabel()}", "Apagar a pesagem de ${w.date.shortLabel()}")) }
                }
            }
        }
    }

    if (logging) {
        LogWeightDialog(
            last = s.latest ?: WeightEntry(LocalDate.now(), s.profile.weightKg),
            onDismiss = { logging = false },
            onSave = { kg, waist -> vm.logWeight(kg, waist); logging = false },
        )
    }
}

@Composable
private fun WeightHero(s: ProgressUiState, onLog: () -> Unit) {
    HeroCard(tr("Progress", "Progresso"), tr("Weight", "Peso"), Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
        val latest = s.latest
        if (latest == null) {
            Text(
                tr("Log your first weigh-in. Once a week (Monday, before breakfast) is enough. The trend matters, not single days.", "Regista a tua primeira pesagem. Uma vez por semana (segunda, antes do pequeno-almoço) chega. O que conta é a tendência, não os dias soltos."),
                modifier = Modifier.padding(top = 8.dp),
            )
        } else {
            val now = s.trendNow ?: latest.kg
            val start = s.weights.first().kg
            val goal = s.profile.targetWeightKg
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 12.dp)) {
                Text("%.1f".format(now), style = MaterialTheme.typography.displayLarge)
                Text(" kg", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 10.dp))
            }
            Text(tr("Trend · goal $goal kg", "Tendência · objetivo $goal kg"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            // How far along the way from the first weigh-in to the goal.
            val ratio = if (start == goal) 1f else ((start - now) / (start - goal)).toFloat().coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp).height(10.dp),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text("%.1f kg".format(start), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(tr("${(ratio * 100).roundToInt()}% of the way", "${(ratio * 100).roundToInt()}% do caminho"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Text("$goal kg", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            }
            StatRow(
                (s.totalChange?.let { "${signed(it)} kg" } ?: "—") to tr("since ${s.weights.first().date.shortLabel()}", "desde ${s.weights.first().date.shortLabel()}"),
                (s.ratePerWeek?.let { signed(it) } ?: "—") to tr("kg / week", "kg / semana"),
                (s.weeksToTarget?.let { "~$it" } ?: "—") to tr("weeks to goal", "semanas até ao fim"),
                modifier = Modifier.padding(top = 14.dp),
            )
        }
        Button(
            onClick = onLog,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp).height(52.dp),
            colors = strongButtonColors(),
        ) { IconLabel(Icons.Outlined.Add, tr("Log weight", "Registar peso")) }
    }
}

@Composable
private fun WeightChart(s: ProgressUiState) {
    val primary = MaterialTheme.colorScheme.primary
    val dots = MaterialTheme.colorScheme.onSurfaceVariant
    val target = MaterialTheme.colorScheme.tertiary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val weights = s.weights.takeLast(26)
    val trend = s.trend.filter { p -> !p.first.isBefore(weights.first().date) }
    val first = weights.first().date
    val days = ChronoUnit.DAYS.between(first, weights.last().date).coerceAtLeast(1).toFloat()
    val values = weights.map { it.kg } + trend.map { it.second } + s.profile.targetWeightKg
    val min = floor(values.min() - 0.5)
    val max = ceil(values.max() + 0.5)
    // Tapping the chart picks the nearest weigh-in; its date and weight show above the chart.
    var selected by remember(weights) { mutableStateOf<WeightEntry?>(null) }
    val labelStyle = MaterialTheme.typography.labelSmall
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    InfoCard(Modifier.padding(horizontal = 16.dp)) {
        Text(
            selected?.let { tr("${it.date.shortLabel()} · ${"%.1f".format(it.kg)} kg", "${it.date.shortLabel()} · ${"%.1f".format(it.kg)} kg") } ?: tr("Tap a dot to see the weigh-in", "Toca num ponto para veres a pesagem"),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected != null) MaterialTheme.colorScheme.onSurface else labelColor,
        )
        Row(Modifier.fillMaxWidth().height(170.dp).padding(top = 8.dp)) {
            // Y axis: top, goal and bottom values.
            Box(Modifier.width(40.dp).fillMaxHeight()) {
                Text("%.0f".format(max), style = labelStyle, color = labelColor, modifier = Modifier.align(Alignment.TopStart))
                Text("%.0f".format(min), style = labelStyle, color = labelColor, modifier = Modifier.align(Alignment.BottomStart))
            }
            Canvas(
                Modifier.weight(1f).fillMaxHeight().pointerInput(weights) {
                    detectTapGestures { tap ->
                        selected = weights.minByOrNull { abs(ChronoUnit.DAYS.between(first, it.date) / days * size.width - tap.x) }
                    }
                },
            ) {
                fun x(d: LocalDate) = ChronoUnit.DAYS.between(first, d) / days * size.width
                fun y(kg: Double) = ((max - kg) / (max - min) * size.height).toFloat()
                val thin = 1.dp.toPx()
                drawLine(grid, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = thin)
                drawLine(grid, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = thin)
                // Goal line (dashed)
                val goalY = y(s.profile.targetWeightKg)
                drawLine(
                    target, Offset(0f, goalY), Offset(size.width, goalY),
                    strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
                )
                // Trend
                val path = Path()
                trend.forEachIndexed { i, (d, kg) -> if (i == 0) path.moveTo(x(d), y(kg)) else path.lineTo(x(d), y(kg)) }
                drawPath(path, primary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                // Weigh-ins
                weights.forEach { drawCircle(dots, radius = 3.dp.toPx(), center = Offset(x(it.date), y(it.kg))) }
                selected?.let { w ->
                    val c = Offset(x(w.date), y(w.kg))
                    drawLine(grid, Offset(c.x, 0f), Offset(c.x, size.height), strokeWidth = thin)
                    drawCircle(primary, radius = 6.dp.toPx(), center = c)
                    drawCircle(Color.White, radius = 2.5.dp.toPx(), center = c)
                }
            }
        }
        // X axis: first and last date.
        Row(Modifier.fillMaxWidth().padding(start = 40.dp)) {
            Text(first.shortLabel(), style = labelStyle, color = labelColor, modifier = Modifier.weight(1f))
            Text(weights.last().date.shortLabel(), style = labelStyle, color = labelColor)
        }
        Text(
            tr("Dots: weigh-ins · Line: 7-day trend · Dashed: goal ${s.profile.targetWeightKg} kg", "Pontos: pesagens · Linha: tendência de 7 dias · Tracejado: objetivo ${s.profile.targetWeightKg} kg"),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun HabitsCard(s: ProgressUiState) {
    val color = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.surfaceVariant
    val today = LocalDate.now()
    val start = today.with(DayOfWeek.MONDAY).minusWeeks(ProgressUiState.HEATMAP_WEEKS - 1L)
    InfoCard(Modifier.padding(horizontal = 16.dp)) {
        SectionTitle(Icons.Outlined.EventAvailable, tr("Consistency", "Consistência"), style = MaterialTheme.typography.titleLarge)
        StatRow(
            "${s.currentStreak}" to tr("current streak", "sequência atual"),
            "${s.bestStreak}" to tr("best streak", "melhor sequência"),
            "${s.ratios.values.count { it >= Streaks.GOOD_DAY }}" to tr("good days", "dias bons"),
            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
        )
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                DayOfWeek.entries.forEach { d ->
                    Box(Modifier.height(18.dp), contentAlignment = Alignment.Center) {
                        Text(d.getDisplayName(TextStyle.NARROW, Locale.getDefault()), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            repeat(ProgressUiState.HEATMAP_WEEKS) { w ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DayOfWeek.entries.forEach { d ->
                        val date = start.plusWeeks(w.toLong()).with(d)
                        val ratio = s.ratios[date]
                        Box(
                            Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(3.dp)).background(
                                when {
                                    date.isAfter(today) -> empty.copy(alpha = 0.3f)
                                    ratio == null || ratio == 0.0 -> empty
                                    else -> color.copy(alpha = (0.25f + 0.75f * ratio.toFloat()).coerceAtMost(1f))
                                },
                            ),
                        )
                    }
                }
            }
        }
        Text(
            tr("Each square is a day; darker = more to-dos done. 80%+ counts for your streak.", "Cada quadrado é um dia; mais escuro = mais tarefas feitas. 80% ou mais conta para a sequência."),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ReviewCard(r: WeeklyReview, thisWeek: Boolean) {
    InfoCard(Modifier.padding(horizontal = 16.dp)) {
        SectionTitle(Icons.Outlined.Assessment, tr("${if (thisWeek) "This week" else "Last week"} in review", "Balanço ${if (thisWeek) "desta semana" else "da semana passada"}"), style = MaterialTheme.typography.titleLarge)
        Text(tr("To-dos ${(r.completion * 100).toInt()}% · Sessions ${r.sessionsDone}/${r.sessionsPlanned}", "Tarefas ${(r.completion * 100).toInt()}% · Sessões ${r.sessionsDone}/${r.sessionsPlanned}"))
        Text(
            listOfNotNull(
                r.avgSteps?.let { tr("Steps ~${"%,d".format(it)}/day", "Passos ~${"%,d".format(it)}/dia") },
                tr("Reading ${r.readingMinutes} min", "Leitura ${r.readingMinutes} min"),
                r.weightChange?.let { tr("Weight ${signed(it)} kg", "Peso ${signed(it)} kg") },
            ).joinToString(" · "),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (r.wins.isNotEmpty()) {
            Text(tr("Wins", "Conquistas"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
            r.wins.forEach { Bullet(Icons.Outlined.EmojiEvents, it) }
        }
        if (r.focus.isNotEmpty()) {
            Text(tr("Focus next week", "Foco para a próxima semana"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
            r.focus.forEach { Bullet(Icons.Outlined.TrackChanges, it) }
        }
        Text(tr("Next week's step goal: ${"%,d".format(r.nextStepGoal)}", "Objetivo de passos da próxima semana: ${"%,d".format(r.nextStepGoal)}"), modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun LogWeightDialog(last: WeightEntry, onDismiss: () -> Unit, onSave: (Double, Double?) -> Unit) {
    var kg by remember { mutableStateOf(last.kg.toString()) }
    var waist by remember { mutableStateOf(last.waistCm?.toString() ?: "") }
    val kgValue = kg.replace(',', '.').toDoubleOrNull()
    val waistValue = waist.replace(',', '.').toDoubleOrNull()
    val valid = kgValue != null && kgValue in 35.0..300.0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Today's weigh-in", "Pesagem de hoje")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DecimalField(tr("Weight (kg)", "Peso (kg)"), kg) { kg = it }
                DecimalField(tr("Waist (cm, optional)", "Cintura (cm, opcional)"), waist) { waist = it }
                Text(
                    tr("Same scale, same time, before breakfast. Logging again today replaces today's entry.", "Mesma balança, mesma hora, antes do pequeno-almoço. Registar outra vez hoje substitui o registo de hoje."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(kgValue!!, waistValue) }, enabled = valid) { Text(tr("Save", "Guardar")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "Cancelar")) } },
    )
}

@Composable
private fun DecimalField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> if (v.length <= 6 && v.all { it.isDigit() || it == '.' || it == ',' }) onChange(v) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun signed(v: Double) = (if (v > 0) "+" else if (v < 0) "−" else "") + "%.1f".format(abs(v))

