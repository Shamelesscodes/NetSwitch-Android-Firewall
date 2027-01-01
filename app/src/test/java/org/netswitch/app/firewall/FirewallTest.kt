package org.netswitch.app.firewall

import java.io.Closeable
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.netswitch.app.rules.Rules
import org.netswitch.app.network.DefaultTransport

@OptIn(ExperimentalCoroutinesApi::class)
class FirewallTest {
    private val events = mutableListOf<String>()
    private val states = mutableListOf<FirewallState>()
    private val plans = Channel<Plan>(Channel.UNLIMITED)
    private val identity = Identity(10123, 1)
    private fun plan(vararg ids: String) = Plan(ids.toSet(), ids.associateWith { identity })

    private fun builder() = object : TunnelBuilder {
        val added = mutableListOf<String>()
        override fun add(id: String, identity: Identity): Boolean {
            if (id == "removed") return false
            added += id
            return true
        }
        override fun establish(): Closeable {
            check(added.isNotEmpty())
            val label = added.joinToString()
            events += "open $label"
            if (label == "failure") throw IOException()
            return Closeable { events += "close $label" }
        }
    }

    private suspend fun run() = runFirewall(plans.receiveAsFlow(), ::builder, { states += it }, {})

    @Test fun flappingTransportKeepsFullBlocksAndSettlesOnLatestNetwork() = runTest {
        val rules = Rules(setOf("both", "wifi"), setOf("both", "cell"))
        val transport = MutableStateFlow(DefaultTransport.Wifi)
        val task = launch {
            runFirewall(transport.map { plan(*rules.deniedOn(it).toTypedArray()).copy(keepWatching = true) },
                ::builder, { states += it }, {})
        }
        advanceTimeBy(151)
        repeat(8) {
            transport.value = DefaultTransport.Offline
            advanceTimeBy(40)
            transport.value = DefaultTransport.Cellular
            advanceTimeBy(40)
        }
        advanceTimeBy(151)
        assertTrue(states.all { "both" in it.routed })
        assertEquals(setOf("both", "cell"), states.last().routed)
        task.cancelAndJoin()
    }

    @Test fun sustainedChangesCannotStarveEnforcement() = runTest {
        val task = launch { run() }
        repeat(20) {
            plans.send(plan("always", "changing$it"))
            advanceTimeBy(40)
        }
        assertTrue(states.any { "always" in it.routed })
        advanceTimeBy(151)
        assertEquals(setOf("always", "changing19"), states.last().routed)
        task.cancelAndJoin()
        assertTrue(events.count { it.startsWith("open") } in 1..6)
        assertEquals(events.count { it.startsWith("open") }, events.count { it.startsWith("close") })
    }

    @Test fun uninstallAndReinstallRebuildEvenWithSamePackageName() = runTest {
        val task = launch { run() }
        val original = plan("app").copy(keepWatching = true)
        plans.send(original)
        advanceTimeBy(151)
        plans.send(original.copy(eligible = emptyMap()))
        advanceTimeBy(151)
        assertEquals(FirewallState(Phase.Waiting, skipped = setOf("app")), states.last())
        plans.send(original.copy(eligible = mapOf("app" to Identity(11000, 2))))
        advanceTimeBy(151)
        plans.send(original.copy(eligible = mapOf("app" to Identity(11000, 3))))
        advanceTimeBy(151)
        task.cancelAndJoin()
        assertEquals(List(3) { listOf("open app", "close app") }.flatten().sorted(), events.sorted())
        assertEquals(Phase.Active, states.last().phase)
    }

    @Test fun revokedDuringHandoffClosesTunnelAndCanStartFresh() = runTest {
        var revoked = false
        val task = launch {
            try {
                runFirewall(plans.receiveAsFlow(), {
                    if (events.isNotEmpty()) throw SecurityException()
                    builder()
                }, { states += it }, {})
            } catch (_: SecurityException) {
                revoked = true
            }
        }
        plans.send(plan("a"))
        advanceTimeBy(151)
        plans.send(plan("b"))
        advanceTimeBy(151)
        task.join()
        assertTrue(revoked)
        assertEquals(listOf("open a", "close a"), events)
        val retry = launch { run() }
        plans.send(plan("b"))
        advanceTimeBy(151)
        assertEquals(setOf("b"), states.last().routed)
        retry.cancelAndJoin()
        assertEquals("close b", events.last())
    }

    @Test fun cancellationDuringHandoverWindowCancelsPendingChanges() = runTest {
        val task = launch { run() }
        plans.send(plan("a"))
        advanceTimeBy(151)
        plans.send(plan("b"))
        advanceTimeBy(149)
        task.cancelAndJoin()
        assertEquals(listOf("open a", "close a"), events)
    }

    @Test fun onlyBothDeniedAreEligible() {
        val rules = Rules(wifiDenied = setOf("wifi", "both"), mobileDenied = setOf("mobile", "both"))
        assertEquals(setOf("both"), rules.fullyBlocked)
        assertTrue(rules.change(setOf("both"), wifi = true).fullyBlocked.isEmpty())
    }

