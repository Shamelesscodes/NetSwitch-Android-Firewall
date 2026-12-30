package org.netswitch.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {
    @Test
    fun startsWithSystemAndFollowsChanges() {
        val mode = UserSettings().theme
        assertEquals(ThemeMode.System, mode)
        assertFalse(mode.isDark(false))
        assertTrue(mode.isDark(true))
    }

    @Test
    fun explicitChoicesOverrideSystemUntilReset() {
        assertTrue(ThemeMode.Dark.isDark(false))
        assertFalse(ThemeMode.Light.isDark(true))
        assertTrue(ThemeMode.System.isDark(true))
    }
}
