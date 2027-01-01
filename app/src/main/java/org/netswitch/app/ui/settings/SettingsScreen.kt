package org.netswitch.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Button
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import org.netswitch.app.ui.Note
import org.netswitch.app.ui.PrivacyNotes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.netswitch.app.R
import org.netswitch.app.ui.ScreenContent
import org.netswitch.app.data.ThemeMode
import org.netswitch.app.data.UserSettings

@Composable
internal fun SettingsScreen(
    settings: UserSettings,
    onSelect: (ThemeMode) -> Unit,
    onRestore: (Boolean) -> Unit,
    failed: Boolean,
) {
    var about by rememberSaveable { mutableStateOf(false) }
    if (about) {
        BackHandler { about = false }
        ScreenContent(R.string.about) {
            PrivacyNotes()
            Note(R.string.limits_title, R.string.limits_body)
            Text(stringResource(R.string.privacy_local))
            Button(onClick = { about = false }) { Text(stringResource(R.string.done)) }
        }
        return
    }
    ScreenContent(R.string.settings) {
        Text(stringResource(R.string.theme), style = MaterialTheme.typography.titleLarge)
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.selectableGroup()) {
                ThemeMode.entries.forEach { option ->
                    val label = when (option) {
                        ThemeMode.System -> R.string.system_default
                        ThemeMode.Light -> R.string.light
                        ThemeMode.Dark -> R.string.dark
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            .selectable(settings.theme == option, role = Role.RadioButton) { onSelect(option) }.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = settings.theme == option, onClick = null)
                        Text(stringResource(label), Modifier.padding(start = 16.dp))
                    }
                }
            }
        }
        val restoreLabel = stringResource(R.string.restore_boot)
        ListItem(
            headlineContent = { Text(restoreLabel) },
            supportingContent = { Text(stringResource(R.string.restore_boot_hint)) },
            trailingContent = {
                Switch(
                    checked = settings.restoreOnBoot,
                    onCheckedChange = onRestore,
                    modifier = Modifier.semantics { contentDescription = restoreLabel },
                )
            },
        )
        OutlinedButton(onClick = { about = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(stringResource(R.string.about))
        }
        if (failed) Text(stringResource(R.string.settings_error), color = MaterialTheme.colorScheme.error)
    }
}
