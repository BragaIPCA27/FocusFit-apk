@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.focusfit.app.ui.today

import androidx.compose.material.icons.outlined.Shield
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.automirrored.outlined.Undo
import com.focusfit.app.ui.common.ActivityRings
import com.focusfit.app.ui.common.Ring
import com.focusfit.app.ui.common.RingLegend
import com.focusfit.app.ui.common.ringPalette
import com.focusfit.app.ui.common.MiniBars
import com.focusfit.app.ui.common.WeekStrip
import com.focusfit.app.ui.common.strongButtonColors
import com.focusfit.app.ui.common.InfoCard
import com.focusfit.app.domain.Streaks
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Button
import com.focusfit.app.domain.tr
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.CardColors
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import com.focusfit.app.domain.TaskDef
import com.focusfit.app.ui.common.Confetti
import com.focusfit.app.ui.common.IconBadge
import com.focusfit.app.ui.common.StatPill
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.ui.res.stringResource
import com.focusfit.app.R
import com.focusfit.app.domain.Suggestion
import com.focusfit.app.ui.common.rememberAllowNotifications
import com.focusfit.app.ui.common.rememberCanPostNotifications
import com.focusfit.app.ui.common.rememberUndoSnackbar
import com.focusfit.app.domain.SuggestionAction
import com.focusfit.app.domain.TaskKind
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TodayScreen(onStartRoutine: (String) -> Unit, vm: TodayViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val suggestion by vm.suggestion.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf(false) }
    var showDone by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val showUndo = rememberUndoSnackbar()
    val deletedMessage = stringResource(R.string.deleted_todo)
    val promptDismissed by vm.notificationPromptDismissed.collectAsStateWithLifecycle()
    val canNotify = rememberCanPostNotifications()
    val allowNotifications = rememberAllowNotifications()
    val meals by vm.meals.collectAsStateWithLifecycle()
    val challenge by vm.challenge.collectAsStateWithLifecycle()
    val newAchievements by vm.newAchievements.collectAsStateWithLifecycle()
    var loggingSport by remember { mutableStateOf<TodayItem?>(null) }
    var loggingMeal by remember { mutableStateOf(false) }
    val snackbar = com.focusfit.app.ui.common.LocalSnackbarHost.current
    LifecycleResumeEffect(Unit) {
        vm.syncSteps()
        vm.checkAchievements()
        onPauseOrDispose { }
    }
    val s = state ?: return

    // Celebrate when the last to-do of the day gets ticked here (not when opening an already-finished day).
    var celebrating by remember { mutableStateOf(false) }
    var lastDone by remember { mutableStateOf<Boolean?>(null) }
    val allDone = s.items.isNotEmpty() && s.doneCount == s.items.size
    LaunchedEffect(allDone) {
        if (allDone && lastDone == false) celebrating = true
        lastDone = allDone
    }
    // A new achievement: confetti and its name at the bottom.
    LaunchedEffect(newAchievements) {
        val new = newAchievements
        if (new.isEmpty()) return@LaunchedEffect
        celebrating = true
        vm.achievementsShown()
        snackbar.showSnackbar(
            if (new.size == 1) tr("Achievement: ${new[0].emoji} ${new[0].title}", "Conquista: ${new[0].emoji} ${new[0].title}")
            else tr("${new.size} new achievements! See them in Progress.", "${new.size} novas conquistas! Vê-as em Progresso."),
        )
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { Header(s) }
            item(key = "week") { WeekCard(s) }
            if (!canNotify && !promptDismissed) item(key = "notifications") {
                NotificationPrompt(onAllow = allowNotifications, onNotNow = vm::dismissNotificationPrompt)
            }
            suggestion?.let { sug ->
                item(key = "suggestion") {
                    SuggestionBanner(
                        sug,
                        onAction = {
                            when (val a = sug.action) {
                                SuggestionAction.AddWater -> vm.addWater()
                                is SuggestionAction.StartRoutine -> onStartRoutine(a.routineId)
                                SuggestionAction.None -> Unit
                            }
                        },
                        onDismiss = { vm.dismissSuggestion(sug) },
                    )
                }
            }
            if (allDone) item(key = "all-done") { AllDoneBanner(Modifier.animateItem()) }
            challenge?.let { c -> item(key = "challenge") { ChallengeTodayCard(c, s.date, onToggle = { vm.toggleChallenge(c) }) } }

            // To-dos grouped as Training / Habits; finished ones fold into a "Done" section.
            val pending = s.items.filter { !it.done }
            val sections = listOf(
                tr("Training", "Treino") to pending.filter { it.isTraining },
                tr("Habits", "Hábitos") to pending.filter { !it.isTraining },
            )
            val doneItems = s.items.filter { it.done }
            val card: @Composable (TodayItem) -> Unit = { item ->
                val toggle = {
                    haptic.performHapticFeedback(if (item.done) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                    // Ticking a sport asks how it went (it can still be just ticked).
                    if (item.def.isSport && !item.done) loggingSport = item else vm.toggle(item)
                }
                when (val kind = item.def.kind) {
                    is TaskKind.Counter -> CounterCard(item, kind, s.waterWeek, onChange = {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        vm.changeCounter(item, it)
                    })
                    is TaskKind.Steps -> SwipeToToggle(item.done, enabled = !s.stepsLive, onToggle = toggle) {
                        StepsCard(item, kind, s.stepsWeek, live = s.stepsLive, onToggle = toggle)
                    }
                    TaskKind.Check -> SwipeToToggle(item.done, enabled = true, onToggle = toggle) {
                        CheckCard(
                            item,
                            onToggle = toggle,
                            onDelete = item.def.customId?.let { id -> { vm.deleteCustom(id); showUndo(deletedMessage) { vm.undoDelete() } } },
                            onStart = item.def.routineId?.let { id -> { onStartRoutine(id) } },
                        )
                    }
                }
            }
            sections.forEach { (title, list) ->
                if (list.isNotEmpty()) {
                    item(key = "header-$title") { SectionHeader(title, list.size, Modifier.animateItem()) }
                    items(list, key = { it.def.id }) { item -> Box(Modifier.animateItem()) { card(item) } }
                }
            }
            meals?.let { m ->
                item(key = "meals") { MealsCard(m, onLog = { loggingMeal = true }, onDelete = vm::deleteMeal) }
            }
            if (doneItems.isNotEmpty()) {
                item(key = "header-done") {
                    SectionHeader(
                        tr("Done", "Feitas"),
                        doneItems.size,
                        Modifier.animateItem(),
                        expanded = showDone,
                        onToggle = { showDone = !showDone },
                    )
                }
                if (showDone) items(doneItems, key = { it.def.id }) { item -> Box(Modifier.animateItem()) { card(item) } }
            }
        }
        FloatingActionButton(
            onClick = { adding = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            containerColor = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        ) { Icon(Icons.Outlined.Add, contentDescription = tr("Add a to-do", "Adicionar uma tarefa")) }
        if (celebrating) Confetti(onFinished = { celebrating = false })
    }

    loggingSport?.let { item ->
        SportLogDialog(
            item,
            defaultMinutes = item.def.durationMin,
            onDismiss = { loggingSport = null },
            onJustTick = { vm.toggle(item); loggingSport = null },
            onSave = { min, effort, feeling -> vm.logSport(item, min, effort, feeling); loggingSport = null },
        )
    }
    if (loggingMeal) {
        LogMealDialog(
            ideas = meals?.ideas.orEmpty(),
            onDismiss = { loggingMeal = false },
            onLog = { id, name, protein, kcal -> vm.logMeal(id, name, protein, kcal); loggingMeal = false },
        )
    }

    if (adding) {
        AddTaskDialog(
            onDismiss = { adding = false },
            onAdd = { title, repeat, days -> vm.addCustom(title, repeat, days); adding = false },
        )
    }
}

