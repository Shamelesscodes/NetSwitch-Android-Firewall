package org.netswitch.app.network

import org.junit.Assert.*
import org.junit.Test
import org.netswitch.app.rules.Rules

class DefaultTransportTest {
    @Test fun storedRulesSelectOnlyDenialsForTheDefaultNetwork() {
        val rules = Rules(setOf("wifi-only", "both"), setOf("cell-only", "both"))
        val expected = mapOf(
            DefaultTransport.Wifi to setOf("wifi-only", "both"),
            DefaultTransport.Cellular to setOf("cell-only", "both"),
            DefaultTransport.Offline to setOf("both"),
            DefaultTransport.Other to setOf("both"),
        )
        for ((transport, denied) in expected) {
            assertEquals(denied, rules.deniedOn(transport))
            for (app in listOf("wifi-only", "cell-only", "both", "neither")) {
                assertEquals(app in denied, rules[app].isDeniedOn(transport))
            }
        }
    }

    @Test fun classificationRejectsVpnAndAmbiguousCapabilities() {
        assertEquals(DefaultTransport.Wifi, classifyTransport(true, true, true, false))
        assertEquals(DefaultTransport.Cellular, classifyTransport(true, true, false, true))
        assertEquals(DefaultTransport.Other, classifyTransport(true, false, true, false))
        assertEquals(DefaultTransport.Other, classifyTransport(true, true, true, true))
        assertEquals(DefaultTransport.Other, classifyTransport(true, true, false, false))
        assertEquals(DefaultTransport.Offline, classifyTransport(false, false, false, false))
    }
}
