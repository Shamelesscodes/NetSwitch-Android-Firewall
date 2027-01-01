package org.netswitch.app.vpn

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.netswitch.app.MainActivity
import org.netswitch.app.R
import org.netswitch.app.firewall.FirewallState
import org.netswitch.app.firewall.Phase

class FirewallTile : TileService() {
    private var listening: Job? = null

    override fun onStartListening() {
        listening?.cancel()
        listening = CoroutineScope(Dispatchers.Main.immediate).launch {
            FirewallRuntime.state.collect(::render)
        }
    }

    override fun onTileAdded() { render(FirewallRuntime.state.value) }

    override fun onStopListening() {
        listening?.cancel()
        listening = null
    }

    override fun onDestroy() {
        listening?.cancel()
        super.onDestroy()
    }

    private fun render(state: FirewallState) {
        val tile = qsTile ?: return
        tile.state = when {
            state.phase.sessionEnabled -> Tile.STATE_ACTIVE
            state.phase == Phase.Starting || state.phase == Phase.Stopping -> Tile.STATE_UNAVAILABLE
            else -> Tile.STATE_INACTIVE
        }
        val label = getString(when (state.phase) {
            Phase.Active -> R.string.tile_blocking
            Phase.Waiting -> R.string.tile_waiting
            Phase.Reconfiguring -> R.string.vpn_changing
            Phase.Starting -> R.string.vpn_starting
            Phase.Stopping -> R.string.vpn_stopping
            Phase.PermissionRequired -> R.string.tile_permission
            Phase.Error, Phase.Interrupted, Phase.Disabled -> R.string.vpn_disabled
        })
        if (Build.VERSION.SDK_INT >= 29) tile.subtitle = label
        else tile.label = getString(R.string.tile_legacy_label, label)
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        if (isLocked) unlockAndRun { toggle() } else toggle()
    }

    private fun toggle() {
        val phase = FirewallRuntime.state.value.phase
        if (phase.sessionEnabled) FirewallRuntime.stop()
        else if (phase != Phase.Starting && phase != Phase.Stopping) openStartActivity()
    }

    // The PendingIntent overload is unavailable before Android 14.
    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun openStartActivity() {
        val intent = Intent(this, TileStartActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 2, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            startActivityAndCollapse(intent)
        }
    }
}

/** A private launch target ensures only a system-delivered tile click can request a start. */
class TileStartActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirewallRuntime.tileStartRequested.value = true
        startActivity(Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }
}

internal val Phase.sessionEnabled: Boolean
    get() = this == Phase.Active || this == Phase.Waiting || this == Phase.Reconfiguring
