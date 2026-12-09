package com.focusfit.app.ui.plan

import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.focusfit.app.data.ExtrasRepository
import com.focusfit.app.data.LibraryRepository
import com.focusfit.app.data.PlanRepository
import com.focusfit.app.data.ProfileRepository
import com.focusfit.app.data.AchievementRepository
import com.focusfit.app.domain.Exercise
import com.focusfit.app.domain.GymRecords
import com.focusfit.app.domain.GymSet
import com.focusfit.app.domain.MealFilter
import com.focusfit.app.domain.Routine
import com.focusfit.app.domain.RoutineStep
import com.focusfit.app.domain.ShoppingItem
import com.focusfit.app.domain.ShoppingList
import com.focusfit.app.domain.WeekPlanner
import com.focusfit.app.domain.model.WorkMode
import com.focusfit.app.domain.tr
import com.focusfit.app.ui.common.InfoCard
import com.focusfit.app.ui.common.SectionTitle
import com.focusfit.app.ui.common.shortLabel
import com.focusfit.app.ui.common.strongButtonColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

// ───────────────────────────── My routines (on the Plan tab) ─────────────────────────────

@HiltViewModel
class MyRoutinesViewModel @Inject constructor(private val extras: ExtrasRepository) : ViewModel() {
    val routines: StateFlow<List<Routine>> = extras.customRoutines.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun delete(id: String) = viewModelScope.launch { extras.deleteCustomRoutine(id) }
}

/** The user's own routines, with play and delete, and a button to build one. */
@Composable
fun MyRoutinesSection(onStart: (String) -> Unit, onNew: () -> Unit, vm: MyRoutinesViewModel = hiltViewModel()) {
    val routines by vm.routines.collectAsStateWithLifecycle()
    var deleting by remember { mutableStateOf<Routine?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            Text(tr("My routines", "As minhas rotinas"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onNew) { Icon(Icons.Outlined.Add, null, Modifier.size(18.dp)); Text(tr("New", "Nova"), Modifier.padding(start = 4.dp)) }
        }
        if (routines.isEmpty()) {
            Text(
                tr("Pick exercises from the library and make your own routine, with the same timer and voice.", "Escolhe exercícios da biblioteca e cria a tua rotina, com o mesmo temporizador e voz."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        routines.forEach { r ->
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(r.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            tr("${r.steps.size} exercises · ${r.rounds} round(s)", "${r.steps.size} exercícios · ${r.rounds} volta(s)"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { deleting = r }) { Icon(Icons.Outlined.Delete, contentDescription = tr("Delete ${r.name}", "Apagar ${r.name}")) }
                    FilledIconButton(
                        onClick = { onStart(r.id) },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.inverseSurface, contentColor = MaterialTheme.colorScheme.inverseOnSurface),
                        modifier = Modifier.size(48.dp),
                    ) { Icon(Icons.Outlined.PlayArrow, contentDescription = tr("Start ${r.name}", "Começar ${r.name}")) }
                }
            }
        }
    }
    deleting?.let { r ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(tr("Delete ${r.name}?", "Apagar ${r.name}?")) },
            confirmButton = { TextButton(onClick = { vm.delete(r.id); deleting = null }) { Text(tr("Delete", "Apagar")) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(tr("Cancel", "Cancelar")) } },
        )
    }
}

// ───────────────────────────── Routine builder ─────────────────────────────

@HiltViewModel
class RoutineBuilderViewModel @Inject constructor(
    library: LibraryRepository,
    private val extras: ExtrasRepository,
) : ViewModel() {
    val exercises: List<Exercise> = library.workouts.exercises

    fun save(name: String, picked: List<Pair<String, Int>>, rounds: Int, restSec: Int, onSaved: () -> Unit) = viewModelScope.launch {
        val routine = Routine(
            id = ExtrasRepository.CUSTOM_PREFIX + System.currentTimeMillis(),
            name = name.trim(),
            format = "CIRCUIT",
            rounds = rounds,
            restBetweenExercisesSec = restSec,
            restBetweenRoundsSec = 60,
            steps = picked.map { (id, sets) -> RoutineStep(id, sets) },
        )
        extras.saveCustomRoutine(routine)
        onSaved()
    }
}

