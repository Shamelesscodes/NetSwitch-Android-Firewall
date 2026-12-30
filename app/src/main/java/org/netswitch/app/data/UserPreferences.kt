package org.netswitch.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    System, Light, Dark;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Light -> false
        Dark -> true
    }
}

data class UserSettings(
    val theme: ThemeMode = ThemeMode.System,
    val restoreOnBoot: Boolean = false,
    val sessionRequested: Boolean = false,
)

private val Context.userStore by preferencesDataStore("user_settings")

internal class UserPreferences(private val store: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.userStore)

    val settings = store.data.map { values ->
        UserSettings(
            theme = ThemeMode.entries.firstOrNull { it.name == values[themeKey] } ?: ThemeMode.System,
            restoreOnBoot = values[bootKey] ?: false,
            sessionRequested = values[sessionKey] ?: false,
        )
    }

    suspend fun setTheme(theme: ThemeMode) { store.edit { it[themeKey] = theme.name } }

    suspend fun setRestoreOnBoot(enabled: Boolean) { store.edit { it[bootKey] = enabled } }

    suspend fun setSessionRequested(requested: Boolean) { store.edit { it[sessionKey] = requested } }

    private companion object {
        val themeKey = stringPreferencesKey("theme")
        val bootKey = booleanPreferencesKey("restore_on_boot")
        val sessionKey = booleanPreferencesKey("session_requested")
    }
}
