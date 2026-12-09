package com.focusfit.app.ui.plan
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.SportsTennis
import androidx.compose.material.icons.outlined.SportsMartialArts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import com.focusfit.app.ui.common.EmojiLabel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.SportsMma
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Bolt
import com.focusfit.app.ui.common.GaugeArc
import com.focusfit.app.ui.common.ringPalette
import com.focusfit.app.ui.common.strongButtonColors
import com.focusfit.app.domain.tr
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.LocalActivity
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.FitnessCenter
import com.focusfit.app.ui.common.SectionTitle
import com.focusfit.app.ui.common.IconLabel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.focusfit.app.domain.PlanChange
import com.focusfit.app.domain.PlanChangeKind
import com.focusfit.app.domain.PlannedSession
import com.focusfit.app.domain.Progression
import com.focusfit.app.domain.SessionType
import com.focusfit.app.domain.WeekPlanner
import java.time.LocalDate
import com.focusfit.app.domain.model.WorkMode
import com.focusfit.app.ui.common.InfoCard
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun PlanScreen(
    onStartRoutine: (String) -> Unit,
    onExercises: () -> Unit,
    onNewRoutine: () -> Unit = {},
    onGym: () -> Unit = {},
    onShopping: () -> Unit = {},
    vm: PlanViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Column {
        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(tab == 0, onClick = { tab = 0 }, text = { Text(tr("Training", "Treino")) })
            Tab(tab == 1, onClick = { tab = 1 }, text = { Text(tr("Nutrition", "Nutrição")) })
        }
        if (tab == 0) TrainingTab(state, vm, onStartRoutine, onExercises, onNewRoutine, onGym) else NutritionTab(state, vm, onShopping)
    }
}

