package com.focusfit.app.ui.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.focusfit.app.data.ExtrasRepository
import com.focusfit.app.data.SettingsRepository
import com.focusfit.app.domain.Challenge
import com.focusfit.app.domain.ChallengeType
import com.focusfit.app.domain.SleepNight
import com.focusfit.app.domain.SleepStats
import com.focusfit.app.domain.tr
import com.focusfit.app.ui.common.InfoCard
import com.focusfit.app.ui.common.MiniBars
import com.focusfit.app.ui.common.SectionTitle
import com.focusfit.app.ui.common.TimePickerButton
import com.focusfit.app.ui.common.ringPalette
import com.focusfit.app.ui.common.strongButtonColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

data class HabitsExtrasState(
    val nights: List<SleepNight> = emptyList(),
    val bedTarget: LocalTime = LocalTime.of(23, 30),
    val wakeTarget: LocalTime = LocalTime.of(8, 0),
    val challenges: List<Challenge> = emptyList(),
) {
    val active: Challenge? get() = challenges.firstOrNull { it.isActive }
    val past: List<Challenge> get() = challenges.filter { !it.isActive }
}

@HiltViewModel
class HabitsExtrasViewModel @Inject constructor(
    private val extras: ExtrasRepository,
    settings: SettingsRepository,
) : ViewModel() {
    val today: LocalDate = LocalDate.now()

    val state: StateFlow<HabitsExtrasState> = combine(extras.sleep, settings.notifications, extras.challenges) { nights, n, ch ->
        HabitsExtrasState(nights, n.bedTime, n.wakeTime, ch)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HabitsExtrasState())

    /** Logs last night (went to bed yesterday evening, or after midnight). */
    fun logSleep(bed: LocalTime, wake: LocalTime) = viewModelScope.launch {
        extras.logSleep(SleepNight(today.minusDays(1), bed, wake))
    }

    fun start(type: ChallengeType) = viewModelScope.launch { extras.startChallenge(type, today) }

    fun giveUp(c: Challenge) = viewModelScope.launch { extras.endChallenge(c, today, completed = false) }
}

/** Sleep and 30-day challenges, below the reading section. */
@Composable
fun HabitsExtrasSection(vm: HabitsExtrasViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    var logging by remember { mutableStateOf(false) }
    var confirmGiveUp by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SleepCard(s, vm.today, onLog = { logging = true })
        ChallengesCard(s, vm.today, onStart = vm::start, onGiveUp = { confirmGiveUp = true })
    }
    if (logging) {
        val last = s.nights.lastOrNull()
        SleepDialog(
            bed = last?.bed ?: s.bedTarget,
            wake = last?.wake ?: s.wakeTarget,
            onDismiss = { logging = false },
            onSave = { b, w -> vm.logSleep(b, w); logging = false },
        )
    }
    if (confirmGiveUp) {
        s.active?.let { c ->
            AlertDialog(
                onDismissRequest = { confirmGiveUp = false },
                title = { Text(tr("Give up the challenge?", "Desistir do desafio?")) },
                text = { Text(tr("You can start a new one straight away.", "Podes começar outro logo a seguir.")) },
                confirmButton = { TextButton(onClick = { vm.giveUp(c); confirmGiveUp = false }) { Text(tr("Give up", "Desistir")) } },
                dismissButton = { TextButton(onClick = { confirmGiveUp = false }) { Text(tr("Keep going", "Continuar")) } },
            )
        }
    }
}

