package org.netswitch.app.rules

import kotlinx.coroutines.flow.Flow

enum class Access { Allowed, Partial, Blocked }

data class AppRule(val packageName: String, val wifi: Boolean, val mobile: Boolean) {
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
