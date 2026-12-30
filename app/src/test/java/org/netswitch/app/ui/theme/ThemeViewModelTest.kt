package org.netswitch.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeViewModelTest {
    @Test
    fun startsWithSystemAndFollowsChanges() {
        val mode = ThemeViewModel().mode.value
        assertEquals(ThemeMode.System, mode)
        assertFalse(mode.isDark(false))
        assertTrue(mode.isDark(true))
    }

    @Test
    fun explicitChoicesOverrideSystemUntilReset() {
        val model = ThemeViewModel()
        model.select(ThemeMode.Dark)
        assertTrue(model.mode.value.isDark(false))
        model.select(ThemeMode.Light)
        assertFalse(model.mode.value.isDark(true))
        model.select(ThemeMode.System)
        assertTrue(model.mode.value.isDark(true))
    }
}
