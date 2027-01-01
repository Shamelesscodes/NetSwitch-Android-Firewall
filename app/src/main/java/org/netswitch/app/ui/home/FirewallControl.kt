package org.netswitch.app.ui.home

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.netswitch.app.R
import org.netswitch.app.firewall.FirewallState
import org.netswitch.app.firewall.Phase
import org.netswitch.app.vpn.FirewallRuntime
import org.netswitch.app.vpn.description
import org.netswitch.app.vpn.visibleVpnNetworks
import org.netswitch.app.vpn.sessionEnabled

@Composable
internal fun rememberFirewallStart(): () -> Unit {
    val context = LocalContext.current
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        // Denial hides the drawer entry but Android still requires the foreground notification.
        FirewallRuntime.start(context)
    }
    fun start() {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            FirewallRuntime.start(context)
        }
    }
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) start() else FirewallRuntime.permissionRequired()
    }
    return {
        try {
            val request = VpnService.prepare(context)
            if (request == null) start() else {
                FirewallRuntime.permissionRequired()
                consent.launch(request)
            }
        } catch (_: RuntimeException) {
            FirewallRuntime.error()
        }
    }
}

@Composable
internal fun FirewallControl(status: FirewallState, network: String, hasBlocks: Boolean, ready: Boolean, start: () -> Unit) {
    val context = LocalContext.current
    val running = status.phase.sessionEnabled
    val idle = status.phase != Phase.Starting && status.phase != Phase.Stopping
    val message = if (status.phase == Phase.Disabled && ready && !hasBlocks) {
        stringResource(R.string.vpn_empty)
    } else status.description(context)
    val conflict = if (idle && !running) {
        val networks = remember(context) { context.applicationContext.visibleVpnNetworks() }
        val visible by networks.collectAsStateWithLifecycle(initialValue = false)
        visible
    } else false

    val palette = MaterialTheme.colorScheme
    val color by animateColorAsState(
        if (running) palette.primaryContainer else palette.surfaceContainerHigh,
        label = "Firewall state",
    )
    Surface(shape = MaterialTheme.shapes.extraLarge, color = color,
        contentColor = if (running) palette.onPrimaryContainer else palette.onSurface) {
        Column(Modifier.fillMaxWidth().animateContentSize().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val shield = if (status.phase == Phase.Active) R.drawable.ic_shield else R.drawable.ic_shield_outline
                Icon(painterResource(shield), null, Modifier.size(28.dp))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(stringResource(R.string.status), style = MaterialTheme.typography.labelLarge)
                    val active = status.phase == Phase.Active
                    Text(if (active) stringResource(R.string.active_status) else message,
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = if (active || status.phase == Phase.Disabled && status.skipped.isEmpty()) MaterialTheme.typography.headlineSmall
                            else MaterialTheme.typography.titleMedium)
                }
                Switch(
                    checked = running,
                    enabled = running || (ready && hasBlocks && idle),
                    onCheckedChange = { enable ->
                        if (enable) start() else FirewallRuntime.stop()
                    },
                    modifier = Modifier.semanticsLabel(stringResource(R.string.status)),
                )
            }
            if (status.phase == Phase.Disabled && ready && !hasBlocks) Text(stringResource(R.string.first_rule))
            if (conflict) Text(stringResource(R.string.vpn_conflict))
            if (status.phase == Phase.PermissionRequired) Text(stringResource(R.string.vpn_explanation))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(network, style = MaterialTheme.typography.labelLarge)
                Text(stringResource(R.string.blocked_now, status.routed.size), style = MaterialTheme.typography.labelLarge)
                if (status.skipped.isNotEmpty()) {
                    Text(stringResource(R.string.skipped_count, status.skipped.size), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