@Composable
private fun SleepCard(s: HabitsExtrasState, today: LocalDate, onLog: () -> Unit) {
    val lastNight = s.nights.firstOrNull { it.date == today.minusDays(1) }
    val avg = SleepStats.weekAverage(s.nights, today)
    val week = (7L downTo 1L).map { d -> s.nights.firstOrNull { it.date == today.minusDays(d) }?.minutes ?: 0 }
    InfoCard(Modifier.padding(horizontal = 16.dp)) {
        SectionTitle(Icons.Outlined.Bedtime, tr("Sleep", "Sono"), style = MaterialTheme.typography.titleLarge)
        if (lastNight != null) {
            Text(
                tr("Last night: ${SleepStats.format(lastNight.minutes)} (${lastNight.bed}–${lastNight.wake})", "Esta noite: ${SleepStats.format(lastNight.minutes)} (${lastNight.bed}–${lastNight.wake})"),
                style = MaterialTheme.typography.titleSmall,
            )
        } else {
            Text(tr("How did you sleep last night?", "Como dormiste esta noite?"), style = MaterialTheme.typography.titleSmall)
        }
        avg?.let {
            Text(
                tr("7-night average: ${SleepStats.format(it)}", "Média de 7 noites: ${SleepStats.format(it)}") +
                    if (it < 7 * 60) tr(" · aim for 7–8 h", " · tenta 7–8 h") else tr(" · good", " · bom"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (week.count { it > 0 } >= 2) MiniBars(week, ringPalette().water, goal = 7 * 60, description = tr("Sleep, last 7 nights", "Sono, últimas 7 noites"))
        Button(onClick = onLog, colors = strongButtonColors()) { Text(if (lastNight == null) tr("Log last night", "Registar esta noite") else tr("Edit last night", "Editar esta noite")) }
    }
}

@Composable
private fun SleepDialog(bed: LocalTime, wake: LocalTime, onDismiss: () -> Unit, onSave: (LocalTime, LocalTime) -> Unit) {
    var b by remember { mutableStateOf(bed) }
    var w by remember { mutableStateOf(wake) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Last night", "Esta noite")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Went to bed", "Deitei-me"), Modifier.weight(1f))
                    TimePickerButton(b) { b = it }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Woke up", "Acordei"), Modifier.weight(1f))
                    TimePickerButton(w) { w = it }
                }
                Text(SleepStats.format(SleepNight(LocalDate.now(), b, w).minutes), style = MaterialTheme.typography.headlineSmall)
            }
        },
        confirmButton = { Button(onClick = { onSave(b, w) }) { Text(tr("Save", "Guardar")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "Cancelar")) } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChallengesCard(s: HabitsExtrasState, today: LocalDate, onStart: (ChallengeType) -> Unit, onGiveUp: () -> Unit) {
    InfoCard(Modifier.padding(horizontal = 16.dp)) {
        SectionTitle(Icons.Outlined.EmojiEvents, tr("30-day challenges", "Desafios de 30 dias"), style = MaterialTheme.typography.titleLarge)
        val c = s.active
        if (c != null) {
            Text("${c.type.emoji} ${c.type.title}", style = MaterialTheme.typography.titleMedium)
            Text(
                tr("Day ${c.dayOn(today)} of ${Challenge.LENGTH} · ${c.doneCount()} done · today: ", "Dia ${c.dayOn(today)} de ${Challenge.LENGTH} · ${c.doneCount()} feitos · hoje: ") + c.todayTarget(today),
                style = MaterialTheme.typography.bodyMedium,
            )
            // 30 dots: done, missed, to come.
            val scheme = MaterialTheme.colorScheme
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                (0 until Challenge.LENGTH).forEach { i ->
                    val d = c.start.plusDays(i.toLong())
                    val color = when {
                        d in c.doneDays -> scheme.primary
                        d.isBefore(today) -> scheme.errorContainer
                        else -> scheme.surfaceContainerHighest
                    }
                    Box(Modifier.size(18.dp).clip(CircleShape).background(color))
                }
            }
            Text(
                tr("Tick it each day on Today. ${Challenge.TO_COMPLETE} of ${Challenge.LENGTH} days completes it.", "Marca-o todos os dias no Hoje. ${Challenge.TO_COMPLETE} de ${Challenge.LENGTH} dias cumprem-no."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onGiveUp) { Text(tr("Give up", "Desistir")) }
        } else {
            Text(tr("Pick one. It shows up on Today for 30 days.", "Escolhe um. Aparece no Hoje durante 30 dias."), style = MaterialTheme.typography.bodyMedium)
            ChallengeType.entries.forEach { t ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("${t.emoji} ${t.title}", style = MaterialTheme.typography.titleSmall)
                        Text(t.how, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { onStart(t) }) { Text(tr("Start", "Começar")) }
                }
            }
        }
        s.past.takeLast(3).reversed().forEach { p ->
            Text(
                "${p.type.emoji} ${p.type.title} · " + if (p.completed) tr("completed 🥇", "cumprido 🥇") else tr("${p.doneCount()}/${Challenge.LENGTH} days", "${p.doneCount()}/${Challenge.LENGTH} dias"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
