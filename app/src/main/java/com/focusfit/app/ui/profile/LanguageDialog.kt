package com.focusfit.app.ui.profile

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.focusfit.app.domain.tr
import com.focusfit.app.ui.common.AppLanguage

/** How a language choice is named in the list (each language in its own words). */
fun AppLanguage.Choice.label(): String = when (this) {
    AppLanguage.Choice.SYSTEM -> tr("Same as the phone", "Igual ao telemóvel")
    AppLanguage.Choice.ENGLISH -> "English"
    AppLanguage.Choice.PORTUGUESE -> "Português"
}

@Composable
fun LanguageDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val current = AppLanguage.current(context)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Language", "Idioma")) },
        text = {
            Column(Modifier.selectableGroup()) {
                AppLanguage.Choice.entries.forEach { choice ->
                    Row(
                        Modifier.fillMaxWidth()
                            .selectable(
                                selected = choice == current,
                                role = Role.RadioButton,
                                onClick = {
                                    onDismiss()
                                    if (choice != current) context.findActivity()?.let { AppLanguage.set(it, choice) }
                                },
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = choice == current, onClick = null)
                        Text(choice.label(), Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Cancel", "Cancelar")) } },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
