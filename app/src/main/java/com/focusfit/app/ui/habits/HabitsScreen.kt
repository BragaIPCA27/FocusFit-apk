@file:OptIn(ExperimentalLayoutApi::class)

package com.focusfit.app.ui.habits
import com.focusfit.app.ui.common.HeroCard
import com.focusfit.app.ui.common.StatPill
import com.focusfit.app.ui.common.ActivityRings
import com.focusfit.app.ui.common.Ring
import com.focusfit.app.ui.common.RingLegend
import com.focusfit.app.ui.common.ringPalette
import com.focusfit.app.ui.common.strongButtonColors
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import com.focusfit.app.domain.tr
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.PlayArrow
import com.focusfit.app.ui.common.SectionTitle
import com.focusfit.app.ui.common.IconLabel
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.res.stringResource
import com.focusfit.app.R
import com.focusfit.app.data.HealthConnectStatus
import com.focusfit.app.ui.common.rememberUndoSnackbar
import com.focusfit.app.ui.common.shortLabel
import com.focusfit.app.domain.Book
import com.focusfit.app.ui.common.InfoCard
import com.focusfit.app.ui.common.ScreenTitle
import kotlinx.coroutines.delay
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HabitsScreen(vm: HabitsViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    var logMinutes by remember { mutableStateOf<Int?>(null) } // non-null = log dialog open (prefilled)
    var addingBook by remember { mutableStateOf(false) }
    val showUndo = rememberUndoSnackbar()
    val deletedMessage = stringResource(R.string.deleted_book)

    LifecycleResumeEffect(Unit) {
        vm.refresh()
        onPauseOrDispose { }
    }

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { HabitsHero(s) }
        item { StepsSection(s, vm) }
        item {
            SectionTitle(Icons.AutoMirrored.Outlined.MenuBook, tr("Reading", "Leitura"), Modifier.padding(start = 16.dp, top = 8.dp), style = MaterialTheme.typography.titleLarge)
        }
        item { ReadingStatsCard(s) }
        item {
            ReadingTimerCard(
                startedAt = s.timerStartedAt,
                onStart = vm::startTimer,
                onStop = { logMinutes = vm.stopTimer() },
                onLog = { logMinutes = 0 },
            )
        }
        items(s.books, key = { it.id }) { b ->
            BookCard(b, onFinish = { vm.finishBook(b.id) }, onDelete = { vm.deleteBook(b.id); showUndo(deletedMessage) { vm.undoDelete() } })
        }
        item {
            OutlinedButton(onClick = { addingBook = true }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(tr("+ Add a book", "+ Adicionar um livro"))
            }
        }
        item { HabitsExtrasSection() }
    }

    logMinutes?.let { prefill ->
        LogReadingDialog(
            prefillMinutes = prefill,
            books = s.books.filter { !it.isFinished },
            onDismiss = { logMinutes = null },
            onLog = { book, minutes, pages -> vm.logReading(book, minutes, pages); logMinutes = null },
        )
    }
    if (addingBook) {
        AddBookDialog(onDismiss = { addingBook = false }, onAdd = { t, p -> vm.addBook(t, p); addingBook = false })
    }
}

