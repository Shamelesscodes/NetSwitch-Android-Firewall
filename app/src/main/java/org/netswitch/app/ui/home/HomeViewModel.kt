package org.netswitch.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.netswitch.app.discovery.AppCatalog
import org.netswitch.app.discovery.InstalledApp
import org.netswitch.app.rules.Access
import org.netswitch.app.rules.RuleRepository
import org.netswitch.app.rules.Rules
import org.netswitch.app.rules.Policy

enum class Filter { All, Allowed, Partial, Blocked, System }

data class Controls(
    val search: String = "",
    val filter: Filter = Filter.All,
    val selected: Set<String> = emptySet(),
    val detailsVisible: Boolean = false,
    val saveFailed: Boolean = false,
)

data class HomeUiState(
    val apps: List<InstalledApp> = emptyList(),
    val rules: Rules = Rules(),
    val policy: Policy = Policy(Rules(), false),
    val selected: Set<String> = emptySet(),
    val loading: Boolean = true,
    val failed: Boolean = false,
)

fun List<InstalledApp>.matching(search: String, filter: Filter, rules: Rules): List<InstalledApp> {
    val term = search.trim()
    if (term.isEmpty() && filter == Filter.All) return this
    return filter { app ->
        (app.label.contains(term, true) || app.packageName.contains(term, true)) && when (filter) {
            Filter.All -> true
            Filter.System -> app.system
            Filter.Allowed -> rules[app.packageName].access == Access.Allowed
            Filter.Partial -> rules[app.packageName].access == Access.Partial
            Filter.Blocked -> rules[app.packageName].access == Access.Blocked
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    catalog: AppCatalog,
    private val repository: RuleRepository,
    policy: Flow<Policy> = repository.rules.map { Policy(it, it.hasDenials) },
) : ViewModel() {
    private val refresh = MutableStateFlow(0)
    private val input = MutableStateFlow(Controls())
    val controls = input.asStateFlow()

    private val source = refresh.flatMapLatest {
        combine(catalog.apps, repository.rules, policy) { apps, rules, resolved ->
            HomeUiState(apps, rules, policy = resolved, loading = false)
        }.onStart { emit(HomeUiState()) }
            .catch { emit(HomeUiState(loading = false, failed = true)) }
    }

    val uiState = combine(source, input) { state, controls ->
        val apps = state.apps.matching(controls.search, controls.filter, state.rules)
        val selected = if (controls.selected.isEmpty()) emptySet() else
            apps.mapNotNullTo(mutableSetOf()) { it.packageName.takeIf(controls.selected::contains) }
        state.copy(apps = apps, selected = selected)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), HomeUiState())

    fun search(value: String) = input.update { it.copy(search = value, selected = emptySet()) }
    fun filter(value: Filter) = input.update { it.copy(filter = value, selected = emptySet()) }
    fun toggleDetails() = input.update { it.copy(detailsVisible = !it.detailsVisible) }
    fun dismissError() = input.update { it.copy(saveFailed = false) }
    fun retry() = refresh.update { it + 1 }
    fun clear() = input.update { it.copy(selected = emptySet()) }
    fun selectAll() = input.update { it.copy(selected = uiState.value.apps.mapTo(mutableSetOf()) { app -> app.packageName }) }

    fun select(id: String) = input.update {
        val ids = uiState.value.selected
        it.copy(selected = if (id in ids) ids - id else ids + id)
    }

    fun change(ids: Set<String>, wifi: Boolean? = null, mobile: Boolean? = null) {
        if (ids.isNotEmpty()) save { it.change(ids, wifi, mobile) }
    }

    fun applySelection(wifi: Boolean?, mobile: Boolean?) {
        change(uiState.value.selected, wifi, mobile)
        clear()
    }

    private fun save(transform: (Rules) -> Rules) {
        viewModelScope.launch {
            try {
                repository.update(transform)
                dismissError()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                input.update { it.copy(saveFailed = true) }
            }
        }
    }
}
