package org.netswitch.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.netswitch.app.network.DefaultTransport
import org.netswitch.app.vpn.StartReason
import org.netswitch.app.vpn.shouldStart

class ConfigurationPersistenceTest {
    @get:Rule val folder = TemporaryFolder(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir)

    private suspend fun reopen(block: suspend (UserPreferences, PreferenceRules) -> Unit) {
        val job = Job()
        val scope = CoroutineScope(Dispatchers.IO + job)
        try {
            val settings = PreferenceDataStoreFactory.create(scope = scope) {
                File(folder.root, "settings.preferences_pb")
            }
            val rules = PreferenceDataStoreFactory.create(scope = scope) {
                File(folder.root, "rules.preferences_pb")
            }
            block(UserPreferences(settings), PreferenceRules(rules))
        } finally {
            job.cancelAndJoin()
        }
    }

    @Test fun settingsAndIndependentRulesSurviveStoreRecreation() = runBlocking {
        reopen { preferences, rules ->
            assertEquals(UserSettings(), preferences.settings.first())
            preferences.completeWelcome()
            preferences.setTheme(ThemeMode.Dark)
            preferences.setRestoreOnBoot(true)
            preferences.setSessionRequested(true)
            rules.update { it.change(setOf("test.wifi"), wifi = false).change(setOf("test.mobile"), mobile = false) }
        }
        reopen { preferences, rules ->
            assertEquals(UserSettings(ThemeMode.Dark, restoreOnBoot = true, sessionRequested = true, onboarded = true), preferences.settings.first())
            assertEquals(setOf("test.wifi"), rules.rules.first().deniedOn(DefaultTransport.Wifi))
            assertEquals(setOf("test.mobile"), rules.rules.first().deniedOn(DefaultTransport.Cellular))
            preferences.setSessionRequested(false)
        }
        reopen { preferences, rules ->
            assertFalse(preferences.settings.first().shouldStart(StartReason.SystemRestart))
            assertFalse(preferences.settings.first().shouldStart(StartReason.Boot))
            assertEquals(setOf("test.wifi"), rules.rules.first().wifiDenied)
        }
    }
}
