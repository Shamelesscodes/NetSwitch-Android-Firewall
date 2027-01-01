package org.netswitch.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.netswitch.app.R
import org.netswitch.app.discovery.AppIcons
import org.netswitch.app.firewall.FirewallState
import org.netswitch.app.firewall.Phase
import org.netswitch.app.network.DefaultNetworkMonitor
import org.netswitch.app.network.DefaultTransport
import org.netswitch.app.vpn.FirewallRuntime
import org.netswitch.app.vpn.sessionEnabled
import org.netswitch.app.ui.profiles.AutomationViewModel
import org.netswitch.app.discovery.InstalledApp

@Composable
internal fun HomeScreen(model: HomeViewModel, icons: AppIcons, sessionRequested: Boolean, automation: AutomationViewModel) {
    val live by FirewallRuntime.state.collectAsStateWithLifecycle()
    val firewall = if (live.phase == Phase.Disabled && sessionRequested) {
        FirewallState(Phase.Interrupted)
    } else live
    val context = LocalContext.current.applicationContext
    val network = remember(context) { DefaultNetworkMonitor.get(context) }
    val transport by network.transport.collectAsStateWithLifecycle()
    val state by model.uiState.collectAsStateWithLifecycle()
    val automationFailed by automation.failed.collectAsStateWithLifecycle()
    val tileStart by FirewallRuntime.tileStartRequested.collectAsStateWithLifecycle()
    val requestStart = rememberFirewallStart()
    var temporaryApp by remember { mutableStateOf<InstalledApp?>(null) }
    LaunchedEffect(tileStart, state.loading, state.policy.canEnable) {
        if (tileStart && !state.loading) {
            FirewallRuntime.tileStartRequested.value = false
            if (!state.failed && state.policy.canEnable && !firewall.phase.sessionEnabled &&
                firewall.phase != Phase.Starting && firewall.phase != Phase.Stopping
            ) requestStart()
        }
    }
    val input by model.controls.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    // Echo edits synchronously so fast keyboard events never wait for Flow collection.
    var query by rememberSaveable { mutableStateOf(input.search) }
    LaunchedEffect(Unit) {
        if (query != input.search) model.search(query)
    }
    BackHandler(state.selected.isNotEmpty()) { model.clear() }
    Column(Modifier.fillMaxSize().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        val networkLabel = stringResource(when (transport) {
            DefaultTransport.Wifi -> R.string.network_wifi
            DefaultTransport.Cellular -> R.string.network_cellular
            DefaultTransport.Offline -> R.string.network_offline
            DefaultTransport.Other -> R.string.network_other
        })
        if (input.saveFailed || automationFailed) {
            TextButton(onClick = { model.dismissError(); automation.clearError() }) {
                Text(stringResource(R.string.save_error) + " " + stringResource(R.string.dismiss),
                    color = MaterialTheme.colorScheme.error)
            }
        }
        if (state.selected.isNotEmpty()) SelectionBar(state, model)
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "header") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.app_name), Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = model::toggleDetails) {
                        Text(stringResource(if (input.detailsVisible) R.string.hide_details else R.string.show_details))
                    }
                }
                AnimatedVisibility(input.detailsVisible) {
                    Text(stringResource(R.string.details), Modifier.padding(bottom = 12.dp),
                        style = MaterialTheme.typography.bodyMedium)
                }
                FirewallControl(firewall, networkLabel, state.policy.canEnable, !state.failed && !state.loading, requestStart)
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        model.search(it)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                    label = { Text(stringResource(R.string.search)) },
                    shape = MaterialTheme.shapes.extraLarge,
                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
                    trailingIcon = if (query.isEmpty()) null else ({
                        IconButton(onClick = { query = ""; model.search("") }) {
                            Icon(painterResource(R.drawable.ic_clear), stringResource(R.string.clear_query))
                        }
                    }),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                )
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Filter.entries.forEach { filter ->
                        val label = when (filter) {
                            Filter.All -> R.string.all
                            Filter.Allowed -> R.string.allowed
                            Filter.Partial -> R.string.partial
                            Filter.Blocked -> R.string.blocked
                            Filter.System -> R.string.system
                        }
                        FilterChip(input.filter == filter, { model.filter(filter) }, { Text(stringResource(label)) })
                    }
                }
                when {
                    state.loading -> {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text(stringResource(R.string.loading))
                    }
                    state.failed -> {
                        Text(stringResource(R.string.load_error))
                        TextButton(onClick = model::retry) { Text(stringResource(R.string.retry)) }
                    }
                    state.apps.isEmpty() -> {
                        val unfiltered = input.search.isBlank() && input.filter == Filter.All
                        Text(stringResource(if (unfiltered) R.string.no_apps else R.string.no_matches))
                        TextButton(onClick = {
                            if (unfiltered) model.retry() else {
                                query = ""
                                model.search("")
                                model.filter(Filter.All)
                            }
                        }) { Text(stringResource(if (unfiltered) R.string.retry else R.string.reset_filters)) }
                    }
                    else -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.visible_count, state.apps.size), Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall)
                        TextButton(onClick = model::selectAll) { Text(stringResource(R.string.select_all)) }
                    }
                }
            }
            items(state.apps, key = { "app:" + it.packageName }) { app ->
                val id = app.packageName
                val rule = state.rules[id]
                AppRow(app, icons, rule, id in firewall.routed, state.policy.rules[id].isDeniedOn(transport), id in state.selected,
                    onSelect = { model.select(id) },
                    onWifi = { model.change(setOf(id), wifi = it) },
                    onMobile = { model.change(setOf(id), mobile = it) },
                    onTemporary = { temporaryApp = app })
            }
        }
    }
    temporaryApp?.let { app ->
        TemporaryDialog(app.label, { temporaryApp = null }) { choice, minutes ->
            automation.temporary(app.packageName, choice, minutes)
            temporaryApp = null
        }
    }
}

@Composable
private fun SelectionBar(state: HomeUiState, model: HomeViewModel) {
    var expanded by remember { mutableStateOf(false) }
    var pending by remember(state.selected) { mutableStateOf<Triple<Int, Boolean?, Boolean?>?>(null) }
    pending?.let { (label, wifi, mobile) ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(pluralStringResource(R.plurals.confirm_bulk, state.selected.size, state.selected.size)) },
            text = { Text(stringResource(label)) },
            confirmButton = {
                TextButton(onClick = { pending = null; model.applySelection(wifi, mobile) }) {
                    Text(stringResource(R.string.apply_changes))
                }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.selected_count, state.selected.size), Modifier.weight(1f))
        TextButton(onClick = model::clear) { Text(stringResource(R.string.clear)) }
        Box {
            FilledTonalButton(onClick = { expanded = true }) { Text(stringResource(R.string.edit)) }
            DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                for ((label, wifi, mobile) in bulkChoices) {
                    DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = {
                        expanded = false
                        if (state.selected.size > 1) pending = Triple(label, wifi, mobile)
                        else model.applySelection(wifi, mobile)
                    })
                }
            }
        }
    }
}

private val bulkChoices = listOf(
    Triple(R.string.allow_all, true, true),
    Triple(R.string.deny_all, false, false),
    Triple(R.string.wifi_on, true, null),
    Triple(R.string.wifi_off, false, null),
    Triple(R.string.mobile_on, null, true),
    Triple(R.string.mobile_off, null, false),
)
