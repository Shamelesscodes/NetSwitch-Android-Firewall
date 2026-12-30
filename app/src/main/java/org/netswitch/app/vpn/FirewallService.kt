package org.netswitch.app.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Handler
import android.os.Looper
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.netswitch.app.MainActivity
import org.netswitch.app.R
import org.netswitch.app.firewall.FirewallState
import org.netswitch.app.firewall.Phase
import org.netswitch.app.firewall.runFirewall

class FirewallService : VpnService() {
    private val main = Handler(Looper.getMainLooper())
    private val generation = AtomicLong()
    private var worker: Job? = null
    private var terminal: Phase? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            STOP -> shutdown(Phase.Disabled)
            START -> if (worker == null && terminal == null) start()
            else -> if (worker == null) stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private fun start() {
        try {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, getString(R.string.status), NotificationManager.IMPORTANCE_LOW)
            )
            show(FirewallState(Phase.Starting))
        } catch (_: RuntimeException) {
            FirewallRuntime.error()
            stopSelf()
            return
        }
        worker = CoroutineScope(Dispatchers.Main.immediate).launch(start = CoroutineStart.UNDISPATCHED) {
            val result = try {
                withContext(Dispatchers.IO) {
                    if (prepare(this@FirewallService) != null) throw SecurityException()
                    runFirewall(
                        plans = routePlans(),
                        builder = {
                            val version = generation.incrementAndGet()
                            VpnRoutes(this@FirewallService, coroutineContext) {
                                main.post {
                                    if (version == generation.get()) shutdown(Phase.Error)
                                }
                            }
                        },
                        publish = { state -> withContext(Dispatchers.Main.immediate) { show(state) } },
                        stopping = {
                            withContext(NonCancellable + Dispatchers.Main.immediate) {
                                FirewallRuntime.publish(FirewallState(Phase.Stopping))
                            }
                        },
                    )
                }
            } catch (_: CancellationException) {
                FirewallState(terminal ?: Phase.Disabled)
            } catch (_: SecurityException) {
                FirewallState(Phase.PermissionRequired)
            } catch (_: Exception) {
                FirewallState(Phase.Error)
            }
            generation.incrementAndGet()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            FirewallRuntime.publish(terminal?.let { FirewallState(it) } ?: result)
        }
    }

    private fun show(state: FirewallState) {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), flags)
        val stop = PendingIntent.getService(this, 1, Intent(this, FirewallService::class.java).setAction(STOP), flags)
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_switch_mono)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(state.description(this))
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_SERVICE)
            .addAction(Notification.Action.Builder(null, getString(R.string.stop), stop).build())
            .build()
        startForeground(NOTIFICATION, notification)
        FirewallRuntime.publish(state)
    }

    private fun shutdown(reason: Phase) {
        if (terminal != null) return
        terminal = reason
        val task = worker
        if (task == null) {
            FirewallRuntime.publish(FirewallState(reason))
            stopSelf()
        } else if (!task.isCompleted) {
            FirewallRuntime.publish(FirewallState(Phase.Stopping))
            task.cancel()
        }
    }

    override fun onRevoke() {
        main.post { shutdown(Phase.PermissionRequired) }
    }

    override fun onDestroy() {
        if (worker?.isActive == true) shutdown(Phase.Disabled)
        super.onDestroy()
    }

    companion object {
        internal const val START = "org.netswitch.app.START"
        internal const val STOP = "org.netswitch.app.STOP"
        private const val CHANNEL = "firewall"
        private const val NOTIFICATION = 1
    }
}
