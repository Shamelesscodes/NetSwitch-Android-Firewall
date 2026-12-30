package org.netswitch.app.ui.home

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class HomeUiState(val detailsVisible: Boolean = false)

class HomeViewModel : ViewModel() {
    private val state = MutableStateFlow(HomeUiState())
    val uiState = state.asStateFlow()

    fun toggleDetails() {
        state.update { it.copy(detailsVisible = !it.detailsVisible) }
    }
}
