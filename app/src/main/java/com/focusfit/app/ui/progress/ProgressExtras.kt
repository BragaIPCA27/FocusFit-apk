package com.focusfit.app.ui.progress

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.focusfit.app.data.AchievementRepository
import com.focusfit.app.data.DailyRepository
import com.focusfit.app.data.ExtrasRepository
import com.focusfit.app.data.Measurement
import com.focusfit.app.data.PlanRepository
import com.focusfit.app.data.ProgressPhoto
import com.focusfit.app.data.ReadingRepository
import com.focusfit.app.data.WeightRepository
import com.focusfit.app.domain.Achievement
import com.focusfit.app.domain.TrainingLoad
import com.focusfit.app.domain.WeightTrend
import com.focusfit.app.domain.bestStreak
import com.focusfit.app.domain.tr
import com.focusfit.app.ui.common.InfoCard
import com.focusfit.app.ui.common.MiniBars
import com.focusfit.app.ui.common.SectionTitle
import com.focusfit.app.ui.common.StatRow
import com.focusfit.app.ui.common.ringPalette
import com.focusfit.app.ui.common.shortLabel
import com.focusfit.app.ui.common.strongButtonColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.abs

data class ProgressExtrasState(
    val load: TrainingLoad.Summary? = null,
    val measurements: List<Measurement> = emptyList(),
    val photos: List<ProgressPhoto> = emptyList(),
    val unlocked: Map<Achievement, LocalDate> = emptyMap(),
)

@HiltViewModel
class ProgressExtrasViewModel @Inject constructor(
    private val extras: ExtrasRepository,
    private val plans: PlanRepository,
    private val achievements: AchievementRepository,
    private val daily: DailyRepository,
    private val weights: WeightRepository,
    private val reading: ReadingRepository,
) : ViewModel() {
    private val today = LocalDate.now()

    val state: StateFlow<ProgressExtrasState> = combine(
        extras.sportLogs, plans.workoutLogs, extras.measurements, extras.photos, achievements.unlocked,
    ) { sports, workouts, m, photos, unlocked ->
        ProgressExtrasState(TrainingLoad.summary(sports, workouts, today), m, photos, unlocked)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressExtrasState())

    fun logMeasurement(m: Measurement) = viewModelScope.launch { extras.logMeasurement(m); achievements.check() }

    fun addPhoto(uri: android.net.Uri, onError: () -> Unit) = viewModelScope.launch {
        runCatching { extras.addPhoto(today, uri) }.onFailure { onError() }.onSuccess { achievements.check() }
    }

    fun deletePhoto(date: LocalDate) = viewModelScope.launch { extras.deletePhoto(date) }

    /** Figures for this month's share card. */
    suspend fun monthSummary(): MonthSummary {
        val first = today.withDayOfMonth(1)
        val ratios = daily.ratiosSince(first).first()
        val w = weights.entries.first()
        val trendNow = WeightTrend.trendAt(w, today)
        val trendStart = WeightTrend.trendAt(w, first.minusDays(1)) ?: w.firstOrNull { !it.date.isBefore(first) }?.kg
        return MonthSummary(
            month = first,
            daysSoFar = today.dayOfMonth,
            goodDays = ratios.values.count { it >= com.focusfit.app.domain.Streaks.GOOD_DAY },
            averageRatio = (1..today.dayOfMonth).sumOf { ratios[first.plusDays(it - 1L)] ?: 0.0 } / today.dayOfMonth,
            homeSessions = plans.workoutLogs.first().count { !it.date.isBefore(first) },
            sportSessions = extras.sportLogs.first().count { !it.date.isBefore(first) },
            readingMinutes = reading.sessionsSince(first).first().sumOf { it.minutes },
            bestStreak = bestStreak(ratios),
            weightChange = if (trendNow != null && trendStart != null) trendNow - trendStart else null,
            achievements = achievements.unlocked.first().count { !it.value.isBefore(first) },
        )
    }
}

/** Training load, measurements, photos and achievements, under the weight section. */
@Composable
fun ProgressExtrasSection(vm: ProgressExtrasViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var measuring by remember { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        s.load?.let { TrainingLoadCard(it) }
        MeasurementsCard(s.measurements, onLog = { measuring = true })
        PhotosCard(s.photos, onAdd = { uri -> vm.addPhoto(uri) { android.widget.Toast.makeText(context, tr("Couldn't open that photo", "Não foi possível abrir essa foto"), android.widget.Toast.LENGTH_SHORT).show() } }, onDelete = vm::deletePhoto)
        AchievementsCard(s.unlocked)
        Button(
            onClick = { scope.launch { MonthShare.share(context, vm.monthSummary()) } },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = strongButtonColors(),
        ) { Text(tr("Share this month's summary", "Partilhar o resumo do mês")) }
    }
    if (measuring) {
        MeasurementDialog(
            last = s.measurements.lastOrNull(),
            onDismiss = { measuring = false },
            onSave = { vm.logMeasurement(it); measuring = false },
        )
    }
}

