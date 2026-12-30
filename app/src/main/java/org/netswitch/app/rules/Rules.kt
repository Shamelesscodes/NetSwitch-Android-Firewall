package org.netswitch.app.rules

import kotlinx.coroutines.flow.Flow
import org.netswitch.app.network.DefaultTransport

enum class Access { Allowed, Partial, Blocked }

data class AppRule(val packageName: String, val wifi: Boolean, val mobile: Boolean) {
    fun isDeniedOn(transport: DefaultTransport) = when (transport) {
        DefaultTransport.Wifi -> !wifi
        DefaultTransport.Cellular -> !mobile
        DefaultTransport.Offline, DefaultTransport.Other -> !wifi && !mobile
    }

    val access: Access
        get() = when {
            wifi && mobile -> Access.Allowed
            !wifi && !mobile -> Access.Blocked
            else -> Access.Partial
        }
}

data class Rules(
    val wifiDenied: Set<String> = emptySet(),
    val mobileDenied: Set<String> = emptySet(),
) {
    val fullyBlocked: Set<String> get() = wifiDenied intersect mobileDenied
    val hasDenials: Boolean get() = wifiDenied.isNotEmpty() || mobileDenied.isNotEmpty()

    fun deniedOn(transport: DefaultTransport): Set<String> = when (transport) {
        DefaultTransport.Wifi -> wifiDenied
        DefaultTransport.Cellular -> mobileDenied
        DefaultTransport.Offline, DefaultTransport.Other -> fullyBlocked
    }

    operator fun get(id: String) = AppRule(id, id !in wifiDenied, id !in mobileDenied)

    fun change(ids: Set<String>, wifi: Boolean? = null, mobile: Boolean? = null): Rules {
        fun Set<String>.applyChoice(allow: Boolean?) = when (allow) {
            true -> this - ids
            false -> this + ids
            null -> this
        }
        return copy(wifiDenied = wifiDenied.applyChoice(wifi), mobileDenied = mobileDenied.applyChoice(mobile))
    }
}

interface RuleRepository {
    val rules: Flow<Rules>
    suspend fun update(transform: (Rules) -> Rules)
}