@Composable
private fun Header(s: TodayUiState) {
    val scheme = MaterialTheme.colorScheme
    val rp = ringPalette()
    fun ratio(done: Int, total: Int) = if (total == 0) 0f else done / total.toFloat()
    // White "hero" card with a soft green wash at the top: the day at a glance in three rings.
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainer),
    ) {
        Box(
            Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(scheme.primaryContainer.copy(alpha = 0.6f), Color.Transparent)))
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Column {
                Text(
                    s.dateLabel.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant,
                    letterSpacing = 1.sp,
                )
                Text(tr("Today", "Hoje"), style = MaterialTheme.typography.displaySmall)
                Text(s.dayLabel, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                Row(
                    Modifier.padding(top = 18.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    ActivityRings(
                        listOf(
                            Ring(ratio(s.moveDone, s.moveTotal), rp.move),
                            Ring(ratio(s.waterMl, s.waterTarget), rp.water),
                            Ring(ratio(s.habitsDone, s.habitsTotal), rp.habits),
                        ),
                        size = 132.dp,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        RingLegend(tr("Training", "Treino"), "${s.moveDone}/${s.moveTotal}", rp.move)
                        RingLegend(tr("Water", "Água"), "${s.waterMl.liters()}/${s.waterTarget.liters()} L", rp.water)
                        RingLegend(tr("Habits", "Hábitos"), "${s.habitsDone}/${s.habitsTotal}", rp.habits)
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatPill(Icons.Outlined.TaskAlt, tr("${s.doneCount}/${s.items.size} done", "${s.doneCount}/${s.items.size} feitas"))
                    StatPill(
                        Icons.Outlined.LocalFireDepartment,
                        if (s.streak > 0) tr("${s.streak}-day streak", if (s.streak == 1) "1 dia seguido" else "${s.streak} dias seguidos")
                        else tr("Finish 80% to start a streak", "Cumpre 80% para começar uma sequência"),
                    )
                    // One missed day a week doesn't break the streak; show when it has been used.
                    StatPill(
                        Icons.Outlined.Shield,
                        if (s.streakProtected) tr("Streak protected this week", "Sequência protegida esta semana")
                        else tr("1 day off allowed this week", "1 dia de folga permitido esta semana"),
                    )
                }
            }
        }
    }
}

