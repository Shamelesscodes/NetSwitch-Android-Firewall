package org.netswitch.app.vpn

import android.content.Context
import android.content.Intent
import android.net.VpnService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.netswitch.app.firewall.FirewallState
import org.netswitch.app.firewall.Phase

/** Main-thread commands and in-process observations. Never restored from disk. */
internal object FirewallRuntime {
    private val status = MutableStateFlow(FirewallState())
    val state = status.asStateFlow()
    val tileStartRequested = MutableStateFlow(false)
    var stopSession: (() -> Unit)? = null

    fun publish(value: FirewallState) {
        status.value = value
    }

    fun permissionRequired() = publish(FirewallState(Phase.PermissionRequired))
    fun error() = publish(FirewallState(Phase.Error))

    fun start(context: Context, reason: StartReason = StartReason.User) {
        if (status.value.phase !in setOf(Phase.Disabled, Phase.Interrupted, Phase.PermissionRequired, Phase.Error)) return
        try {
            if (VpnService.prepare(context) != null || (reason == StartReason.Boot && context.hasDefaultVpn())) {
                permissionRequired()
                return
            }
            publish(FirewallState(Phase.Starting))
            val action = if (reason == StartReason.Boot) FirewallService.RESTORE else FirewallService.START
            context.startForegroundService(Intent(context, FirewallService::class.java).setAction(action))
                ?: error()
        } catch (_: RuntimeException) {
            error()
        }
    }

    fun stop() { stopSession?.invoke() }
}
