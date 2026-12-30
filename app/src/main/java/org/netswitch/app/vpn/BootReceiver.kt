package org.netswitch.app.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.netswitch.app.data.UserPreferences
import org.netswitch.app.firewall.Phase

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main.immediate).launch {
            try {
                val restore = withTimeoutOrNull(5000) {
                    UserPreferences(app).settings.first().shouldStart(StartReason.Boot)
                }
                if (restore == true) FirewallRuntime.start(app, StartReason.Boot)
            } catch (_: Exception) {
                if (FirewallRuntime.state.value.phase == Phase.Disabled) FirewallRuntime.error()
            } finally {
                pending.finish()
            }
        }
    }
}