/** "My week": Mon–Sun circles, ticked on days where 80% got done. */
@Composable
private fun WeekCard(s: TodayUiState) {
    InfoCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("My week", "A minha semana"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                "${(s.weekScore * 100).roundToInt()}%",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        WeekStrip(s.week, Streaks.GOOD_DAY, Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun AllDoneBanner(modifier: Modifier = Modifier) {
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.EmojiEvents, contentDescription = null, modifier = Modifier.size(28.dp))
            Column(Modifier.padding(start = 12.dp)) {
                Text(tr("All done for today!", "Tudo feito por hoje!"), style = MaterialTheme.typography.titleMedium)
                Text(tr("Every to-do ticked. Enjoy the rest of your day.", "Todas as tarefas cumpridas. Aproveita o resto do dia."), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Material icons for the built-in to-dos; sports and personal to-dos keep the emoji the user chose. */
private fun TaskDef.icon(): ImageVector? = when {
    routineId != null -> Icons.Outlined.SelfImprovement
    id == "steps" -> Icons.AutoMirrored.Outlined.DirectionsWalk
    id == "reading" -> Icons.AutoMirrored.Outlined.MenuBook
    id == "protein" -> Icons.Outlined.Restaurant
    id == "water" -> Icons.Outlined.WaterDrop
    id == "sleep" -> Icons.Outlined.Bedtime
    else -> null
}

/** The task's badge; it turns into a check mark when the task is done. */
@Composable
private fun TaskBadge(item: TodayItem) {
    val container by animateColorAsState(
        if (item.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
        label = "badge",
    )
    val content = if (item.done) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
    Crossfade(item.done, label = "badge icon") { done ->
        IconBadge(
            icon = if (done) Icons.Outlined.Check else item.def.icon(),
            emoji = item.def.emoji,
            container = container,
            content = content,
        )
    }
}

@Composable
private fun NotificationPrompt(onAllow: () -> Unit, onNotNow: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Text(stringResource(R.string.notif_prompt_title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.notif_prompt_text), style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.align(Alignment.End)) {
                TextButton(onClick = onNotNow) { Text(stringResource(R.string.not_now)) }
                TextButton(onClick = onAllow) { Text(stringResource(R.string.turn_on)) }
            }
        }
    }
}

/** Sessions and the steps goal count as training; everything else is a habit. */
private val TodayItem.isTraining: Boolean
    get() = def.id.startsWith("session_") || def.kind is TaskKind.Steps

/** A small section label over the list; with [onToggle] it folds/unfolds (used for "Done"). */
@Composable
private fun SectionHeader(title: String, count: Int, modifier: Modifier = Modifier, expanded: Boolean = true, onToggle: (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .then(if (onToggle != null) Modifier.clickable(onClick = onToggle) else Modifier)
            .padding(start = 4.dp, top = 10.dp, bottom = 2.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
        Text(
            " · $count",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.weight(1f),
        )
        if (onToggle != null) {
            Icon(
                if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) tr("Hide done", "Esconder feitas") else tr("Show done", "Mostrar feitas"),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Swipe a to-do to the right to tick or untick it; the card springs back into place. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToToggle(done: Boolean, enabled: Boolean, onToggle: () -> Unit, content: @Composable () -> Unit) {
    if (!enabled) { content(); return }
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd) onToggle()
            false // never actually dismiss: the list re-sorts the card itself
        },
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromEndToStart = false,
        backgroundContent = {
            val scheme = MaterialTheme.colorScheme
            Row(
                Modifier.fillMaxSize().clip(CardDefaults.shape)
                    .background(if (done) scheme.surfaceContainerHigh else scheme.primary)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (done) Icons.AutoMirrored.Outlined.Undo else Icons.Outlined.Check,
                    contentDescription = null,
                    tint = if (done) scheme.onSurface else scheme.onPrimary,
                )
                Text(
                    if (done) tr("Not done", "Por fazer") else tr("Done", "Feita"),
                    color = if (done) scheme.onSurface else scheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        },
    ) { content() }
}

@Composable
private fun CheckCard(item: TodayItem, onToggle: () -> Unit, onDelete: (() -> Unit)?, onStart: (() -> Unit)?) {
    Card(
        Modifier.fillMaxWidth().clip(CardDefaults.shape)
            .toggleable(value = item.done, role = Role.Checkbox, onValueChange = { onToggle() }),
        colors = doneColors(item.done),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TaskBadge(item)
            Column(Modifier.weight(1f)) {
                Text(item.def.title, style = MaterialTheme.typography.bodyLarge)
                item.def.detail?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (onStart != null && !item.done) {
                FilledTonalButton(onClick = onStart) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(tr("Start", "Começar"), Modifier.padding(start = 4.dp))
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, contentDescription = tr("Delete ${item.def.title}", "Apagar ${item.def.title}")) }
            }
        }
    }
}

@Composable
private fun CounterCard(item: TodayItem, kind: TaskKind.Counter, week: List<Int>, onChange: (Int) -> Unit) {
    val value = item.progress.value
    val progress by animateFloatAsState((value.toFloat() / kind.target).coerceAtMost(1f), label = "water")
    Card(Modifier.fillMaxWidth(), colors = doneColors(item.done)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TaskBadge(item)
                Column(Modifier.weight(1f)) {
                    Text(item.def.title, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "${value.liters()} / ${kind.target.liters()} L",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { onChange(-1) }, enabled = value > 0) {
                    Icon(Icons.Outlined.Remove, contentDescription = tr("Remove ${kind.step} ${kind.unit}", "Tirar ${kind.step} ${kind.unit}"))
                }
                // Tap = one glass; long-press = pick a bigger amount.
                var more by remember { mutableStateOf(false) }
                Box {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(48.dp).clip(CircleShape).combinedClickable(
                            onClickLabel = tr("Add ${kind.step} ${kind.unit}", "Adicionar ${kind.step} ${kind.unit}"),
                            onLongClickLabel = tr("Choose an amount", "Escolher a quantidade"),
                            onLongClick = { more = true },
                            onClick = { onChange(+1) },
                        ),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Add, contentDescription = tr("Add ${kind.step} ${kind.unit}", "Adicionar ${kind.step} ${kind.unit}"))
                        }
                    }
                    DropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                        listOf(2 to "+500 ml", 3 to "+750 ml", 4 to "+1 L").forEach { (glasses, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                leadingIcon = { Icon(Icons.Outlined.WaterDrop, contentDescription = null) },
                                onClick = { onChange(glasses); more = false },
                            )
                        }
                    }
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().padding(start = 52.dp, top = 8.dp, bottom = 4.dp),
                color = ringPalette().water,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            WeekBars(week, ringPalette().water, goal = kind.target, unit = tr("ml of water", "ml de água"))
        }
    }
}

/** Last-7-days bars under a card, today highlighted, with a small caption. */
@Composable
private fun WeekBars(values: List<Int>, color: Color, goal: Int?, unit: String) {
    if (values.count { it > 0 } < 2) return // one lonely bar says nothing yet
    Column(Modifier.padding(start = 52.dp, top = 10.dp, bottom = 2.dp)) {
        MiniBars(values, color, goal = goal, description = tr("Last 7 days: ${values.joinToString()} $unit", "Últimos 7 dias: ${values.joinToString()} $unit"))
        Text(
            tr("Last 7 days", "Últimos 7 dias"),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun SuggestionBanner(s: Suggestion, onAction: () -> Unit, onDismiss: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        // Blue-teal accent, so a suggestion stands apart from the green day card and the to-dos.
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
    ) {
        Row(
            Modifier.padding(start = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconBadge(icon = null, emoji = s.emoji, container = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
            Column(Modifier.weight(1f)) {
                Text(s.title, style = MaterialTheme.typography.titleSmall)
                Text(s.text, style = MaterialTheme.typography.bodyMedium)
                s.actionLabel?.let { label ->
                    // A filled button: a tonal one disappears on the card's own tonal colour.
                    Button(
                        onClick = onAction,
                        modifier = Modifier.padding(top = 10.dp),
                        colors = strongButtonColors(),
                    ) { Text(label) }
                }
            }
            IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = tr("Dismiss suggestion", "Dispensar sugestão")) }
        }
    }
}

@Composable
private fun StepsCard(item: TodayItem, kind: TaskKind.Steps, week: List<Int>, live: Boolean, onToggle: () -> Unit) {
    val progress by animateFloatAsState((item.progress.value.toFloat() / kind.target).coerceAtMost(1f), label = "steps")
    Card(
        Modifier.fillMaxWidth().clip(CardDefaults.shape)
            .toggleable(value = item.done, enabled = !live, role = Role.Checkbox, onValueChange = { onToggle() }),
        colors = doneColors(item.done),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TaskBadge(item)
                Column(Modifier.weight(1f)) {
                    Text(item.def.title, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        if (live) tr("${"%,d".format(item.progress.value)} / ${"%,d".format(kind.target)} · from Health Connect", "${"%,d".format(item.progress.value)} / ${"%,d".format(kind.target)} · do Health Connect")
                        else tr("Tap when done, or connect Health Connect in Habits", "Toca quando acabares, ou liga o Health Connect em Hábitos"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (live) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().padding(start = 52.dp, top = 8.dp, bottom = 4.dp),
                    color = ringPalette().move,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
            WeekBars(week, ringPalette().move, goal = kind.target, unit = tr("steps", "passos"))
        }
    }
}

/** Done cards take a soft primary tint; the change fades instead of snapping. */
@Composable
private fun doneColors(done: Boolean): CardColors {
    val color by animateColorAsState(
        if (done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        label = "card",
    )
    return CardDefaults.cardColors(containerColor = color)
}

@Composable
private fun AddTaskDialog(onDismiss: () -> Unit, onAdd: (String, Repeat, Set<DayOfWeek>) -> Unit) {
    var title by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf(Repeat.TODAY) }
    var days by remember { mutableStateOf(emptySet<DayOfWeek>()) }
    val valid = title.isNotBlank() && (repeat != Repeat.DAYS || days.isNotEmpty())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("New to-do", "Nova tarefa")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 60) title = it },
                    label = { Text(tr("What?", "O quê?")) },
                    placeholder = { Text(tr("e.g. Meal prep for the week", "ex.: Preparar as refeições da semana")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                val options = listOf(Repeat.TODAY to tr("Today", "Hoje"), Repeat.DAILY to tr("Every day", "Todos os dias"), Repeat.DAYS to tr("Some days", "Alguns dias"))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    options.forEachIndexed { i, (value, label) ->
                        SegmentedButton(
                            selected = repeat == value,
                            onClick = { repeat = value },
                            shape = SegmentedButtonDefaults.itemShape(i, options.size),
                            label = { Text(label, maxLines = 1) },
                        )
                    }
                }
                if (repeat == Repeat.DAYS) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DayOfWeek.entries.forEach { d ->
                            FilterChip(
                                selected = d in days,
                                onClick = { days = if (d in days) days - d else days + d },
                                label = { Text(d.getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onAdd(title, repeat, days) }, enabled = valid) { Text(tr("Add", "Adicionar")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "Cancelar")) } },
    )
}

private fun Int.liters(): String = "%.2f".format(this / 1000.0).trimEnd('0').trimEnd('.', ',')
