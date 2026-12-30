package org.netswitch.app.vpn

import org.junit.Assert.assertEquals
import org.junit.Test
import org.netswitch.app.data.UserSettings

class RecoveryPolicyTest {
    @Test fun systemRestartRequiresAnEnabledSessionAndBootAlsoRequiresOptIn() {
        for (requested in listOf(false, true)) {
            for (restore in listOf(false, true)) {
                val settings = UserSettings(restoreOnBoot = restore, sessionRequested = requested)
                assertEquals(true, settings.shouldStart(StartReason.User))
                assertEquals(requested, settings.shouldStart(StartReason.SystemRestart))
                assertEquals(requested && restore, settings.shouldStart(StartReason.Boot))
            }
        }
    }
}
