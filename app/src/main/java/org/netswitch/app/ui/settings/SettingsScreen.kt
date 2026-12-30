package org.netswitch.app.ui.settings

import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.Composable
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
    ScreenContent(R.string.settings) {
        Text(stringResource(R.string.theme), style = MaterialTheme.typography.titleLarge)
        Column(Modifier.selectableGroup()) {
            ThemeMode.entries.forEach { option ->
                val label = when (option) {
                    ThemeMode.System -> R.string.system_default
                    ThemeMode.Light -> R.string.light
                    ThemeMode.Dark -> R.string.dark
                }
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        .selectable(settings.theme == option, role = Role.RadioButton) { onSelect(option) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = settings.theme == option, onClick = null)
                    Text(stringResource(label), Modifier.padding(start = 16.dp))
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
        if (failed) Text(stringResource(R.string.settings_error), color = MaterialTheme.colorScheme.error)
    }
}
