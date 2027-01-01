package org.netswitch.app.ui.profiles

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.Duration
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlinx.coroutines.delay
import org.netswitch.app.R
import org.netswitch.app.discovery.InstalledApp
import org.netswitch.app.rules.Automation
import org.netswitch.app.rules.Profile
import org.netswitch.app.ui.ScreenContent

@Composable
internal fun ProfilesScreen(model: AutomationViewModel) {
    val loaded by model.configuration.collectAsStateWithLifecycle()
    val apps by model.apps.collectAsStateWithLifecycle()
    val failed by model.failed.collectAsStateWithLifecycle()

    ScreenContent(R.string.profiles) {
        if (failed) Text(stringResource(R.string.save_error), color = MaterialTheme.colorScheme.error)
        val configuration = loaded
        if (configuration == null) {
            if (!failed) CircularProgressIndicator()
        } else {
            var schedules by rememberSaveable { mutableStateOf(false) }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(R.string.app_groups, R.string.schedules).forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = schedules == (index == 1),
                        onClick = { schedules = index == 1 },
                        shape = SegmentedButtonDefaults.itemShape(index, 2),
                    ) { Text(stringResource(label)) }
                }
            }
            if (schedules) {
                ScheduleList(configuration, apps, model)
            } else {
                Text(stringResource(if (configuration.profiles.isEmpty()) R.string.empty_profiles else R.string.profile_hint),
                    style = MaterialTheme.typography.bodyMedium)
                ProfileList(configuration, apps, model)
            }
            val now by produceState(Instant.now(), configuration.temporary) {
                while (true) {
                    val snapshot = Instant.now()
                    value = snapshot
                    val next = configuration.temporary.values.map { it.expiresAt }
                        .filter { it > snapshot }.minOrNull() ?: break
                    delay(Duration.between(snapshot, next).toMillis().coerceAtLeast(1))
                }
            }
            val timers = configuration.temporary.filterValues { it.expiresAt > now }
            if (timers.isNotEmpty()) {
                HorizontalDivider()
                Text(stringResource(R.string.active_timers), style = MaterialTheme.typography.titleLarge)
                val formatter = DateTimeFormatter.ofPattern("EEE HH:mm").withZone(ZoneId.systemDefault())
                for ((id, timer) in timers) {
                    val label = apps.firstOrNull { it.packageName == id }?.label ?: id
                    ListItem(
                        headlineContent = { Text(label) },
                        supportingContent = { Text(stringResource(R.string.timer_until, timer.choice.label(), formatter.format(timer.expiresAt))) },
                        trailingContent = {
                            TextButton(onClick = { model.clearTemporary(id) }) { Text(stringResource(R.string.end_timer)) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileList(config: Automation, apps: List<InstalledApp>, model: AutomationViewModel) {
    var editor by remember { mutableStateOf<Profile?>(null) }
    var duplicate by remember { mutableStateOf<String?>(null) }
    var removing by remember { mutableStateOf<Profile?>(null) }

    Button(onClick = { editor = Profile(UUID.randomUUID().toString(), "") }) {
        Text(stringResource(R.string.create_profile))
    }
    for (profile in config.profiles) {
        val active = config.activeProfile == profile.id
        val palette = MaterialTheme.colorScheme
        Card(colors = CardDefaults.cardColors(
            containerColor = if (active) palette.primaryContainer else palette.surfaceContainerLow,
        )) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(profile.name, style = MaterialTheme.typography.titleMedium)
                Text(if (profile.rules.isEmpty()) stringResource(R.string.no_rules)
                    else stringResource(R.string.profile_count, profile.rules.size),
                    style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalButton(onClick = {
                        model.update { current ->
                            if (current.profiles.none { it.id == profile.id }) current
                            else current.copy(activeProfile = if (active) null else profile.id)
                        }
                    }) { Text(stringResource(if (active) R.string.deactivate_profile else R.string.activate_profile)) }
                    TextButton(onClick = { editor = profile }) { Text(stringResource(R.string.edit_profile)) }
                    Box {
                        var expanded by remember(profile.id) { mutableStateOf(false) }
                        IconButton(onClick = { expanded = true }) {
                            Icon(painterResource(R.drawable.ic_more), stringResource(R.string.profile_actions, profile.name))
                        }
                        DropdownMenu(expanded, { expanded = false }) {
                            val copyName = stringResource(R.string.copy_profile_name, profile.name)
                            DropdownMenuItem(text = { Text(stringResource(R.string.duplicate_profile)) }, onClick = {
                                expanded = false
                                duplicate = profile.id
                                val name = generateSequence(1) { it + 1 }.map {
                                    if (it == 1) copyName else "$copyName $it"
                                }.first { candidate -> config.profiles.none { it.name.equals(candidate, true) } }
                                editor = profile.copy(id = UUID.randomUUID().toString(), name = name)
                            })
                            DropdownMenuItem(text = { Text(stringResource(R.string.delete_item), color = palette.error) },
                                onClick = { expanded = false; removing = profile })
                        }
                    }
                }
            }
        }
    }
    editor?.let { draft ->
        ProfileEditor(draft, config, apps, onDismiss = { editor = null; duplicate = null }) { saved ->
            val source = duplicate
            model.update { current ->
                if (source == null) current.save(saved)
                else current.duplicate(source, saved.id, saved.name).save(saved)
            }
            editor = null
            duplicate = null
        }
    }
    removing?.let { profile ->
        ConfirmDelete(profile.name, stringResource(R.string.delete_profile_note), { removing = null }) {
            model.update { it.deleteProfile(profile.id) }
            removing = null
        }
    }
}

@Composable
private fun ProfileEditor(
    draft: Profile, config: Automation, apps: List<InstalledApp>,
    onDismiss: () -> Unit, onSave: (Profile) -> Unit,
) {
    var name by remember(draft.id) { mutableStateOf(draft.name) }
    var rules by remember(draft.id) { mutableStateOf(draft.rules) }
    val repeatedName = config.profiles.any { it.id != draft.id && it.name.equals(name.trim(), true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_profile)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.profile_name)) },
                    singleLine = true, isError = repeatedName)
                if (repeatedName) Text(stringResource(R.string.profile_existing_name))
                AppPicker(apps, rules.keys) { id ->
                    ChoiceMenu(id, rules[id]) { choice ->
                        rules = if (choice == null) rules - id else rules + (id to choice)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank() && !repeatedName,
                onClick = { onSave(draft.copy(name = name.trim(), rules = rules)) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
internal fun ConfirmDelete(label: String, note: String, onDismiss: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_named, label)) },
        text = { if (note.isNotEmpty()) Text(note) },
        confirmButton = { TextButton(onClick = onDelete) { Text(stringResource(R.string.delete_item)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
