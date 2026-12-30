package org.netswitch.app.firewall

import java.io.Closeable
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.netswitch.app.rules.Rules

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
        runCurrent()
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
        runCurrent()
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
        runCurrent()
        plans.send(plan("a"))
        runCurrent()
        plans.send(plan("b"))
        runCurrent()
        task.cancelAndJoin()
        assertEquals(listOf("open a", "open b", "close a", "close b"), events)
        assertEquals(listOf(Phase.Active, Phase.Reconfiguring, Phase.Active), states.map { it.phase })
    }

    @Test fun burstConvergesOnLatestRuleWithoutLeakingSessions() = runTest {
        val task = launch { run() }
        repeat(100) { plans.send(plan("app$it")) }
        runCurrent()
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
        runCurrent()
        plans.send(plan("failure"))
        runCurrent()
        assertTrue(task.isCompleted)
        assertNotNull(failure)
        assertEquals(listOf("open a", "open failure", "close a"), events)
    }
}
