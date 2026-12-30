package org.netswitch.app.vpn

import android.content.Context
import org.netswitch.app.R
import org.netswitch.app.firewall.FirewallState
import org.netswitch.app.firewall.Phase

internal fun FirewallState.description(context: Context): String = when (phase) {
    Phase.Disabled -> context.getString(if (skipped.isEmpty()) R.string.vpn_disabled else R.string.vpn_missing)
    Phase.Interrupted -> context.getString(R.string.vpn_interrupted)
    Phase.PermissionRequired -> context.getString(R.string.vpn_permission)
    Phase.Starting -> context.getString(R.string.vpn_starting)
    Phase.Active -> context.getString(R.string.vpn_active, routed.size, skipped.size)
    Phase.Waiting -> context.getString(if (skipped.isEmpty()) R.string.vpn_waiting else R.string.vpn_waiting_skipped)
    Phase.Reconfiguring -> context.getString(R.string.vpn_changing)
    Phase.Stopping -> context.getString(R.string.vpn_stopping)
    Phase.Error -> context.getString(R.string.vpn_error)
}