@Composable
private fun TrainingLoadCard(l: TrainingLoad.Summary) {
    val rp = ringPalette()
    InfoCard {
        SectionTitle(Icons.Outlined.MonitorHeart, tr("Training load", "Carga de treino"))
        StatRow(
            "${l.thisWeek}" to tr("this week", "esta semana"),
            (l.usual?.toString() ?: "–") to tr("usual (3 wk)", "habitual (3 sem)"),
            "${l.sportMinutes}" to tr("sport min", "min de desporto"),
        )
        if (l.weeks.any { it > 0 }) MiniBars(l.weeks, rp.move, goal = l.usual, description = tr("Load, last 4 weeks", "Carga, últimas 4 semanas"))
        Text(
            when (l.status) {
                TrainingLoad.Status.NO_HISTORY -> tr("Log your games (tick a sport on Today) to see your load. It's minutes × effort.", "Regista os teus jogos (marca um desporto no Hoje) para veres a carga. É minutos × esforço.")
                TrainingLoad.Status.HIGH -> tr("Much more than usual. Sleep well and keep the next sessions easy to avoid injury.", "Bem acima do habitual. Dorme bem e faz as próximas sessões leves para evitar lesões.")
                TrainingLoad.Status.LOW -> tr("A lighter week than usual. Fine if you needed rest.", "Uma semana mais leve do que o habitual. Tudo bem se precisavas de descanso.")
                TrainingLoad.Status.NORMAL -> tr("In line with your usual weeks.", "Em linha com as tuas semanas habituais.")
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (l.status == TrainingLoad.Status.HIGH) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private data class Measure(val label: String, val get: (Measurement) -> Double?)

private val MEASURES: List<Measure>
    get() = listOf(
        Measure(tr("Hips", "Anca")) { it.hipsCm },
        Measure(tr("Chest", "Peito")) { it.chestCm },
        Measure(tr("Arm", "Braço")) { it.armCm },
        Measure(tr("Thigh", "Coxa")) { it.thighCm },
    )

@Composable
private fun MeasurementsCard(list: List<Measurement>, onLog: () -> Unit) {
    InfoCard {
        SectionTitle(Icons.Outlined.Straighten, tr("Measurements", "Medidas"))
        if (list.isEmpty()) {
            Text(
                tr("Waist, hips, chest and arm often change when the scale doesn't. Measure every 2–4 weeks.", "Cintura, anca, peito e braço mudam muitas vezes quando a balança não mexe. Mede a cada 2–4 semanas."),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        MEASURES.forEach { m ->
            val points = list.mapNotNull { e -> m.get(e)?.let { e.date to it } }
            if (points.isEmpty()) return@forEach
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(m.label, Modifier.width(64.dp), style = MaterialTheme.typography.bodyMedium)
                Text("%.1f cm".format(points.last().second), Modifier.width(80.dp), style = MaterialTheme.typography.titleSmall)
                val change = points.last().second - points.first().second
                Text(
                    if (points.size >= 2) (if (change > 0) "+" else if (change < 0) "−" else "") + "%.1f".format(abs(change)) else "",
                    Modifier.width(52.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (points.size >= 2) Sparkline(points.map { it.second }, Modifier.weight(1f).height(28.dp))
            }
        }
        list.lastOrNull()?.let {
            Text(tr("Last measured ${it.date.shortLabel()}", "Última medição ${it.date.shortLabel()}"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Button(onClick = onLog, colors = strongButtonColors()) { Text(tr("Measure", "Medir")) }
    }
}

@Composable
private fun Sparkline(values: List<Double>, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val min = values.min()
        val max = values.max()
        val span = (max - min).takeIf { it > 0 } ?: 1.0
        val step = if (values.size > 1) size.width / (values.size - 1) else 0f
        val pts = values.mapIndexed { i, v -> Offset(i * step, (size.height - ((v - min) / span * size.height)).toFloat()) }
        pts.zipWithNext { a, b -> drawLine(color, a, b, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round) }
        drawCircle(color, 4.dp.toPx(), pts.last())
    }
}

@Composable
private fun MeasurementDialog(last: Measurement?, onDismiss: () -> Unit, onSave: (Measurement) -> Unit) {
    val fields = remember {
        mutableStateOf(listOf(last?.hipsCm, last?.chestCm, last?.armCm, last?.thighCm).map { it?.toString() ?: "" })
    }
    val labels = MEASURES.map { it.label }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Measurements (cm)", "Medidas (cm)")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                labels.forEachIndexed { i, label ->
                    OutlinedTextField(
                        fields.value[i],
                        { v -> fields.value = fields.value.toMutableList().also { it[i] = v.replace(',', '.').filter { c -> c.isDigit() || c == '.' }.take(5) } },
                        label = { Text(label) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                }
                Text(tr("Waist goes with your weigh-in. Leave blank what you don't measure.", "A cintura vai com a pesagem. Deixa em branco o que não medires."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            val v = fields.value.map { it.toDoubleOrNull()?.takeIf { d -> d in 10.0..300.0 } }
            Button(onClick = { onSave(Measurement(LocalDate.now(), v[0], v[1], v[2], v[3])) }, enabled = v.any { it != null }) { Text(tr("Save", "Guardar")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "Cancelar")) } },
    )
}

@Composable
private fun PhotosCard(photos: List<ProgressPhoto>, onAdd: (android.net.Uri) -> Unit, onDelete: (LocalDate) -> Unit) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(onAdd) }
    var before by remember(photos) { mutableStateOf(photos.firstOrNull()) }
    var menuFor by remember { mutableStateOf<ProgressPhoto?>(null) }
    InfoCard {
        SectionTitle(Icons.Outlined.PhotoLibrary, tr("Progress photos", "Fotos de progresso"))
        val now = photos.lastOrNull()
        val b = before
        if (now == null) {
            Text(
                tr("One photo a week, same place and light. They stay only on this phone.", "Uma foto por semana, no mesmo sítio e com a mesma luz. Ficam só neste telemóvel."),
                style = MaterialTheme.typography.bodyMedium,
            )
        } else if (b != null && b.date != now.date) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledPhoto(b, tr("Before", "Antes"), Modifier.weight(1f))
                LabeledPhoto(now, tr("Now", "Agora"), Modifier.weight(1f))
            }
        } else {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { LabeledPhoto(now, now.date.shortLabel(), Modifier.fillMaxWidth(0.6f)) }
        }
        if (photos.size > 1) {
            Text(tr("Tap a photo to compare with it or delete it", "Toca numa foto para comparar ou apagar"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(photos, key = { it.date }) { p ->
                    Box {
                        Thumb(p.file, Modifier.size(56.dp).clip(MaterialTheme.shapes.small).clickable { menuFor = p }
                            .then(if (p == b) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small) else Modifier))
                        DropdownMenu(expanded = menuFor == p, onDismissRequest = { menuFor = null }) {
                            DropdownMenuItem(text = { Text(tr("Compare with this", "Comparar com esta")) }, onClick = { before = p; menuFor = null })
                            DropdownMenuItem(text = { Text(tr("Delete", "Apagar")) }, onClick = { onDelete(p.date); menuFor = null })
                        }
                    }
                }
            }
        } else if (now != null) {
            TextButton(onClick = { onDelete(now.date) }) { Text(tr("Delete", "Apagar")) }
        }
        Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, colors = strongButtonColors()) {
            androidx.compose.material3.Icon(Icons.Outlined.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(tr("Add today's photo", "Adicionar a foto de hoje"), Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun LabeledPhoto(p: ProgressPhoto, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Thumb(p.file, Modifier.fillMaxWidth().aspectRatio(3f / 4f).clip(MaterialTheme.shapes.medium), maxPx = 900)
        Text("$label · ${p.date.shortLabel()}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
    }
}

/** A photo decoded off the main thread at a size that fits [maxPx]. */
@Composable
private fun Thumb(file: File, modifier: Modifier, maxPx: Int = 200) {
    val bmp by produceState<ImageBitmap?>(null, file, file.lastModified()) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.path, o)
                var sample = 1
                while (maxOf(o.outWidth, o.outHeight) / (sample * 2) >= maxPx) sample *= 2
                BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
        bmp?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
private fun AchievementsCard(unlocked: Map<Achievement, LocalDate>) {
    InfoCard {
        SectionTitle(Icons.Outlined.EmojiEvents, tr("Achievements · ${unlocked.size} of ${Achievement.entries.size}", "Conquistas · ${unlocked.size} de ${Achievement.entries.size}"))
        Achievement.entries.sortedBy { it !in unlocked }.chunked(3).forEach { row ->
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            row.forEach { a ->
                val got = unlocked[a]
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = if (got != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(Modifier.padding(10.dp).alpha(if (got != null) 1f else 0.45f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(a.emoji, style = MaterialTheme.typography.headlineMedium)
                        Text(a.title, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                        Text(
                            got?.shortLabel() ?: a.description,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            repeat(3 - row.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
          }
        }
    }
}