@Composable
private fun HabitsHero(s: HabitsUiState) {
    val rp = ringPalette()
    val steps = if (s.steps.connected) s.steps.today else null
    HeroCard(tr("Habits", "Hábitos"), tr("Today", "Hoje"), Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
        Row(
            Modifier.padding(top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            ActivityRings(
                listOf(
                    Ring((steps ?: 0) / s.stepGoal.toFloat(), rp.move),
                    Ring(s.stats.todayMinutes / s.readingTargetMin.coerceAtLeast(1).toFloat(), rp.habits),
                ),
                size = 112.dp,
                stroke = 14.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                RingLegend(tr("Steps", "Passos"), steps?.let { "%,d".format(it) } ?: "—", rp.move)
                RingLegend(tr("Reading", "Leitura"), "${s.stats.todayMinutes}/${s.readingTargetMin} min", rp.habits)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StatPill(Icons.Outlined.Flag, tr("Goal %,d steps", "Objetivo %,d passos").format(s.stepGoal))
            StatPill(Icons.Outlined.LocalFireDepartment, tr("${s.stats.streak}-day reading streak", if (s.stats.streak == 1) "1 dia a ler" else "${s.stats.streak} dias a ler"))
        }
    }
}

@Composable
private fun StepsSection(s: HabitsUiState, vm: HabitsViewModel) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        vm.refresh()
    }
    InfoCard(Modifier.padding(horizontal = 16.dp)) {
        SectionTitle(Icons.AutoMirrored.Outlined.DirectionsWalk, tr("Steps", "Passos"), style = MaterialTheme.typography.titleLarge)
        when {
            s.steps.status != HealthConnectStatus.AVAILABLE -> {
                Text(
                    if (s.steps.status == HealthConnectStatus.NEEDS_UPDATE) tr("Health Connect needs an update to share your steps.", "O Health Connect precisa de uma atualização para partilhar os teus passos.")
                    else tr("Install Health Connect (free, from Google) to see your steps here automatically.", "Instala o Health Connect (gratuito, da Google) para veres aqui os teus passos automaticamente."),
                )
                Button(onClick = {
                    val id = "com.google.android.apps.healthdata"
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$id")))
                    } catch (_: ActivityNotFoundException) {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$id")))
                    }
                }) { Text(if (s.steps.status == HealthConnectStatus.NEEDS_UPDATE) tr("Update", "Atualizar") else tr("Install", "Instalar")) }
            }
            !s.steps.connected -> {
                Text(tr("Let FocusFit read your step count from Health Connect. Read-only, and it stays on your phone.", "Deixa o FocusFit ler a tua contagem de passos do Health Connect. Só leitura, e fica no teu telemóvel."))
                Button(onClick = { permissionLauncher.launch(vm.healthPermissions) }, colors = strongButtonColors()) { Text(tr("Connect", "Ligar")) }
            }
            else -> {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("%,d".format(s.steps.today), style = MaterialTheme.typography.displaySmall)
                    Text(tr(" / %,d today", " / %,d hoje").format(s.stepGoal), modifier = Modifier.padding(bottom = 6.dp))
                }
                LinearProgressIndicator(
                    progress = { (s.steps.today.toFloat() / s.stepGoal).coerceAtMost(1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (s.steps.week.isNotEmpty() && s.steps.week.any { it.second > 0 }) {
            WeekBars(s.steps.week, s.stepGoal)
        }
        Text(
            tr("Your goal goes up by 1,000 each week you hit it on 5+ days, up to 10,000.", "O teu objetivo sobe 1000 em cada semana em que o cumpres em 5 ou mais dias, até 10 000."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WeekBars(week: List<Pair<java.time.LocalDate, Int>>, goal: Int) {
    val max = maxOf(goal, week.maxOf { it.second }).toFloat()
    Row(
        Modifier.fillMaxWidth().height(110.dp).padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        week.forEach { (date, steps) ->
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(fraction = (steps / max).coerceIn(0.02f, 1f) * 0.8f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (steps >= goal) ringPalette().move else ringPalette().move.copy(alpha = 0.3f)),
                )
                Text(
                    date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ReadingStatsCard(s: HabitsUiState) {
    val st = s.stats
    InfoCard(Modifier.padding(horizontal = 16.dp)) {
        Text(tr("Today: ${st.todayMinutes} / ${s.readingTargetMin} min", "Hoje: ${st.todayMinutes} / ${s.readingTargetMin} min") + if (st.todayMinutes >= s.readingTargetMin) tr(" · done", " · feito") else "")
        LinearProgressIndicator(
            progress = { (st.todayMinutes.toFloat() / s.readingTargetMin).coerceAtMost(1f) },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.tertiary,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 4.dp)) {
            Stat(tr("${st.weekMinutes} min", "${st.weekMinutes} min"), tr("this week", "esta semana"))
            Stat("${st.monthPages}", tr("pages this month", "páginas este mês"))
            Stat("${st.booksThisYear}", tr("books this year", "livros este ano"))
            Stat("${st.streak}", tr("day streak", "dias seguidos"))
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ReadingTimerCard(startedAt: Long?, onStart: () -> Unit, onStop: () -> Unit, onLog: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAt) {
        while (startedAt != null) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    InfoCard(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (startedAt != null) {
                val sec = ((now - startedAt) / 1000).coerceAtLeast(0)
                Text("%d:%02d".format(sec / 60, sec % 60), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                Button(onClick = onStop, colors = strongButtonColors()) { Text(tr("Stop & log", "Parar e registar")) }
            } else {
                Text(tr("Reading now?", "A ler agora?"), modifier = Modifier.weight(1f))
                Button(onClick = onStart, colors = strongButtonColors()) { IconLabel(Icons.Outlined.PlayArrow, tr("Timer", "Cronómetro")) }
                OutlinedButton(onClick = onLog) { Text(tr("Log", "Registar")) }
            }
        }
    }
}

@Composable
private fun BookCard(b: Book, onFinish: () -> Unit, onDelete: () -> Unit) {
    InfoCard(Modifier.padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(b.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    if (b.isFinished) tr("Finished ${b.finishedOn?.shortLabel()}", "Terminado ${b.finishedOn?.shortLabel()}") else tr("Page ${b.currentPage} of ${b.totalPages} · ${(b.progress * 100).toInt()}%", "Página ${b.currentPage} de ${b.totalPages} · ${(b.progress * 100).toInt()}%"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!b.isFinished) TextButton(onClick = onFinish) { Text(tr("Finished", "Terminado")) }
            IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, contentDescription = tr("Delete ${b.title}", "Apagar ${b.title}")) }
        }
        if (!b.isFinished) LinearProgressIndicator(progress = { b.progress }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LogReadingDialog(prefillMinutes: Int, books: List<Book>, onDismiss: () -> Unit, onLog: (Long?, Int, Int) -> Unit) {
    var minutes by remember { mutableStateOf(if (prefillMinutes > 0) prefillMinutes.toString() else "") }
    var pages by remember { mutableStateOf("") }
    var book by remember { mutableStateOf(books.firstOrNull()?.id) }
    val m = minutes.toIntOrNull() ?: 0
    val p = pages.toIntOrNull() ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Log reading", "Registar leitura")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberInput(tr("Minutes", "Minutos"), minutes) { minutes = it }
                NumberInput(tr("Pages read", "Páginas lidas"), pages) { pages = it }
                if (books.isNotEmpty()) {
                    Text(tr("Book", "Livro"), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        books.forEach { b -> FilterChip(selected = book == b.id, onClick = { book = b.id }, label = { Text(b.title, maxLines = 1) }) }
                        FilterChip(selected = book == null, onClick = { book = null }, label = { Text(tr("Other", "Outro")) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onLog(book, m, p) }, enabled = m > 0 || p > 0) { Text(tr("Save", "Guardar")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "Cancelar")) } },
    )
}

@Composable
private fun AddBookDialog(onDismiss: () -> Unit, onAdd: (String, Int) -> Unit) {
    var title by remember { mutableStateOf("") }
    var pages by remember { mutableStateOf("") }
    val p = pages.toIntOrNull() ?: 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Add a book", "Adicionar um livro")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { if (it.length <= 80) title = it }, label = { Text(tr("Title", "Título")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                NumberInput(tr("Total pages", "Total de páginas"), pages) { pages = it }
            }
        },
        confirmButton = { TextButton(onClick = { onAdd(title, p) }, enabled = title.isNotBlank() && p > 0) { Text(tr("Add", "Adicionar")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "Cancelar")) } },
    )
}

@Composable
private fun NumberInput(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> if (v.length <= 4 && v.all(Char::isDigit)) onChange(v) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}