@Composable
private fun TrainingTab(state: PlanUiState, vm: PlanViewModel, onStartRoutine: (String) -> Unit, onExercises: () -> Unit, onNewRoutine: () -> Unit, onGym: () -> Unit) {
    var addingTo by remember { mutableStateOf<LocalDate?>(null) }
    var moving by remember { mutableStateOf<Pair<LocalDate, PlannedSession>?>(null) }
    val training by vm.training.collectAsStateWithLifecycle()
    // One day at a time: today on this week, Monday on next week.
    var selected by remember(state.weekOffset) {
        mutableStateOf(if (state.weekOffset == 0) state.today else state.week.firstOrNull()?.date ?: state.today)
    }
    LifecycleResumeEffect(Unit) {
        vm.refreshTraining()
        onPauseOrDispose { }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "hero") { TrainingHero(training, state.todayPlan, onStartRoutine, onExercises) }
        item {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(tr("This week", "Esta semana"), tr("Next week", "Próxima semana")).forEachIndexed { i, label ->
                    SegmentedButton(
                        selected = state.weekOffset == i,
                        onClick = { vm.showWeek(i) },
                        shape = SegmentedButtonDefaults.itemShape(i, 2),
                        label = { Text(label) },
                    )
                }
            }
        }
        item(key = "days") { DayPicker(state.week, selected, state.today, onSelect = { selected = it }) }
        items(state.week.filter { it.date == selected }, key = { it.date.toString() }) { day ->
            val date = day.date ?: return@items
            val isToday = date == state.today
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()).replaceFirstChar { it.uppercase() }}, ${date.dayOfMonth}" +
                            if (isToday) tr(" · today", " · hoje") else "",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (day.workMode == WorkMode.OFFICE) {
                        Text(tr("Office", "Escritório"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                    IconButton(onClick = { addingTo = date }) { Icon(Icons.Outlined.Add, contentDescription = tr("Add a session on $date", "Adicionar uma sessão a $date")) }
                }
                if (day.sessions.isEmpty()) {
                    Text(tr("Free day", "Dia livre"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                day.sessions.forEach { s ->
                    SessionRow(
                        s,
                        onStart = s.routineId?.let { id -> { onStartRoutine(id) } },
                        onSkip = if (s.type == SessionType.REST) null else ({ vm.skip(date, s) }),
                        onMove = if (s.type == SessionType.REST) null else ({ moving = date to s }),
                    )
                }
                state.changesOn(date).forEach { c ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            describe(c, state),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { vm.undo(c) }) { Text(tr("Undo", "Anular")) }
                    }
                }
            }
        }
        if (state.weekHasChanges) {
            item {
                TextButton(onClick = vm::resetWeek) { Text(tr("Reset this week to your usual plan", "Repor esta semana no plano habitual")) }
            }
        }
        item {
            Text(
                tr("Changes here only affect that week. To change your usual week, edit your sports in Profile.", "As alterações aqui só afetam essa semana. Para mudar a tua semana habitual, edita os teus desportos no Perfil."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                Text(tr("Home routines", "Rotinas em casa"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = onExercises) { IconLabel(Icons.Outlined.VideoLibrary, tr("Exercises & videos", "Exercícios e vídeos")) }
            }
        }
        items(ROUTINES, key = { it.first }) { (id, name, desc) ->
            val ls = state.levels[id]
            InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    RoutineArt(id)
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleSmall)
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val level = ls?.level ?: 1
                        Text(
                            tr("Level $level", "Nível $level") + when {
                                ls?.isMax == true -> tr(" · max", " · máximo")
                                else -> tr(" · ${ls?.easySessions ?: 0}/${Progression.SESSIONS_TO_LEVEL_UP} to level ${level + 1}", " · ${ls?.easySessions ?: 0}/${Progression.SESSIONS_TO_LEVEL_UP} para o nível ${level + 1}")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    FilledIconButton(
                        onClick = { onStartRoutine(id) },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        ),
                        modifier = Modifier.size(48.dp),
                    ) { Icon(Icons.Outlined.PlayArrow, contentDescription = tr("Start $name", "Começar $name")) }
                }
            }
        }
        item(key = "my-routines") { MyRoutinesSection(onStart = onStartRoutine, onNew = onNewRoutine) }
        item(key = "gym") {
            InfoCard(Modifier.padding(top = 8.dp).clickable(onClick = onGym)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    RoutineArt("gym")
                    Column(Modifier.weight(1f)) {
                        Text(tr("Gym log", "Registo do ginásio"), style = MaterialTheme.typography.titleSmall)
                        Text(tr("Sets, reps, weight, rest timer and your records", "Séries, repetições, peso, descanso e os teus recordes"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    addingTo?.let { date ->
        AlertDialog(
            onDismissRequest = { addingTo = null },
            title = { Text(tr("Add on ${date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())}", "Adicionar a ${date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())}")) },
            text = {
                Column {
                    state.addable.forEach { s ->
                        TextButton(onClick = { vm.add(date, s); addingTo = null }, modifier = Modifier.fillMaxWidth()) {
                            EmojiLabel(s.emoji, s.title + (s.time?.let { " · $it" } ?: ""), Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { addingTo = null }) { Text(tr("Cancel", "Cancelar")) } },
        )
    }
    moving?.let { (from, session) ->
        AlertDialog(
            onDismissRequest = { moving = null },
            title = { Text(tr("Move ${session.title} to…", "Mover ${session.title} para…")) },
            text = {
                Column {
                    state.week.mapNotNull { it.date }.filter { it != from }.forEach { d ->
                        TextButton(onClick = { vm.move(session, from, d); moving = null }, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "${d.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${d.dayOfMonth}",
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { moving = null }) { Text(tr("Cancel", "Cancelar")) } },
        )
    }
}

@Composable
private fun SessionRow(s: PlannedSession, onStart: (() -> Unit)?, onSkip: (() -> Unit)?, onMove: (() -> Unit)?) {
    var menu by remember { mutableStateOf(false) }
    val time = s.time?.let { " · $it" } ?: ""
    val dur = if (s.durationMin > 0) " · ${s.durationMin}′" else ""
    Row(verticalAlignment = Alignment.CenterVertically) {
        EmojiLabel(s.emoji, "${s.title}$time$dur", Modifier.weight(1f))
        if (onStart != null) IconButton(onClick = onStart) { Icon(Icons.Outlined.PlayArrow, contentDescription = tr("Start ${s.title}", "Começar ${s.title}")) }
        if (onSkip != null || onMove != null) {
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = tr("Options for ${s.title}", "Opções para ${s.title}")) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    onMove?.let { DropdownMenuItem(text = { Text(tr("Move to another day", "Mover para outro dia")) }, onClick = { menu = false; it() }) }
                    onSkip?.let { DropdownMenuItem(text = { Text(tr("Skip this week", "Saltar esta semana")) }, onClick = { menu = false; it() }) }
                }
            }
        }
    }
}

private fun describe(c: PlanChange, state: PlanUiState): String {
    fun dayName(d: LocalDate) = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    val partner = c.moveGroup?.let { g -> state.profile.planChanges.firstOrNull { it.moveGroup == g && it.id != c.id } }
    val name = c.session?.title ?: c.key.replaceFirstChar { it.uppercase() }
    return when {
        c.kind == PlanChangeKind.SKIP && partner != null -> tr("↪ $name moved to ${dayName(partner.date)}", "↪ $name passou para ${dayName(partner.date)}")
        c.kind == PlanChangeKind.ADD && partner != null -> tr("↩ $name moved here from ${dayName(partner.date)}", "↩ $name veio de ${dayName(partner.date)}")
        c.kind == PlanChangeKind.SKIP -> tr("✕ $name skipped this week", "✕ $name saltado esta semana")
        else -> tr("＋ $name added", "＋ $name adicionado")
    }
}

@Composable
private fun NutritionTab(state: PlanUiState, vm: PlanViewModel, onShopping: () -> Unit) {
    val t = state.targets
    val todayPlan = state.todayPlan
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            InfoCard {
                Text(tr("Today", "Hoje"), style = MaterialTheme.typography.titleMedium)
                val kcal = if (todayPlan.isTrainingDay) t.kcalTrainingDay else t.kcalRestDay
                Text(tr("${if (todayPlan.isTrainingDay) "Training day" else "Light day"}: ~$kcal kcal · ~${t.proteinG} g protein", "${if (todayPlan.isTrainingDay) "Dia de treino" else "Dia leve"}: ~$kcal kcal · ~${t.proteinG} g de proteína"))
                Text(
                    tr("Average ~${t.kcalAverage} kcal · Fat ~${t.fatG} g · Carbs ~${t.carbsG} g", "Média ~${t.kcalAverage} kcal · Gordura ~${t.fatG} g · Hidratos ~${t.carbsG} g"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Button(onClick = onShopping, modifier = Modifier.fillMaxWidth().height(52.dp), colors = strongButtonColors()) {
                IconLabel(Icons.Outlined.ShoppingCart, tr("Shopping list for the week", "Lista de compras da semana"))
            }
        }
        item { Text(tr("Meal ideas for today", "Ideias de refeições para hoje"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp)) }
        items(state.meals, key = { it.type }) { slot ->
            InfoCard {
                Text(slot.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                val meal = slot.meal
                if (meal == null) {
                    Text(tr("No ideas left. Show hidden meals below.", "Não há mais ideias. Mostra as refeições escondidas abaixo."))
                } else {
                    Text(meal.name, style = MaterialTheme.typography.bodyLarge)
                    Text(tr("~${meal.proteinG} g protein", "~${meal.proteinG} g de proteína"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row {
                        if (slot.options > 1) TextButton(onClick = { vm.shuffle(slot.type) }) { IconLabel(Icons.Outlined.Shuffle, tr("Another idea", "Outra ideia")) }
                        TextButton(onClick = { vm.hide(meal) }) { IconLabel(Icons.Outlined.ThumbDown, tr("Not for me", "Não é para mim")) }
                    }
                }
            }
        }
        if (state.hiddenCount > 0) {
            item {
                TextButton(onClick = vm::unhideAll) { Text(tr("Show ${state.hiddenCount} hidden meal(s) again", "Voltar a mostrar ${state.hiddenCount} refeição(ões) escondida(s)")) }
            }
        }
        item {
            InfoCard {
                SectionTitle(Icons.Outlined.LocalActivity, tr("Free meals this week", "Refeições livres esta semana"))
                Text(tr("${state.freeMealsLeft} of ${state.freeMealsPerWeek} left. Enjoy them, no guilt (80/20 rule).", "Restam ${state.freeMealsLeft} de ${state.freeMealsPerWeek}. Aproveita sem culpa (regra 80/20)."))
                if (state.freeMealsUsed.isNotEmpty()) {
                    Text(
                        tr("Used: ", "Usadas: ") + state.freeMealsUsed.joinToString { it.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()) },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Button(onClick = vm::useFreeMeal, enabled = state.freeMealsLeft > 0) { Text(tr("Use one", "Usar uma")) }
                    if (state.freeMealsUsed.isNotEmpty()) OutlinedButton(onClick = vm::undoFreeMeal) { Text(tr("Undo", "Anular")) }
                }
            }
        }
        item {
            InfoCard {
                SectionTitle(Icons.Outlined.Restaurant, tr("Plate method", "Método do prato"))
                Text(tr("½ vegetables · ¼ protein (a palm) · ¼ carbs (a fist) · a thumb of fat", "½ legumes · ¼ proteína (uma palma) · ¼ hidratos (um punho) · um polegar de gordura"))
            }
        }
        item {
            InfoCard {
                SectionTitle(Icons.Outlined.FitnessCenter, tr("Around training", "À volta do treino"))
                Text(tr("Carb + protein snack 2–3 h before. ~40 g protein at the meal after.", "Lanche com hidratos e proteína 2–3 h antes. ~40 g de proteína na refeição a seguir."))
            }
        }
    }
}

/** Top of the Training tab: this week's sessions as a big gauge, today's session and the main actions. */
@Composable
private fun TrainingHero(t: WeekTraining, today: com.focusfit.app.domain.DayPlan, onStartRoutine: (String) -> Unit, onExercises: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val next = today.sessions.firstOrNull { it.type != SessionType.REST }
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
    ) {
        Column(
            Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(scheme.primaryContainer.copy(alpha = 0.6f), Color.Transparent)))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                tr("THIS WEEK", "ESTA SEMANA"),
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurfaceVariant,
                letterSpacing = 1.sp,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(tr("Training", "Treino"), style = MaterialTheme.typography.displaySmall, modifier = Modifier.fillMaxWidth())
            GaugeArc(t.ratio, Modifier.padding(top = 12.dp)) {
                Text("${(t.ratio * 100).roundToInt()}%", style = MaterialTheme.typography.displayMedium)
                Text(
                    when {
                        t.planned == 0 -> tr("Free week", "Semana livre")
                        t.done >= t.planned -> tr("Week done!", "Semana feita!")
                        t.ratio >= 0.5f -> tr("On track", "No bom caminho")
                        t.done == 0 -> tr("Your first session awaits", "A primeira sessão espera por ti")
                        else -> tr("Let's go", "Vamos a isso")
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.primary,
                )
                Text(
                    tr("${t.done} of ${t.planned} sessions", "${t.done} de ${t.planned} sessões"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            Text(
                next?.let { tr("Today: ", "Hoje: ") + it.title + (it.time?.let { tm -> " · $tm" } ?: "") }
                    ?: tr("Today: rest day", "Hoje: dia de descanso"),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onExercises, modifier = Modifier.weight(1f).height(52.dp)) {
                    IconLabel(Icons.Outlined.VideoLibrary, tr("Exercises", "Exercícios"))
                }
                val routine = next?.routineId
                // Sport today: the 5-min warm-up is the main action until the game.
                if (next?.type == SessionType.SPORT) {
                    Button(
                        onClick = { onStartRoutine(WeekPlanner.WARMUP) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors = strongButtonColors(),
                    ) { IconLabel(Icons.Outlined.PlayArrow, tr("Warm-up", "Aquecer")) }
                } else Button(
                    onClick = { onStartRoutine(routine ?: "quick_core") },
                    modifier = Modifier.weight(1f).height(52.dp),
                    colors = strongButtonColors(),
                ) { IconLabel(Icons.Outlined.PlayArrow, if (routine != null) tr("Start", "Começar") else tr("Quick Core", "Core Rápido")) }
            }
        }
    }
}

/** Mon–Sun selector: day number in a circle, a dot per planned session underneath. */
@Composable
private fun DayPicker(week: List<com.focusfit.app.domain.DayPlan>, selected: LocalDate, today: LocalDate, onSelect: (LocalDate) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        week.forEach { day ->
            val date = day.date ?: return@forEach
            val isSel = date == selected
            val count = day.sessions.count { it.type != SessionType.REST }
            Column(
                Modifier.clip(MaterialTheme.shapes.medium).clickable { onSelect(date) }.padding(horizontal = 2.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).trimEnd('.').take(3).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSel) scheme.onSurface else scheme.onSurfaceVariant,
                )
                Box(
                    Modifier.size(40.dp).clip(CircleShape).then(
                        when {
                            isSel -> Modifier.background(scheme.inverseSurface)
                            date == today -> Modifier.border(2.dp, scheme.primary, CircleShape)
                            else -> Modifier.background(scheme.surfaceContainer)
                        },
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${date.dayOfMonth}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSel) scheme.inverseOnSurface else scheme.onSurface,
                    )
                }
                Row(Modifier.height(6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(count.coerceAtMost(3)) { Box(Modifier.size(5.dp).background(scheme.primary, CircleShape)) }
                }
            }
        }
    }
}

/** A small gradient tile with an icon, standing in for a photo on each home routine. */
@Composable
private fun RoutineArt(id: String) {
    val rp = ringPalette()
    val (icon, color) = when (id) {
        WeekPlanner.CORE_A -> Icons.Outlined.SelfImprovement to rp.move
        WeekPlanner.CORE_B -> Icons.Outlined.SportsMartialArts to rp.habits
        WeekPlanner.MOBILITY -> Icons.Outlined.AccessibilityNew to rp.water
        WeekPlanner.WARMUP -> Icons.Outlined.SportsTennis to rp.habits
        "gym" -> Icons.Outlined.FitnessCenter to rp.move
        else -> Icons.Outlined.Bolt to MaterialTheme.colorScheme.primary
    }
    Box(
        Modifier.size(60.dp)
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(listOf(color.copy(alpha = 0.95f), color.copy(alpha = 0.55f)))),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp)) }
}

// A getter (not a stored list) so the names follow the current language.
private val ROUTINES: List<Triple<String, String, String>> get() = listOf(
    Triple(WeekPlanner.CORE_A, tr("Core A · stability", "Core A · estabilidade"), tr("Dead bug, plank, side plank, bird dog, bridge · ~15 min", "Dead bug, prancha, prancha lateral, bird dog, ponte · ~15 min")),
    Triple(WeekPlanner.CORE_B, tr("Core B · power & rotation", "Core B · potência e rotação"), tr("Combat-focused circuit · ~15 min", "Circuito focado em combate · ~15 min")),
    Triple(WeekPlanner.MOBILITY, tr("Mobility", "Mobilidade"), tr("Hips, spine, thoracic · ~10 min", "Ancas, coluna, torácica · ~10 min")),
    Triple("quick_core", tr("Quick Core", "Core Rápido"), tr("When you're short on time · 5 min", "Para quando tens pouco tempo · 5 min")),
    Triple(WeekPlanner.WARMUP, tr("Warm-up before sport", "Aquecimento antes do desporto"), tr("Shoulders, hips, ankles, footwork · 5 min", "Ombros, ancas, tornozelos, pés · 5 min")),
)
