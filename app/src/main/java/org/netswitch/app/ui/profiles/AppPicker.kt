package org.netswitch.app.ui.profiles

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.netswitch.app.R
import org.netswitch.app.ui.home.semanticsLabel
import org.netswitch.app.discovery.InstalledApp
import org.netswitch.app.rules.RuleChoice

@Composable
internal fun RuleChoice.label(): String = stringResource(when (this) {
    RuleChoice.Allow -> R.string.allow_all
    RuleChoice.Wifi -> R.string.wifi_off
    RuleChoice.Mobile -> R.string.mobile_off
    RuleChoice.Block -> R.string.deny_all
})

@Composable
internal fun AppPicker(
    apps: List<InstalledApp>,
    savedIds: Set<String>,
    content: @Composable (String) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    val labels = remember(apps, savedIds) {
        buildMap {
            for (app in apps) put(app.packageName, app.label)
            for (id in savedIds) if (id !in this) put(id, id)
        }
    }
    val filtered = remember(labels, search) {
        labels.filter { (id, name) -> id.contains(search.trim(), true) || name.contains(search.trim(), true) }
    }
    OutlinedTextField(search, { search = it }, singleLine = true,
        label = { Text(stringResource(R.string.search)) }, modifier = Modifier.fillMaxWidth())
    if (filtered.isEmpty()) Text(stringResource(if (search.isBlank()) R.string.no_apps else R.string.no_matches))
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 180.dp)) {
        items(filtered.keys.toList(), key = { it }) { id ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(labels.getValue(id))
                    if (labels[id] != id) Text(id, style = MaterialTheme.typography.labelSmall)
                }
                content(id)
            }
        }
    }
}

@Composable
internal fun ChoiceMenu(id: String, choice: RuleChoice?, onChoice: (RuleChoice?) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { menu = true }, modifier = Modifier.semanticsLabel(stringResource(R.string.profile_rule, id))) {
            Text(choice?.label() ?: stringResource(R.string.inherit_rule))
        }
        DropdownMenu(menu, { menu = false }) {
            for (option in listOf(null) + RuleChoice.entries) {
                DropdownMenuItem(
                    text = { Text(option?.label() ?: stringResource(R.string.inherit_rule)) },
                    onClick = { menu = false; onChoice(option) },
                )
            }
        }
    }
}
