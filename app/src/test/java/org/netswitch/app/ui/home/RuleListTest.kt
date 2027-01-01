package org.netswitch.app.ui.home

import org.junit.Assert.*
import org.junit.Test
import org.netswitch.app.discovery.InstalledApp
import org.netswitch.app.discovery.alphabetical
import org.netswitch.app.rules.Access
import org.netswitch.app.rules.Rules

class RuleListTest {
    private val apps = listOf(
        InstalledApp("org.b", "Alpha", true),
        InstalledApp("org.z", "bravo", false),
        InstalledApp("org.a", "alpha", false),
    ).alphabetical()
    private val rules = Rules().change(setOf("org.b", "org.z"), wifi = false)
        .change(setOf("org.z"), mobile = false)

    @Test fun largeCatalogReusesAllResultsAndCombinesSearchWithRules() {
        val catalog = List(3000) { InstalledApp("pkg.$it", "Label $it", it % 2 == 0) }
        assertSame(catalog, catalog.matching("  ", Filter.All, rules))
        val denied = catalog.filterIndexed { i, _ -> i % 3 == 0 }.mapTo(mutableSetOf()) { it.packageName }
        val updated = Rules(denied, denied)
        assertEquals(1000, catalog.matching("", Filter.Blocked, updated).size)
        assertEquals(listOf("pkg.2997"), catalog.matching("LABEL 2997", Filter.Blocked, updated).map { it.packageName })
    }

    @Test fun labelsSortIgnoringCaseWithPackageTieBreaker() {
        assertEquals(listOf("org.a", "org.b", "org.z"), apps.map { it.packageName })
    }

    @Test fun searchMatchesLabelOrPackageAndCombinesWithFilter() {
        assertEquals(2, apps.matching(" ALPh ", Filter.All, rules).size)
        assertEquals("org.z", apps.matching("ORG.Z", Filter.All, rules).single().packageName)
        assertTrue(apps.matching("bravo", Filter.System, rules).isEmpty())
        assertEquals("org.b", apps.matching("alpha", Filter.System, rules).single().packageName)
    }

    @Test fun filtersSeparatePartialFromFullyBlockedAndAllowed() {
        assertEquals("org.a", apps.matching("", Filter.Allowed, rules).single().packageName)
        assertEquals("org.b", apps.matching("", Filter.Partial, rules).single().packageName)
        assertEquals("org.z", apps.matching("", Filter.Blocked, rules).single().packageName)
    }

    @Test fun bulkChangeIsImmutableAndReversibleForHundredsOfPackages() {
        val ids = (0 until 750).mapTo(mutableSetOf()) { "app.$it" }
        val partial = rules.change(ids, mobile = false)
        val blocked = partial.change(ids, wifi = false)
        assertTrue(ids.all { rules[it].access == Access.Allowed })
        assertTrue(ids.all { partial[it].wifi && !partial[it].mobile })
        assertTrue(ids.all { blocked[it].access == Access.Blocked })
        assertEquals(rules, blocked.change(ids, wifi = true, mobile = true))
        assertEquals(rules, rules.change(emptySet(), false, false))
    }
}
