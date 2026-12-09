package com.focusfit.app.ui.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.focusfit.app.domain.Challenge
import com.focusfit.app.domain.MealIdea
import com.focusfit.app.domain.tr
import com.focusfit.app.ui.common.IconLabel
import com.focusfit.app.ui.common.InfoCard
import com.focusfit.app.ui.common.SectionTitle
import com.focusfit.app.ui.common.ringPalette
import java.time.LocalDate
import kotlin.math.roundToInt

private val FEELINGS = listOf("😫", "😕", "😐", "🙂", "🤩")

/** Asked when a sport to-do gets ticked: how long, how hard (1–10) and how it felt. */
@Composable
fun SportLogDialog(item: TodayItem, defaultMinutes: Int, onDismiss: () -> Unit, onJustTick: () -> Unit, onSave: (Int, Int, Int) -> Unit) {
    var minutes by remember { mutableStateOf(defaultMinutes.takeIf { it > 0 }?.toString() ?: "60") }
    var effort by remember { mutableFloatStateOf(6f) }
    var feeling by remember { mutableIntStateOf(3) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("How was ${item.def.title}?", "Como correu: ${item.def.title}?")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    minutes, { minutes = it.filter(Char::isDigit).take(3) },
                    label = { Text(tr("Minutes", "Minutos")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Text(tr("Effort: ${effort.roundToInt()}/10", "Esforço: ${effort.roundToInt()}/10"), style = MaterialTheme.typography.titleSmall)
                Slider(effort, { effort = it }, valueRange = 1f..10f, steps = 8)
                Text(
                    when (effort.roundToInt()) {
                        in 1..3 -> tr("Easy, could chat the whole time", "Fácil, dava para conversar o tempo todo")
                        in 4..6 -> tr("Moderate, working but comfortable", "Moderado, a trabalhar mas confortável")
                        in 7..8 -> tr("Hard, breathing heavily", "Difícil, a respirar com força")
                        else -> tr("Maximum, nothing left", "Máximo, sem nada no depósito")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(tr("How do you feel?", "Como te sentes?"), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FEELINGS.forEachIndexed { i, e ->
                        FilterChip(selected = feeling == i + 1, onClick = { feeling = i + 1 }, label = { Text(e, style = MaterialTheme.typography.titleMedium) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(minutes.toIntOrNull() ?: defaultMinutes, effort.roundToInt(), feeling) }, enabled = (minutes.toIntOrNull() ?: 0) > 0) {
                Text(tr("Save", "Guardar"))
            }
        },
        dismissButton = { TextButton(onClick = onJustTick) { Text(tr("Just tick it", "Só marcar")) } },
    )
}

/** Today's meals: protein and kcal against today's targets, and a button to log one. */
@Composable
fun MealsCard(m: MealsState, onLog: () -> Unit, onDelete: (Long) -> Unit) {
    val rp = ringPalette()
    InfoCard {
        SectionTitle(Icons.Outlined.Restaurant, tr("Meals", "Refeições"))
        Text(tr("Protein ${m.proteinG} of ${m.proteinTarget} g", "Proteína ${m.proteinG} de ${m.proteinTarget} g"), style = MaterialTheme.typography.titleSmall)
        LinearProgressIndicator(
            progress = { (m.proteinG / m.proteinTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = rp.habits,
        )
        Text(
            tr("~${m.kcal} of ~${m.kcalTarget} kcal", "~${m.kcal} de ~${m.kcalTarget} kcal") + when {
                m.logged.isEmpty() -> ""
                m.kcal > m.kcalTarget * 1.1 -> tr(" · above target", " · acima do alvo")
                else -> tr(" · within target", " · dentro do alvo")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        m.logged.forEach { meal ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(meal.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text("${meal.proteinG} g", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                IconButton(onClick = { onDelete(meal.id) }) { Icon(Icons.Outlined.Close, contentDescription = tr("Remove ${meal.name}", "Remover ${meal.name}")) }
            }
        }
        TextButton(onClick = onLog) { IconLabel(Icons.Outlined.Add, tr("I ate this", "Comi isto")) }
    }
}

/** Pick a meal idea (one tap) or type your own with rough protein and kcal. */
@Composable
fun LogMealDialog(ideas: List<MealIdea>, onDismiss: () -> Unit, onLog: (String?, String, Int, Int) -> Unit) {
    var custom by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    val types = listOf(
        "BREAKFAST" to tr("Breakfast", "Pequeno-almoço"),
        "LUNCH" to tr("Lunch", "Almoço"),
        "DINNER" to tr("Dinner", "Jantar"),
        "PRE_TRAINING" to tr("Before training", "Antes do treino"),
        "SNACK" to tr("Snack", "Lanche"),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("What did you eat?", "O que comeste?")) },
        text = {
            if (custom) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it.take(60) }, label = { Text(tr("Meal", "Refeição")) }, singleLine = true)
                    OutlinedTextField(protein, { protein = it.filter(Char::isDigit).take(3) }, label = { Text(tr("Protein (g, rough)", "Proteína (g, aprox.)")) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(kcal, { kcal = it.filter(Char::isDigit).take(4) }, label = { Text(tr("kcal (rough, optional)", "kcal (aprox., opcional)")) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            } else {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    types.forEach { (type, label) ->
                        val list = ideas.filter { it.type == type }
                        if (list.isEmpty()) return@forEach
                        item(key = type) { Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)) }
                        items(list, key = { it.id }) { meal ->
                            Row(
                                Modifier.fillMaxWidth().clickable { onLog(meal.id, meal.name, meal.proteinG, meal.kcal) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(meal.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Text("${meal.proteinG} g", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (custom) {
                Button(onClick = { onLog(null, name, protein.toIntOrNull() ?: 0, kcal.toIntOrNull() ?: 0) }, enabled = name.isNotBlank()) { Text(tr("Add", "Adicionar")) }
            } else {
                TextButton(onClick = { custom = true }) { Text(tr("Something else", "Outra coisa")) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "Cancelar")) } },
    )
}

/** The active 30-day challenge: today's target and a tick. */
@Composable
fun ChallengeTodayCard(c: Challenge, date: LocalDate, onToggle: () -> Unit) {
    val done = date in c.doneDays
    InfoCard(Modifier.clickable(onClick = onToggle)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionTitle(Icons.Outlined.EmojiEvents, "${c.type.emoji} ${c.type.title}")
                Text(
                    tr("Day ${c.dayOn(date)} of ${Challenge.LENGTH} · ", "Dia ${c.dayOn(date)} de ${Challenge.LENGTH} · ") + c.todayTarget(date),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    tr("${c.doneCount()} days done", "${c.doneCount()} dias feitos"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Checkbox(checked = done, onCheckedChange = { onToggle() })
        }
        LinearProgressIndicator(progress = { c.doneCount() / Challenge.LENGTH.toFloat() }, modifier = Modifier.fillMaxWidth())
    }
}