    @Test fun neverEstablishEmptyMissingOrDisappearingPackages() = runTest {
        for (input in listOf(plan(), Plan(setOf("gone"), emptyMap()), plan("removed"))) {
            val final = runFirewall(flowOf(input), ::builder, { fail() }, {})
            assertEquals(Phase.Disabled, final.phase)
            assertEquals(input.requested, final.skipped)
        }
        assertTrue(events.isEmpty())
    }

    @Test fun reportsActualMembershipAndClosesLastTunnel() = runTest {
        val task = launch { run() }
        plans.send(plan("a", "b", "removed"))
        advanceTimeBy(151)
        assertEquals(setOf("a", "b"), states.single().routed)
        assertEquals(setOf("removed"), states.single().skipped)
        plans.send(plan())
        advanceTimeBy(151)
        runCurrent()
        assertTrue(task.isCompleted)
        assertEquals(listOf("open a, b", "close a, b"), events)
    }

    @Test fun transientEmptySetDoesNotStrandTheNextBlock() = runTest {
        val task = launch { run() }
        plans.send(plan("a"))
        advanceTimeBy(151)
        plans.send(plan())
        advanceTimeBy(50)
        plans.send(plan("b"))
        advanceTimeBy(200)
        assertTrue(task.isActive)
        assertEquals(setOf("b"), states.last().routed)
        task.cancelAndJoin()
    }

    @Test fun replacesBeforeClosingAndCancelsExactlyOnce() = runTest {
        val task = launch { run() }
        plans.send(plan("a"))
        advanceTimeBy(151)
        plans.send(plan("a"))
        advanceTimeBy(151)
        plans.send(plan("b"))
        advanceTimeBy(151)
        task.cancelAndJoin()
        assertEquals(listOf("open a", "open b", "close a", "close b"), events)
        assertEquals(listOf(Phase.Active, Phase.Reconfiguring, Phase.Active), states.map { it.phase })
    }

    @Test fun burstConvergesOnLatestRuleWithoutLeakingSessions() = runTest {
        val task = launch { run() }
        repeat(100) { plans.send(plan("app$it")) }
        advanceTimeBy(151)
        assertEquals(setOf("app99"), states.last().routed)
        task.cancelAndJoin()
        assertEquals(events.count { it.startsWith("open") }, events.count { it.startsWith("close") })
    }

    @Test fun failedReplacementClosesPreviousInsteadOfLeavingStaleRules() = runTest {
        var failure: IOException? = null
        val task = launch {
            try { run() } catch (e: IOException) { failure = e }
        }
        plans.send(plan("a"))
        advanceTimeBy(151)
        plans.send(plan("failure"))
        advanceTimeBy(151)
        assertTrue(task.isCompleted)
        assertNotNull(failure)
        assertEquals(listOf("open a", "open failure", "close a"), events)
    }

    @Test fun wifiOnlyDenialWaitsOnCellularAndRecoversAfterOffline() = runTest {
        val transport = MutableStateFlow(DefaultTransport.Cellular)
        val rules = Rules(wifiDenied = setOf("app"))
        val routePlans = transport.map { network ->
            val denied = rules.deniedOn(network)
            Plan(denied, denied.associateWith { identity }, keepWatching = rules.hasDenials)
        }
        val task = launch { runFirewall(routePlans, ::builder, { states += it }, {}) }
        advanceTimeBy(151)
        assertEquals(Phase.Waiting, states.last().phase)
        transport.value = DefaultTransport.Wifi
        advanceTimeBy(151)
        assertEquals(setOf("app"), states.last().routed)

        transport.value = DefaultTransport.Offline
        advanceTimeBy(50)
        transport.value = DefaultTransport.Wifi
        advanceTimeBy(151)
        assertEquals(listOf("open app"), events)

        transport.value = DefaultTransport.Offline
        advanceTimeBy(151)
        assertEquals(Phase.Waiting, states.last().phase)
        assertEquals(listOf("open app", "close app"), events)
        transport.value = DefaultTransport.Wifi
        advanceTimeBy(151)
        assertEquals(Phase.Active, states.last().phase)
        task.cancelAndJoin()
        assertEquals(listOf("open app", "close app", "open app", "close app"), events)
    }

    @Test fun cellularToWifiReplacesOnlyWhenMembershipChanges() = runTest {
        val transport = MutableStateFlow(DefaultTransport.Cellular)
        val rules = Rules(wifiDenied = setOf("both"), mobileDenied = setOf("both", "cell"))
        val routePlans = transport.map { network ->
            val denied = rules.deniedOn(network)
            Plan(denied, denied.associateWith { identity }, keepWatching = rules.hasDenials)
        }
        val task = launch { runFirewall(routePlans, ::builder, { states += it }, {}) }
        advanceTimeBy(151)
        assertEquals(setOf("both", "cell"), states.last().routed)
        transport.value = DefaultTransport.Wifi
        advanceTimeBy(151)
        assertEquals(setOf("both"), states.last().routed)
        transport.value = DefaultTransport.Offline
        advanceTimeBy(151)
        transport.value = DefaultTransport.Other
        advanceTimeBy(151)
        assertEquals(listOf("open both, cell", "open both", "close both, cell"), events)
        task.cancelAndJoin()
        assertEquals("close both", events.last())
    }
}