@Composable
fun RoutineBuilderScreen(onClose: () -> Unit, vm: RoutineBuilderViewModel = hiltViewModel()) {
    var name by remember { mutableStateOf("") }
    var rounds by remember { mutableIntStateOf(2) }
    var rest by remember { mutableIntStateOf(20) }
    val picked = remember { mutableStateListOf<String>() }
    val groups = listOf(
        tr("Warm-up", "Aquecimento") to vm.exercises.filter { it.category == "warmup" },
        tr("Core", "Core") to vm.exercises.filter { it.category == "core" },
        tr("Mobility", "Mobilidade") to vm.exercises.filter { it.category == "mobility" },
    )
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item { BackTitle(tr("New routine", "Nova rotina"), onClose) }
        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it.take(40) }, label = { Text(tr("Name", "Nome")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Stepper(tr("Rounds", "Voltas"), rounds, 1..5) { rounds = it }
                Stepper(tr("Rest between exercises (s)", "Descanso entre exercícios (s)"), rest, 0..90, step = 10) { rest = it }
                Text(
                    if (picked.isEmpty()) tr("Tick exercises in the order you want to do them.", "Marca os exercícios pela ordem em que os queres fazer.")
                    else tr("Order: ", "Ordem: ") + picked.mapNotNull { id -> vm.exercises.firstOrNull { it.id == id }?.name }.joinToString(" → "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        groups.forEach { (title, list) ->
            if (list.isEmpty()) return@forEach
            item(key = title) { Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 16.dp, top = 12.dp)) }
            items(list, key = { it.id }) { e ->
                val i = picked.indexOf(e.id)
                Row(
                    Modifier.fillMaxWidth().clickable { if (i >= 0) picked.remove(e.id) else picked.add(e.id) }.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = i >= 0, onCheckedChange = { if (it) picked.add(e.id) else picked.remove(e.id) })
                    Column(Modifier.weight(1f)) {
                        Text(e.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            (e.seconds?.let { "$it s" } ?: tr("${e.reps} reps", "${e.reps} repetições")) + if (e.perSide) tr(" per side", " por lado") else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (i >= 0) Text("${i + 1}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                }
            }
        }
        item {
            Button(
                onClick = { vm.save(name, picked.map { it to 1 }, rounds, rest, onClose) },
                enabled = name.isNotBlank() && picked.isNotEmpty(),
                colors = strongButtonColors(),
                modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp),
            ) { Text(tr("Save routine", "Guardar rotina")) }
        }
    }
}

@Composable
private fun Stepper(label: String, value: Int, range: IntRange, step: Int = 1, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        IconButton(onClick = { onChange((value - step).coerceIn(range)) }, enabled = value > range.first) { Icon(Icons.Outlined.Remove, tr("Less", "Menos")) }
        Text("$value", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(32.dp))
        IconButton(onClick = { onChange((value + step).coerceIn(range)) }, enabled = value < range.last) { Icon(Icons.Outlined.Add, tr("More", "Mais")) }
    }
}

@Composable
private fun BackTitle(title: String, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
        IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("Back", "Voltar")) }
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

// ───────────────────────────── Gym log ─────────────────────────────

data class GymState(val today: List<GymSet> = emptyList(), val records: List<GymSet> = emptyList(), val exercises: List<String> = emptyList(), val all: List<GymSet> = emptyList())

