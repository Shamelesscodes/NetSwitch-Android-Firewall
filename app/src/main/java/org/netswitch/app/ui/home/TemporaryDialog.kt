package org.netswitch.app.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.netswitch.app.R
import org.netswitch.app.rules.RuleChoice

@Composable
internal fun TemporaryDialog(label: String, onDismiss: () -> Unit, onSave: (RuleChoice, Long) -> Unit) {
    var choice by remember { mutableStateOf(RuleChoice.Block) }
    var preset by remember { mutableStateOf<Long?>(15) }
    var custom by remember { mutableStateOf("") }
    val minutes = preset ?: custom.trim().toIntOrNull()?.toLong()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.temporary_title, label)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(choice == RuleChoice.Block, { choice = RuleChoice.Block },
                        label = { Text(stringResource(R.string.deny_all)) })
                    FilterChip(choice == RuleChoice.Allow, { choice = RuleChoice.Allow },
                        label = { Text(stringResource(R.string.allow_all)) })
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((duration, labelId) in durations) {
                        FilterChip(preset == duration, { preset = duration }, label = { Text(stringResource(labelId)) })
                    }
                }
                FilterChip(preset == null, { preset = null }, label = { Text(stringResource(R.string.duration_custom)) })
                if (preset == null) OutlinedTextField(custom, { custom = it }, singleLine = true,
                    label = { Text(stringResource(R.string.duration_minutes)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Text(stringResource(R.string.temporary_note), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = minutes != null && minutes > 0, onClick = {
                if (minutes != null && minutes > 0) onSave(choice, minutes)
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private val durations = listOf(15L to R.string.duration_15, 30L to R.string.duration_30, 60L to R.string.duration_hour)
