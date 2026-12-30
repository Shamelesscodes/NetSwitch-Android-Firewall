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

    fun publish(value: FirewallState) {
        status.value = value
    }

    fun permissionRequired() = publish(FirewallState(Phase.PermissionRequired))
    fun error() = publish(FirewallState(Phase.Error))

    fun start(context: Context) {
        if (status.value.phase !in setOf(Phase.Disabled, Phase.PermissionRequired, Phase.Error)) return
        try {
            if (VpnService.prepare(context) != null) {
                permissionRequired()
                return
            }
            publish(FirewallState(Phase.Starting))
            context.startForegroundService(Intent(context, FirewallService::class.java).setAction(FirewallService.START))
                ?: error()
        } catch (_: RuntimeException) {
            error()
        }
    }

    fun stop(context: Context) {
        context.startService(Intent(context, FirewallService::class.java).setAction(FirewallService.STOP))
    }
}
