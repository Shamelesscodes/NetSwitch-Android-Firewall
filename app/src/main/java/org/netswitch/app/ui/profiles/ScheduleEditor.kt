package org.netswitch.app.ui.profiles

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID
import org.netswitch.app.R
import org.netswitch.app.ui.home.semanticsLabel
import org.netswitch.app.discovery.InstalledApp
import org.netswitch.app.rules.Automation
import org.netswitch.app.rules.Profile
import org.netswitch.app.rules.Schedule

@Composable
internal fun ScheduleList(config: Automation, apps: List<InstalledApp>, model: AutomationViewModel) {
    var editing by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Schedule?>(null) }
    var removing by remember { mutableStateOf<Schedule?>(null) }
    Text(stringResource(R.string.schedule_hint), style = MaterialTheme.typography.bodyMedium)
    if (config.schedules.isEmpty()) Text(stringResource(R.string.empty_schedules))
    Button(onClick = { selected = null; editing = true }) { Text(stringResource(R.string.create_schedule)) }
    for (schedule in config.schedules) {
        val target = config.profiles.firstOrNull { it.id == schedule.profileId }?.name
            ?: stringResource(R.string.profile_count, schedule.apps.size)
        Card {
            ListItem(
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                headlineContent = { Text(stringResource(R.string.schedule_summary, schedule.start.toString(), schedule.end.toString(), target)) },
                supportingContent = { Text(schedule.weekdays.sorted().joinToString(" · ") { it.shortName() }) },
            )
            FlowRow(Modifier.padding(horizontal = 8.dp)) {
                TextButton(onClick = { selected = schedule; editing = true }) { Text(stringResource(R.string.edit_schedule)) }
                TextButton(onClick = { removing = schedule }) { Text(stringResource(R.string.delete_item)) }
            }
        }
    }
    if (editing) ScheduleEditor(selected, config.profiles, apps, { editing = false }) { schedule ->
        model.update { it.save(schedule) }
        editing = false
    }
    removing?.let { schedule ->
        ConfirmDelete(stringResource(R.string.schedule_item), "", { removing = null }) {
            model.update { it.copy(schedules = it.schedules.filterNot { item -> item.id == schedule.id }) }
            removing = null
        }
    }
}

@Composable
private fun ScheduleEditor(
    existing: Schedule?, profiles: List<Profile>, apps: List<InstalledApp>,
    onDismiss: () -> Unit, onSave: (Schedule) -> Unit,
) {
    var start by remember { mutableStateOf(existing?.start?.toString() ?: "09:00") }
    var end by remember { mutableStateOf(existing?.end?.toString() ?: "17:00") }
    var days by remember { mutableStateOf(existing?.weekdays ?: DayOfWeek.entries.take(5).toSet()) }
    var ids by remember { mutableStateOf(existing?.apps.orEmpty()) }
    var profile by remember { mutableStateOf(existing?.profileId) }
    var targetMenu by remember { mutableStateOf(false) }
    val from = parseTime(start)
    val until = parseTime(end)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.schedule_item)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(start, { start = it }, singleLine = true, modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.schedule_start)) }, isError = from == null)
                    OutlinedTextField(end, { end = it }, singleLine = true, modifier = Modifier.weight(1f),
                        label = { Text(stringResource(R.string.schedule_end)) }, isError = until == null || from == until)
                }
                Text(stringResource(if (from != null && until != null && until < from) R.string.overnight else R.string.schedule_time_hint))
                if (from != null && from == until) Text(stringResource(R.string.same_time), color = MaterialTheme.colorScheme.error)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (day in DayOfWeek.entries) {
                        FilterChip(day in days, { days = if (day in days) days - day else days + day },
                            label = { Text(day.shortName()) },
                            modifier = Modifier.semanticsLabel(day.getDisplayName(TextStyle.FULL, Locale.getDefault())))
                    }
                }
                if (days.isEmpty()) Text(stringResource(R.string.choose_days), color = MaterialTheme.colorScheme.error)
                Box {
                    OutlinedButton(onClick = { targetMenu = true }) {
                        Text(profiles.firstOrNull { it.id == profile }?.name ?: stringResource(R.string.selected_apps))
                    }
                    DropdownMenu(targetMenu, { targetMenu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.selected_apps)) },
                            onClick = { profile = null; targetMenu = false })
                        for (item in profiles) {
                            DropdownMenuItem(text = { Text(item.name) }, onClick = { profile = item.id; targetMenu = false })
                        }
                    }
                }
                if (profile == null) {
                    Text(stringResource(R.string.schedule_apps_note))
                    AppPicker(apps, ids) { id ->
                        Checkbox(id in ids, { selected -> ids = if (selected) ids + id else ids - id },
                            Modifier.semanticsLabel(stringResource(R.string.select_app, id)))
                    }
                }
            }
        },
        confirmButton = {
            val valid = from != null && until != null && from != until && days.isNotEmpty() &&
                (profile != null || ids.isNotEmpty())
            TextButton(enabled = valid, onClick = {
                if (from != null && until != null) onSave(Schedule(
                    existing?.id ?: UUID.randomUUID().toString(), from, until, days,
                    if (profile == null) ids else emptySet(), profile,
                ))
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun DayOfWeek.shortName() = getDisplayName(TextStyle.SHORT, Locale.getDefault())
private val timeFormat = Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9]")
private fun parseTime(text: String): LocalTime? = text.trim().takeIf(timeFormat::matches)?.let(LocalTime::parse)