@HiltViewModel
class GymViewModel @Inject constructor(
    private val extras: ExtrasRepository,
    private val achievements: AchievementRepository,
) : ViewModel() {
    val today: LocalDate = LocalDate.now()
    val state: StateFlow<GymState> = extras.gymSets.map { sets ->
        GymState(
            today = sets.filter { it.date == today },
            records = GymRecords.records(sets).values.sortedBy { it.exercise.lowercase() },
            // Most recently used first.
            exercises = sets.reversed().map { it.exercise.trim() }.distinctBy { it.lowercase() },
            all = sets,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GymState())

    /** Adds a set; [onRecord] is called when it beats the previous best for that exercise. */
    fun add(exercise: String, reps: Int, kg: Double, onRecord: () -> Unit) = viewModelScope.launch {
        val before = state.value.all
        val record = GymRecords.isRecord(GymSet(-1, today, exercise, reps, kg), before)
        extras.addGymSet(today, exercise, reps, kg)
        if (record) onRecord()
        achievements.check()
    }

    fun delete(id: Long) = viewModelScope.launch { extras.deleteGymSet(id) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GymScreen(onClose: () -> Unit, vm: GymViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var exercise by remember { mutableStateOf("") }
    var reps by remember { mutableStateOf("8") }
    var kg by remember { mutableStateOf("") }
    var restLeft by remember { mutableIntStateOf(0) }
    var restRun by remember { mutableIntStateOf(0) } // bumps to restart the timer
    val recordText = tr("New personal record! 🏆", "Novo recorde pessoal! 🏆")

    LaunchedEffect(restRun) {
        if (restRun == 0) return@LaunchedEffect
        while (restLeft > 0) {
            delay(1_000)
            restLeft--
        }
        if (restRun > 0) buzz(context)
    }

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { BackTitle(tr("Gym log", "Registo do ginásio"), onClose) }
        item {
            InfoCard(Modifier.padding(horizontal = 16.dp)) {
                SectionTitle(Icons.Outlined.Add, tr("Add a set", "Adicionar série"))
                OutlinedTextField(exercise, { exercise = it.take(40) }, label = { Text(tr("Exercise", "Exercício")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (s.exercises.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        s.exercises.take(8).forEach { e -> SuggestionChip(onClick = { exercise = e }, label = { Text(e) }) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(reps, { reps = it.filter(Char::isDigit).take(3) }, label = { Text(tr("Reps", "Repetições")) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(kg, { kg = it.replace(',', '.').filter { c -> c.isDigit() || c == '.' }.take(6) }, label = { Text("kg") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        vm.add(exercise, reps.toInt(), kg.toDoubleOrNull() ?: 0.0) {
                            android.widget.Toast.makeText(context, recordText, android.widget.Toast.LENGTH_LONG).show()
                        }
                    },
                    enabled = exercise.isNotBlank() && (reps.toIntOrNull() ?: 0) > 0,
                    colors = strongButtonColors(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(tr("Add set", "Adicionar série")) }
            }
        }
        item {
            InfoCard(Modifier.padding(horizontal = 16.dp)) {
                SectionTitle(Icons.Outlined.Timer, tr("Rest timer", "Descanso"))
                if (restLeft > 0) {
                    Text("${restLeft / 60}:${"%02d".format(restLeft % 60)}", style = MaterialTheme.typography.displayMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(60, 90, 120, 180).forEach { sec ->
                        FilterChip(selected = false, onClick = { restLeft = sec; restRun++ }, label = { Text(if (sec < 120) "$sec s" else "${sec / 60} min") })
                    }
                }
                if (restLeft > 0) TextButton(onClick = { restLeft = 0 }) { Text(tr("Stop", "Parar")) }
            }
        }
        if (s.today.isNotEmpty()) {
            item { Text(tr("Today", "Hoje"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 16.dp, top = 8.dp)) }
            items(s.today.reversed(), key = { it.id }) { set ->
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(set.exercise, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text("${set.reps} × ${kgText(set.kg)}", style = MaterialTheme.typography.titleSmall)
                    IconButton(onClick = { vm.delete(set.id) }) { Icon(Icons.Outlined.Delete, contentDescription = tr("Delete set", "Apagar série")) }
                }
            }
        }
        if (s.records.isNotEmpty()) {
            item { SectionTitle(Icons.Outlined.EmojiEvents, tr("Personal records", "Recordes pessoais"), Modifier.padding(start = 16.dp, top = 12.dp)) }
            items(s.records, key = { "pr-" + it.exercise }) { r ->
                Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(r.exercise, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text("${kgText(r.kg)} × ${r.reps}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text("  " + r.date.shortLabel(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun kgText(kg: Double) = if (kg == 0.0) tr("body weight", "peso corporal") else "%.1f kg".format(kg).replace(".0 kg", " kg").replace(",0 kg", " kg")

private fun buzz(context: android.content.Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Vibrator::class.java)
    }
    vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 300, 150, 300), -1))
}

// ───────────────────────────── Shopping list ─────────────────────────────

data class ShoppingState(val weekStart: LocalDate = LocalDate.now(), val items: List<ShoppingItem> = emptyList(), val checked: Set<String> = emptySet())

@HiltViewModel
class ShoppingViewModel @Inject constructor(
    library: LibraryRepository,
    profiles: ProfileRepository,
    plans: PlanRepository,
    private val extras: ExtrasRepository,
) : ViewModel() {
    private val monday = LocalDate.now().with(DayOfWeek.MONDAY)

    /** One idea per meal and day of this week (same picks as the Plan's daily ideas), merged into a list. */
    val state: StateFlow<ShoppingState> = combine(profiles.profile, plans.hiddenMeals, extras.shoppingChecks(monday)) { profile, hidden, checked ->
        val all = library.meals.meals.filter { it.id !in hidden && MealFilter.allowed(it, profile.excludedFoods) }
        val meals = (0L..6L).flatMap { i ->
            val date = monday.plusDays(i)
            val day = WeekPlanner.dayPlan(profile, date)
            val types = listOfNotNull("BREAKFAST", "LUNCH", "PRE_TRAINING".takeIf { day.isTrainingDay }, "DINNER", "SNACK")
            types.mapNotNull { type ->
                var options = all.filter { it.type == type }
                if (type == "LUNCH" && day.workMode == WorkMode.OFFICE) options = options.filter { "office" in it.tags }.ifEmpty { options }
                options.getOrNull(date.dayOfYear % options.size.coerceAtLeast(1))
            }
        }
        ShoppingState(monday, ShoppingList.build(meals), checked)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShoppingState())

    fun setChecked(item: String, checked: Boolean) = viewModelScope.launch { extras.setShoppingChecked(monday, item, checked) }
}

@Composable
fun ShoppingListScreen(onClose: () -> Unit, vm: ShoppingViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { BackTitle(tr("Shopping list", "Lista de compras"), onClose) }
                IconButton(onClick = {
                    val text = tr("Shopping list", "Lista de compras") + "\n" +
                        s.items.filter { it.name !in s.checked }.joinToString("\n") { "• ${it.name}" + if (it.count > 1) " ×${it.count}" else "" }
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
                }) { Icon(Icons.Outlined.Share, contentDescription = tr("Share list", "Partilhar lista")) }
            }
        }
        item {
            Text(
                tr("For this week's meal ideas (from ${s.weekStart.shortLabel()}). ×2 means it's in two meals.", "Para as ideias de refeições desta semana (desde ${s.weekStart.shortLabel()}). ×2 quer dizer que entra em duas refeições."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        items(s.items, key = { it.name }) { item ->
            val done = item.name in s.checked
            Row(
                Modifier.fillMaxWidth().clickable { vm.setChecked(item.name, !done) }.padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = done, onCheckedChange = { vm.setChecked(item.name, it) })
                Column(Modifier.weight(1f)) {
                    Text(
                        item.name + if (item.count > 1) "  ×${item.count}" else "",
                        style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                        color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(item.meals.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
        if (s.items.isNotEmpty() && s.checked.isNotEmpty()) {
            item {
                OutlinedButton(onClick = { s.checked.forEach { vm.setChecked(it, false) } }, modifier = Modifier.padding(16.dp)) {
                    Text(tr("Untick all", "Desmarcar tudo"))
                }
            }
        }
    }
}
