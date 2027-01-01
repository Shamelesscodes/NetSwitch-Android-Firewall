package org.netswitch.app.firewall

import java.io.Closeable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first

enum class Phase { Disabled, Interrupted, PermissionRequired, Starting, Active, Waiting, Reconfiguring, Stopping, Error }

data class FirewallState(
    val phase: Phase = Phase.Disabled,
    val routed: Set<String> = emptySet(),
    val skipped: Set<String> = emptySet(),
)

data class Identity(val uid: Int, val updated: Long)
data class Plan(
    val requested: Set<String>,
    val eligible: Map<String, Identity>,
    val keepWatching: Boolean = false,
)

interface TunnelBuilder {
    fun add(id: String, identity: Identity): Boolean
    fun establish(): Closeable
}

// A trailing debounce can postpone enforcement indefinitely during sustained churn.
// Keep only the latest plan per bounded window, including transient empty plans.
internal fun Flow<Plan>.settledPlans(): Flow<Plan> = flow {
    coroutineScope {
        val pending = this@settledPlans.distinctUntilChanged().conflate().produceIn(this)
        for (first in pending) {
            delay(150)
            emit(pending.tryReceive().getOrNull() ?: first)
        }
    }
}.distinctUntilChanged()

// A single collector owns all replacements. Conflate only pending work, never interrupt
// a descriptor handoff when a newer rule arrives.
internal suspend fun runFirewall(
    plans: Flow<Plan>,
    builder: () -> TunnelBuilder,
    publish: suspend (FirewallState) -> Unit,
    stopping: suspend () -> Unit,
): FirewallState {
    var tunnel: Closeable? = null
    var installed = emptyMap<String, Identity>()
    var current = FirewallState(Phase.Starting)
    try {
        plans.settledPlans().first { plan ->
            if (tunnel != null && installed == plan.eligible) {
                val next = current.copy(skipped = plan.requested - current.routed)
                if (next != current) publish(next)
                current = next
                return@first false
            }
            if (tunnel != null) publish(current.copy(phase = Phase.Reconfiguring))
            val next = if (plan.eligible.isEmpty()) null else builder()
            val added = plan.requested.filterTo(mutableSetOf()) { id ->
                val identity = plan.eligible[id] ?: return@filterTo false
                next?.add(id, identity) == true
            }
            // Android includes EVERY application if no addAllowedApplication succeeded.
            if (added.isEmpty()) {
                if (!plan.keepWatching) {
                    current = FirewallState(skipped = plan.requested)
                    return@first true
                }
                tunnel?.close()
                tunnel = null
                installed = emptyMap()
                val waiting = FirewallState(Phase.Waiting, skipped = plan.requested)
                if (waiting != current) publish(waiting)
                current = waiting
                false
            } else {
                val previous = tunnel
                tunnel = checkNotNull(next).establish()
                previous?.close()
                installed = plan.eligible.filterKeys(added::contains)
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
