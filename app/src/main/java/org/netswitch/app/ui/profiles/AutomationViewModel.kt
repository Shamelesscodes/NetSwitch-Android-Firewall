package org.netswitch.app.ui.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.netswitch.app.data.AutomationStore
import org.netswitch.app.discovery.AppCatalog
import org.netswitch.app.rules.Automation
import org.netswitch.app.rules.RuleChoice

internal class AutomationViewModel(catalog: AppCatalog, private val store: AutomationStore) : ViewModel() {
    private val error = MutableStateFlow(false)
    val failed = error.asStateFlow()
    val configuration = store.data.catch { error.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)
    val apps = catalog.apps.catch { error.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    fun update(transform: (Automation) -> Automation) {
        viewModelScope.launch {
            try {
                store.update(transform)
                error.value = false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error.value = true
            }
        }
    }

    fun temporary(id: String, choice: RuleChoice, minutes: Long) = update {
        it.setTemporary(id, choice, Instant.now(), Duration.ofMinutes(minutes))
    }

    fun clearTemporary(id: String) = update { it.copy(temporary = it.temporary - id) }
    fun clearError() { error.value = false }
}
