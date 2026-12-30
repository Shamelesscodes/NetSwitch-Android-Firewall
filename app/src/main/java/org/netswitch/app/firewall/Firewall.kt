package org.netswitch.app.firewall

import java.io.Closeable
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

enum class Phase { Disabled, PermissionRequired, Starting, Active, Reconfiguring, Stopping, Error }

data class FirewallState(
    val phase: Phase = Phase.Disabled,
    val routed: Set<String> = emptySet(),
    val skipped: Set<String> = emptySet(),
)

data class Identity(val uid: Int, val updated: Long)
data class Plan(val requested: Set<String>, val eligible: Map<String, Identity>)

interface TunnelBuilder {
    fun add(id: String, identity: Identity): Boolean
    fun establish(): Closeable
}

// Do not tear down the entire service for a transient empty set during a burst.
// Nonempty changes are forwarded immediately, including the initial plan.
@OptIn(FlowPreview::class)
internal fun Flow<Plan>.settledPlans(): Flow<Plan> =
    distinctUntilChanged().debounce { if (it.eligible.isEmpty()) 150L else 0L }.distinctUntilChanged()

// A single collector owns all replacements. Conflate only pending work, never interrupt
// a descriptor handoff when a newer rule arrives.
internal suspend fun runFirewall(
    plans: Flow<Plan>,
    builder: () -> TunnelBuilder,
    publish: suspend (FirewallState) -> Unit,
    stopping: suspend () -> Unit,
): FirewallState {
    var tunnel: Closeable? = null
    var current = FirewallState(Phase.Starting)
    try {
        plans.settledPlans().conflate().first { plan ->
            if (tunnel != null) publish(current.copy(phase = Phase.Reconfiguring))
            val next = builder()
            val added = plan.requested.filterTo(mutableSetOf()) { id ->
                val identity = plan.eligible[id] ?: return@filterTo false
                next.add(id, identity)
            }
            // Android includes EVERY application if no addAllowedApplication succeeded.
            if (added.isEmpty()) {
                current = FirewallState(skipped = plan.requested)
                true
            } else {
                val previous = tunnel
                tunnel = next.establish()
                previous?.close()
                current = FirewallState(Phase.Active, added, plan.requested - added)
                publish(current)
                false
            }
        }
        return current
    } finally {
        try {
            stopping()
        } finally {
            tunnel?.close()
        }
    }
}
