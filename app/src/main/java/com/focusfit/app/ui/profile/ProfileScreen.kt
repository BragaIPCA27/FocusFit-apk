package com.focusfit.app.ui.profile
import androidx.compose.material.icons.outlined.Language
import androidx.compose.ui.platform.LocalContext
import com.focusfit.app.ui.common.AppLanguage
import com.focusfit.app.ui.common.HeroCard
import com.focusfit.app.ui.common.StatRow
import com.focusfit.app.ui.common.StatPill
import com.focusfit.app.ui.common.emojiIcon
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.foundation.layout.FlowRow
import com.focusfit.app.ui.common.EmojiLabel
import com.focusfit.app.domain.tr
import com.focusfit.app.ui.common.SectionTitle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.focusfit.app.R
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focusfit.app.ui.common.InfoCard
import com.focusfit.app.ui.common.ScreenTitle
import com.focusfit.app.ui.plan.PlanViewModel
import com.focusfit.app.data.SettingsRepository

@Composable
fun ProfileScreen(
    onEdit: () -> Unit,
    onNotifications: () -> Unit,
    onTargets: () -> Unit,
    vm: PlanViewModel = hiltViewModel(),
    backup: BackupViewModel = hiltViewModel(),
    content: ContentViewModel = hiltViewModel(),
) {
    val contentState by content.state.collectAsStateWithLifecycle()
    var editingUrl by remember { mutableStateOf(false) }
    val state by vm.state.collectAsStateWithLifecycle()
    val message by backup.message.collectAsStateWithLifecycle()
    var confirmRestore by remember { mutableStateOf(false) }
    var editingAppearance by remember { mutableStateOf(false) }
    var editingLanguage by remember { mutableStateOf(false) }
    val p = state.profile
    val t = state.targets

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(backup::export)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(backup::import)
    }

    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            HeroCard(
                tr("Profile", "Perfil"),
                tr("You", "Tu"),
                Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
                subtitle = tr("${p.sex.name.lowercase().replaceFirstChar { it.uppercase() }}, ${p.age} · ${p.heightCm.toInt()} cm", "${if (p.sex.name == "MALE") "Homem" else "Mulher"}, ${p.age} · ${p.heightCm.toInt()} cm"),
            ) {
                StatRow(
                    "${p.weightKg}" to tr("kg now", "kg agora"),
                    "${p.targetWeightKg}" to tr("kg goal", "kg objetivo"),
                    "${t.bmi}" to tr("BMI", "IMC"),
                    modifier = Modifier.padding(top = 14.dp),
                )
                StatRow(
                    "${t.kcalAverage}" to tr("kcal / day", "kcal / dia"),
                    "${t.proteinG} g" to tr("protein", "proteína"),
                    "${t.waterMl / 1000.0} L" to tr("water", "água"),
                    modifier = Modifier.padding(top = 8.dp),
                )
                if (p.activities.isNotEmpty()) {
                    FlowRow(
                        Modifier.padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        p.activities.forEach { a ->
                            StatPill(
                                emojiIcon(a.emoji) ?: Icons.Outlined.EmojiEvents,
                                "${a.name} · ${a.days.sorted().joinToString(" ") { it.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault()).trimEnd('.').take(3) }}",
                            )
                        }
                    }
                }
            }
        }
        item {
            InfoCard(Modifier.padding(horizontal = 16.dp)) {
                SectionTitle(Icons.Outlined.Face, tr("Goal & food", "Objetivo e alimentação"))
                Text(tr("Goal: ${p.goal.name.lowercase()} → ${p.targetWeightKg} kg (${p.pace.kgPerWeek} kg/week)", "Objetivo: ${when (p.goal.name) { "LOSE" -> "perder"; "GAIN" -> "ganhar"; else -> "manter" }} → ${p.targetWeightKg} kg (${p.pace.kgPerWeek} kg/semana)"))
                Text(
                    tr("Food: ${p.dietStyle.label}", "Alimentação: ${p.dietStyle.label}") +
                        if (p.foodExcludes.isNotEmpty()) tr(" · avoids ${p.foodExcludes.joinToString { it.label.lowercase() }}", " · evita ${p.foodExcludes.joinToString { it.label.lowercase() }}") else "",
                )
                if (!p.targetOverrides.isEmpty) Text(tr("Custom targets in use", "Objetivos personalizados em uso"), color = MaterialTheme.colorScheme.primary)
            }
        }
        item {
            InfoCard(Modifier.padding(horizontal = 16.dp)) {
                SectionTitle(Icons.Outlined.Calculate, tr("Your numbers", "Os teus números"))
                Text(tr("BMI ${t.bmi} (healthy weight ${t.healthyWeightMinKg.toInt()}–${t.healthyWeightMaxKg.toInt()} kg)", "IMC ${t.bmi} (peso saudável ${t.healthyWeightMinKg.toInt()}–${t.healthyWeightMaxKg.toInt()} kg)"))
                Text(tr("BMR ~${t.bmr} kcal · daily burn ~${t.tdee} kcal", "Metabolismo basal ~${t.bmr} kcal · gasto diário ~${t.tdee} kcal"))
                Text(tr("Eat ~${t.kcalAverage} kcal/day on average", "Come ~${t.kcalAverage} kcal/dia em média"))
                Text(tr("Protein ~${t.proteinG} g · Water ${t.waterMl / 1000.0} L · Reading ${t.readingMin} min/day", "Proteína ~${t.proteinG} g · Água ${t.waterMl / 1000.0} L · Leitura ${t.readingMin} min/dia"))
            }
        }
        item {
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                SettingsRow(Icons.Outlined.Person, tr("Profile, sports & week", "Perfil, desportos e semana"), tr("Age, weight, goal and training days", "Idade, peso, objetivo e dias de treino"), onEdit)
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsRow(Icons.Outlined.Notifications, tr("Notifications", "Notificações"), tr("Reminders, quiet hours, suggestions", "Lembretes, horas de silêncio, sugestões"), onNotifications)
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsRow(Icons.Outlined.TrackChanges, tr("Targets & free meals", "Objetivos e refeições livres"), tr("Calories, protein, water, steps, reading", "Calorias, proteína, água, passos, leitura"), onTargets)
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsRow(Icons.Outlined.Palette, stringResource(R.string.appearance), tr("Light, dark, colours", "Claro, escuro, cores")) { editingAppearance = true }
                HorizontalDivider(Modifier.padding(start = 56.dp))
                SettingsRow(Icons.Outlined.Language, tr("Language", "Idioma"), AppLanguage.current(LocalContext.current).label()) { editingLanguage = true }
            }
        }
        item {
            val c = contentState
            InfoCard(Modifier.padding(horizontal = 16.dp)) {
                SectionTitle(Icons.Outlined.CloudDownload, tr("Exercises, videos & meals", "Exercícios, vídeos e refeições"))
                Text(if (c.downloaded) tr("Content v${c.version} (downloaded)", "Conteúdo v${c.version} (transferido)") else tr("Built-in content v${c.version}", "Conteúdo incluído v${c.version}"))
                Text(
                    listOfNotNull(c.status, c.lastCheck?.let { tr("checked $it", "verificado $it") }).joinToString(" · ")
                        .ifEmpty { tr("Checks for new exercises and meals weekly on Wi-Fi. Download only, nothing about you is sent.", "Procura novos exercícios e refeições uma vez por semana com Wi-Fi. Só transfere, nada sobre ti é enviado.") },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = content::checkNow, enabled = !c.checking && c.url.isNotBlank()) {
                        Text(if (c.checking) tr("Checking…", "A verificar…") else tr("Check now", "Verificar agora"))
                    }
                    TextButton(onClick = { editingUrl = true }) { Text(tr("Source", "Origem")) }
                    if (c.downloaded) TextButton(onClick = content::resetToBuiltIn) { Text(tr("Use built-in", "Usar o incluído")) }
                }
            }
        }
        item {
            InfoCard(Modifier.padding(horizontal = 16.dp)) {
                SectionTitle(Icons.Outlined.Backup, tr("Backup & restore", "Cópia de segurança e restauro"))
                Text(
                    tr("Everything stays on this phone. Save a backup file (e.g. to Drive or Downloads) before changing phones.", "Tudo fica neste telemóvel. Guarda uma cópia de segurança (ex.: no Drive ou em Transferências) antes de mudares de telemóvel."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { exportLauncher.launch(backup.suggestedFileName) }) { Text(tr("Save backup", "Guardar cópia")) }
                    OutlinedButton(onClick = { confirmRestore = true }) { Text(tr("Restore", "Restaurar")) }
                }
                message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            }
        }
        item {
            Text(
                tr("Estimates only, not medical advice.", "Apenas estimativas, não é aconselhamento médico."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }

    if (editingAppearance) AppearanceDialog(onDismiss = { editingAppearance = false })
    if (editingLanguage) LanguageDialog(onDismiss = { editingLanguage = false })

    if (editingUrl) {
        var url by remember { mutableStateOf(contentState.url) }
        AlertDialog(
            onDismissRequest = { editingUrl = false },
            title = { Text(tr("Content source", "Origem do conteúdo")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr("Web folder that holds manifest.json, workouts.json and meals.json (e.g. a public GitHub repo's raw URL). ", "Pasta na web com manifest.json, workouts.json e meals.json (ex.: o URL raw de um repositório público no GitHub). ") +
                            tr("Leave empty to turn online updates off.", "Deixa vazio para desligar as atualizações online."),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(value = url, onValueChange = { url = it }, singleLine = false, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { TextButton(onClick = { content.setUrl(url); editingUrl = false }) { Text(tr("Save", "Guardar")) } },
            dismissButton = {
                Row {
                    TextButton(onClick = { url = SettingsRepository.DEFAULT_CONTENT_URL }) { Text(tr("Default", "Predefinida")) }
                    TextButton(onClick = { editingUrl = false }) { Text(tr("Cancel", "Cancelar")) }
                }
            },
        )
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text(tr("Restore from a backup?", "Restaurar a partir de uma cópia?")) },
            text = { Text(tr("This replaces ALL current data in FocusFit with the backup's. It can't be undone. Save a backup first if unsure.", "Isto substitui TODOS os dados atuais do FocusFit pelos da cópia. Não pode ser anulado. Se tiveres dúvidas, guarda primeiro uma cópia.")) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestore = false
                    backup.clearMessage()
                    importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
                }) { Text(tr("Choose file", "Escolher ficheiro")) }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text(tr("Cancel", "Cancelar")) } },
        )
    }
}

/** One row of the settings list: icon, title, short description and a chevron. */
@Composable
private fun SettingsRow(icon: ImageVector, title: String, detail: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(detail) },
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        trailingContent = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}
