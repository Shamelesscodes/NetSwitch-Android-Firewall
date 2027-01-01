package org.netswitch.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.netswitch.app.data.ThemeMode
import org.netswitch.app.data.UserPreferences
import org.netswitch.app.data.UserSettings

internal class SettingsViewModel(private val preferences: UserPreferences) : ViewModel() {
    private val failed = MutableStateFlow(false)
    val saveFailed = failed.asStateFlow()
    val settings = preferences.settings.catch {
        failed.value = true
        emit(UserSettings(onboarded = true))
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun completeWelcome() = edit { preferences.completeWelcome() }

    fun select(mode: ThemeMode) = edit { preferences.setTheme(mode) }
    fun restoreOnBoot(enabled: Boolean) = edit { preferences.setRestoreOnBoot(enabled) }

    private fun edit(update: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                update()
                failed.value = false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed.value = true
            }
        }
    }
}
