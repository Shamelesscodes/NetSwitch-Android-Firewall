package org.netswitch.app.ui.home

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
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

@Composable
internal fun FirewallControl(status: FirewallState, hasBlocks: Boolean, ready: Boolean) {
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
    val running = status.phase == Phase.Active || status.phase == Phase.Reconfiguring || status.phase == Phase.Waiting
    val idle = status.phase != Phase.Starting && status.phase != Phase.Stopping
    val message = if (status.phase == Phase.Disabled && ready && !hasBlocks) {
        stringResource(R.string.vpn_empty)
    } else status.description(context)
    val conflict = if (idle && !running) {
        val networks = remember(context) { context.applicationContext.visibleVpnNetworks() }
        val visible by networks.collectAsStateWithLifecycle(initialValue = false)
        visible
    } else false

    ListItem(
        headlineContent = { Text(stringResource(R.string.status)) },
        supportingContent = {
            Text(message)
            if (conflict) Text(stringResource(R.string.vpn_conflict))
        },
        trailingContent = {
            Switch(
                checked = running,
                enabled = running || (ready && hasBlocks && idle),
                onCheckedChange = { enable ->
                    if (!enable) {
                        FirewallRuntime.stop()
                    } else {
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
                },
                modifier = Modifier.semanticsLabel(stringResource(R.string.status)),
            )
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    )
}
