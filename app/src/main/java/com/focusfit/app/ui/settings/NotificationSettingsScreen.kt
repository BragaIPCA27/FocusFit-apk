package com.focusfit.app.ui.settings

import com.focusfit.app.domain.tr
import androidx.compose.material.icons.outlined.NotificationsOff
import com.focusfit.app.ui.common.SectionTitle
import com.focusfit.app.ui.common.rememberAllowNotifications

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusfit.app.domain.ReminderCategory
import com.focusfit.app.ui.common.InfoCard
import com.focusfit.app.ui.common.TimePickerButton
import java.time.LocalTime

@Composable
fun NotificationSettingsScreen(onClose: () -> Unit, vm: NotificationSettingsViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val allowNotifications = rememberAllowNotifications()
    LifecycleResumeEffect(Unit) {
        vm.onResume()
        onPauseOrDispose { }
    }

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
                IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = tr("Back", "Voltar")) }
                Text(tr("Notifications", "Notificações"), style = MaterialTheme.typography.titleLarge)
            }
        }

        if (!s.canPost) item {
            Section {
                SectionTitle(Icons.Outlined.NotificationsOff, tr("Notifications are off for FocusFit", "As notificações do FocusFit estão desligadas"), style = MaterialTheme.typography.titleSmall)
                Text(tr("Turn them on so reminders can reach you.", "Liga-as para que os lembretes te cheguem."))
                Button(onClick = allowNotifications) { Text(tr("Turn on", "Ligar")) }
            }
        }
        if (!s.exactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) item {
            Section {
                Text(tr("⏰ Reminders may arrive up to 10 min late", "⏰ Os lembretes podem chegar até 10 min atrasados"), style = MaterialTheme.typography.titleSmall)
                Text(tr("Allow \"Alarms & reminders\" so they arrive on time.", "Permite \"Alarmes e lembretes\" para chegarem a horas."))
                Button(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
                    )
                }) { Text(tr("Allow", "Permitir")) }
            }
        }

        item {
            Section {
                Text(tr("What to remind you about", "Do que te devo lembrar"), style = MaterialTheme.typography.titleMedium)
                ReminderCategory.entries.forEach { c ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(c.label)
                            Text(c.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = c in s.settings.enabled, onCheckedChange = { vm.toggle(c, it) })
                    }
                }
            }
        }

        item {
            Section {
                Text(tr("Your day", "O teu dia"), style = MaterialTheme.typography.titleMedium)
                TimeRow(tr("Wake up", "Acordar"), s.settings.wakeTime, vm::setWake)
                TimeRow(tr("In bed by", "Na cama às"), s.settings.bedTime, vm::setBed)
                Text(tr("Quiet hours (no reminders)", "Horas de silêncio (sem lembretes)"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                TimeRow(tr("From", "Das"), s.settings.quietStart, vm::setQuietStart)
                TimeRow(tr("Until", "Até às"), s.settings.quietEnd, vm::setQuietEnd)
            }
        }

        item {
            Section {
                Text(tr("Reminder times", "Horas dos lembretes"), style = MaterialTheme.typography.titleMedium)
                TimeRow(tr("Core / mobility day", "Dia de core / mobilidade"), s.settings.homeWorkoutTime) { t -> vm.update { it.copy(homeWorkoutTime = t) } }
                TimeRow(tr("Reading", "Leitura"), s.settings.readingTime) { t -> vm.update { it.copy(readingTime = t) } }
                TimeRow(tr("Last water reminder", "Último lembrete de água"), s.settings.lastWaterTime) { t -> vm.update { it.copy(lastWaterTime = t) } }
                TimeRow(tr("Sunday review", "Revisão de domingo"), s.settings.weeklyReviewTime) { t -> vm.update { it.copy(weeklyReviewTime = t) } }
                Text(
                    tr("Training reminders follow each sport's time (2 h and 30 min before). The morning plan uses your wake-up time.", "Os lembretes de treino seguem a hora de cada desporto (2 h e 30 min antes). O plano da manhã usa a tua hora de acordar."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Section {
                Text(tr("Still to come today", "Ainda hoje"), style = MaterialTheme.typography.titleMedium)
                if (s.upcoming.isEmpty()) {
                    Text(tr("Nothing else today.", "Mais nada hoje."), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    tr("Reminders for to-dos you've already ticked are skipped.", "Os lembretes de tarefas já feitas são saltados."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(s.upcoming, key = { it.id }) { r ->
            Row(Modifier.padding(horizontal = 24.dp)) {
                Text(r.time.toLocalTime().toString(), modifier = Modifier.width(56.dp), color = MaterialTheme.colorScheme.primary)
                Text(r.title)
            }
        }

        item {
            OutlinedButton(onClick = vm::sendTest, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Text(tr("Send a test notification", "Enviar uma notificação de teste"))
            }
        }
    }
}

@Composable
private fun Section(content: @Composable () -> Unit) =
    InfoCard(Modifier.padding(horizontal = 16.dp), content)

@Composable
private fun TimeRow(label: String, time: LocalTime, onPick: (LocalTime) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        TimePickerButton(time, onPick)
    }
}
