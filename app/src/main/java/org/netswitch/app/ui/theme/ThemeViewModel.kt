package org.netswitch.app.ui.theme

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    System, Light, Dark;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Light -> false
        Dark -> true
    }
}

class ThemeViewModel : ViewModel() {
    private val selection = MutableStateFlow(ThemeMode.System)
    val mode = selection.asStateFlow()

    fun select(mode: ThemeMode) {
        selection.value = mode
    }
}
