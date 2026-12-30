package org.netswitch.app.ui.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeViewModelTest {
    @Test
    fun detailsCanBeOpenedAndClosedWithoutMutatingPreviousState() {
        val model = HomeViewModel()
        val initial = model.uiState.value
        assertFalse(initial.detailsVisible)

        model.toggleDetails()
        assertTrue(model.uiState.value.detailsVisible)
        assertFalse(initial.detailsVisible)

        model.toggleDetails()
        assertFalse(model.uiState.value.detailsVisible)
    }
}
