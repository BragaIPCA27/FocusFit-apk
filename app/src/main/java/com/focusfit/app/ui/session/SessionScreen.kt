package com.focusfit.app.ui.session
import com.focusfit.app.ui.common.HeroCard
import com.focusfit.app.ui.common.strongButtonColors
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.PlayArrow
import com.focusfit.app.domain.tr
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowDown
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowUp
import com.focusfit.app.ui.common.Bullet
import com.focusfit.app.ui.common.IconLabel
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import com.focusfit.app.R
import com.focusfit.app.ui.theme.Outfit

import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusfit.app.domain.Exercise
import com.focusfit.app.domain.Progression
import com.focusfit.app.domain.SessionBuilder
import com.focusfit.app.ui.common.ExerciseVideoDialog
import com.focusfit.app.ui.common.InfoCard
import kotlin.math.roundToInt

@Composable
fun SessionScreen(onClose: () -> Unit, vm: SessionViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    var video by remember { mutableStateOf<Exercise?>(null) }
    LaunchedEffect(s.phase) { if (s.phase == Phase.SAVED) onClose() }
    // Keep the screen awake for the whole session: the phone is often on the floor, out of reach.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    val routine = s.routine ?: return

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
            IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("Close session", "Fechar sessão")) }
            Column {
                Text(routine.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    tr("Level ${s.levelStatus.level} of ${Progression.MAX_LEVEL}", "Nível ${s.levelStatus.level} de ${Progression.MAX_LEVEL}"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (s.phase == Phase.ACTIVE) {
            LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (s.phase) {
                Phase.OVERVIEW -> {
                    Overview(s, vm::start, onVideo = { video = it })
                    CueChips(s, vm)
                }
                Phase.ACTIVE -> Active(s, vm, onVideo = { vm.pause(); video = it })
                Phase.RATE, Phase.SAVED -> Rate(vm::finish)
            }
        }
    }
    video?.let { e -> ExerciseVideoDialog(e, s.videoFor(e), onDismiss = { video = null }) }
}

@Composable
private fun Overview(s: SessionUiState, onStart: () -> Unit, onVideo: (Exercise) -> Unit) {
    val routine = s.routine!!
    val ls = s.levelStatus
    HeroCard(
        tr("Home routine", "Rotina em casa"),
        tr("~${SessionBuilder.estimatedMinutes(s.steps)} min", "~${SessionBuilder.estimatedMinutes(s.steps)} min"),
        subtitle = (if (routine.isCircuit) tr("Circuit", "Circuito") else tr("Sets", "Séries")) +
            tr(" · ${s.steps.filter { !it.isRest }.distinctBy { it.routineStepIndex }.size} exercises", " · ${s.steps.filter { !it.isRest }.distinctBy { it.routineStepIndex }.size} exercícios"),
    ) {
        LinearProgressIndicator(
            progress = { if (ls.isMax) 1f else ls.easySessions / Progression.SESSIONS_TO_LEVEL_UP.toFloat() },
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 6.dp).height(8.dp),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Text(
            when {
                ls.tooHard -> tr("Your last 2 sessions felt very hard. Use the Easier buttons where needed.", "As tuas 2 últimas sessões foram muito difíceis. Usa os botões Mais fácil onde precisares.")
                ls.isMax -> tr("Top level reached. Great work!", "Nível máximo atingido. Excelente trabalho!")
                else -> tr("${ls.easySessions}/${Progression.SESSIONS_TO_LEVEL_UP} comfortable sessions (effort ≤ ${Progression.EASY_RPE}) to unlock level ${ls.level + 1}.", "${ls.easySessions}/${Progression.SESSIONS_TO_LEVEL_UP} sessões confortáveis (esforço ≤ ${Progression.EASY_RPE}) para desbloquear o nível ${ls.level + 1}.")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    // Unique exercises in order, numbered, with their amount.
    InfoCard {
        s.steps.filter { !it.isRest }.distinctBy { it.routineStepIndex }.forEachIndexed { i, step ->
            val sets = s.steps.count { !it.isRest && it.routineStepIndex == step.routineStepIndex && it.sideLabel != "right" }
            val ex = step.exercise!!
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(32.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer) }
                Column(Modifier.weight(1f)) {
                    Text(ex.name, style = MaterialTheme.typography.bodyLarge)
                    Text("${sets}× ${step.amount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onVideo(ex) }) { Icon(if (s.videoFor(ex) != null) Icons.Outlined.PlayCircle else Icons.Outlined.Search, contentDescription = tr("How to do ${ex.name}", "Como fazer ${ex.name}")) }
            }
        }
    }
    Spacer(Modifier.height(4.dp))
    Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(56.dp), colors = strongButtonColors()) {
        IconLabel(Icons.Outlined.PlayArrow, tr("Start", "Começar"))
    }
    Text(
        tr("Stop if something hurts, especially your lower back, and switch to the easier version.", "Para se algo doer, sobretudo a lombar, e muda para a versão mais fácil."),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Active(s: SessionUiState, vm: SessionViewModel, onVideo: (Exercise) -> Unit) {
    val step = s.current ?: return
    // Each new exercise slides in from the side it comes from (forward or back).
    AnimatedContent(
        targetState = s.index,
        transitionSpec = {
            val dir = if (targetState > initialState) 1 else -1
            (slideInHorizontally { w -> dir * w / 3 } + fadeIn()) togetherWith (slideOutHorizontally { w -> -dir * w / 3 } + fadeOut())
        },
        label = "step",
    ) { idx ->
        val shown = s.steps.getOrNull(idx) ?: step
        val remaining = if (idx == s.index) s.remaining else shown.seconds
        Card(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            // Rest is blue, work is green, so you can tell them apart at a glance across the room.
            colors = if (shown.isRest) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer, contentColor = MaterialTheme.colorScheme.onTertiaryContainer)
            else CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(shown.setLabel, style = MaterialTheme.typography.labelLarge)
                Text(shown.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                if (remaining != null) {
                    CountdownRing(remaining = remaining, total = shown.seconds ?: remaining, paused = s.paused, rest = shown.isRest)
                } else {
                    Text(shown.amount, fontSize = 40.sp, fontWeight = FontWeight.Bold, fontFamily = Outfit)
                }
                // During a rest, the next exercise takes centre stage.
                if (shown.isRest && idx == s.index) {
                    s.next?.let { n ->
                        Text(tr("UP NEXT", "A SEGUIR"), style = MaterialTheme.typography.labelLarge, letterSpacing = 1.sp, modifier = Modifier.padding(top = 8.dp))
                        Text(n.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                        Text(n.amount, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = vm::back, enabled = s.index > 0, modifier = Modifier.weight(1f)) { Text(tr("Back", "Voltar")) }
        if (s.remaining != null) {
            OutlinedButton(onClick = vm::togglePause, modifier = Modifier.weight(1f)) { Text(if (s.paused) tr("Resume", "Retomar") else tr("Pause", "Pausa")) }
            Button(onClick = vm::advance, modifier = Modifier.weight(1f), colors = strongButtonColors()) { Text(tr("Skip", "Saltar")) }
        } else {
            Button(onClick = vm::advance, modifier = Modifier.weight(2f).height(52.dp), colors = strongButtonColors()) { IconLabel(Icons.Outlined.Check, tr("Done", "Feito")) }
        }
    }

    step.exercise?.let { ex ->
        AssistChip(onClick = { onVideo(ex) }, label = { Text(tr("How to do it (pauses the timer)", "Como fazer (pausa o temporizador)")) }, leadingIcon = { Icon(Icons.Outlined.PlayCircle, null, Modifier.size(18.dp)) })
    }

    if (s.easier != null || s.harder != null) {
        Column {
            s.easier?.let { e -> AssistChip(onClick = { vm.swap(e) }, label = { Text(tr("Easier: ${e.name}", "Mais fácil: ${e.name}")) }, leadingIcon = { Icon(Icons.Outlined.KeyboardDoubleArrowDown, null, Modifier.size(18.dp)) }) }
            s.harder?.let { h -> AssistChip(onClick = { vm.swap(h) }, label = { Text(tr("Harder: ${h.name}", "Mais difícil: ${h.name}")) }, leadingIcon = { Icon(Icons.Outlined.KeyboardDoubleArrowUp, null, Modifier.size(18.dp)) }) }
        }
    }

    step.exercise?.cues?.takeIf { it.isNotEmpty() }?.let { cues ->
        InfoCard { cues.forEach { Bullet(Icons.Outlined.Check, it) } }
    }
    if (!step.isRest) s.next?.let { n ->
        Text(
            tr("Next: ${n.title} · ${n.amount}", "A seguir: ${n.title} · ${n.amount}"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Big timer inside a ring that empties smoothly as the seconds run out. */
@Composable
private fun CountdownRing(remaining: Int, total: Int, paused: Boolean, rest: Boolean) {
    // Aim one second ahead and glide there over that second, so the ring moves continuously.
    val target = if (paused) remaining / total.toFloat() else ((remaining - 1).coerceAtLeast(0)) / total.toFloat()
    val fraction by animateFloatAsState(
        targetValue = target,
        animationSpec = if (paused) snap() else tween(durationMillis = 1_000, easing = LinearEasing),
        label = "countdown",
    )
    val color = if (rest) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
        CircularProgressIndicator(
            progress = { fraction },
            modifier = Modifier.size(200.dp),
            color = color,
            strokeWidth = 12.dp,
            trackColor = color.copy(alpha = 0.15f),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
        )
        Text(
            "%d:%02d".format(remaining / 60, remaining % 60),
            fontSize = 56.sp,
            fontWeight = FontWeight.Bold,
                fontFamily = Outfit,
            color = if (remaining <= 3) color else LocalContentColor.current,
        )
    }
}

@Composable
private fun CueChips(s: SessionUiState, vm: SessionViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = s.cues.beeps,
            onClick = { vm.setBeeps(!s.cues.beeps) },
            label = { Text(stringResource(R.string.session_beeps)) },
            leadingIcon = { Icon(Icons.Outlined.NotificationsActive, contentDescription = null, Modifier.size(18.dp)) },
        )
        FilterChip(
            selected = s.cues.voice,
            onClick = { vm.setVoice(!s.cues.voice) },
            label = { Text(stringResource(R.string.session_voice)) },
            leadingIcon = { Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, Modifier.size(18.dp)) },
        )
    }
}

@Composable
private fun Rate(onSave: (Int) -> Unit) {
    var rpe by remember { mutableFloatStateOf(6f) }
    val value = rpe.roundToInt()
    Text(tr("Session done! 🎉", "Sessão concluída! 🎉"), style = MaterialTheme.typography.headlineSmall)
    Text(tr("How hard was it?", "Quão difícil foi?"), style = MaterialTheme.typography.titleMedium)
    Text("$value / 10 · ${rpeLabel(value)}", style = MaterialTheme.typography.bodyLarge)
    Slider(value = rpe, onValueChange = { rpe = it }, valueRange = 1f..10f, steps = 8)
    Text(
        tr("Sessions rated ${Progression.EASY_RPE} or less count towards the next level.", "As sessões com nota ${Progression.EASY_RPE} ou menos contam para o próximo nível."),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Button(onClick = { onSave(value) }, modifier = Modifier.fillMaxWidth()) { Text(tr("Save", "Guardar")) }
}

private fun rpeLabel(rpe: Int) = when (rpe) {
    in 1..3 -> tr("very easy", "muito fácil")
    in 4..5 -> tr("comfortable", "confortável")
    in 6..7 -> tr("challenging", "desafiante")
    8 -> tr("hard", "difícil")
    else -> tr("very hard", "muito difícil")
}
