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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.netswitch.app.R
import org.netswitch.app.ui.ScreenContent
import org.netswitch.app.ui.theme.ThemeMode

@Composable
internal fun SettingsScreen(mode: ThemeMode, onSelect: (ThemeMode) -> Unit) {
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
                        .selectable(mode == option, role = Role.RadioButton) { onSelect(option) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = mode == option, onClick = null)
                    Text(stringResource(label), Modifier.padding(start = 16.dp))
                }
            }
        }
        Text(stringResource(R.string.theme_hint), style = MaterialTheme.typography.bodyMedium)
    }
}
