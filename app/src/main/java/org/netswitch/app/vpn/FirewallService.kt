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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.netswitch.app.MainActivity
import org.netswitch.app.R
import org.netswitch.app.data.UserPreferences
import org.netswitch.app.firewall.FirewallState
import org.netswitch.app.firewall.Phase
import org.netswitch.app.firewall.runFirewall

class FirewallService : VpnService() {
    private val main = Handler(Looper.getMainLooper())
    private val generation = AtomicLong()
    private var worker: Job? = null
    private var terminal: Phase? = null
    private var destroyed = false
    private val stopAction: () -> Unit = { shutdown(Phase.Disabled) }
    private val preferences by lazy { UserPreferences(this) }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) {
            shutdown(Phase.Disabled)
            return START_NOT_STICKY
        }
        val reason = when {
            intent == null -> StartReason.SystemRestart
            intent.action == START -> StartReason.User
            intent.action == RESTORE -> StartReason.Boot
            else -> {
                if (worker == null) stopSelf(startId)
                return START_NOT_STICKY
            }
        }
        if (worker == null && terminal == null) start(reason)
        return START_STICKY
    }

    private fun start(reason: StartReason) {
        try {
            if (prepare(this) != null) {
                shutdown(Phase.PermissionRequired)
                return
            }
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
        FirewallRuntime.stopSession = stopAction
        worker = CoroutineScope(Dispatchers.Main.immediate).launch(start = CoroutineStart.UNDISPATCHED) {
            var attempted = false
            val result = try {
                withContext(Dispatchers.IO) {
                    if (!preferences.settings.first().shouldStart(reason)) {
                        return@withContext FirewallState()
                    }
                    attempted = true
                    if (reason != StartReason.User && hasDefaultVpn()) {
                        return@withContext FirewallState(Phase.PermissionRequired)
                    }
                    if (prepare(this@FirewallService) != null) throw SecurityException()
                    if (reason == StartReason.User) preferences.setSessionRequested(true)
                    runSession()
                }
            } catch (_: CancellationException) {
                FirewallState(terminal ?: Phase.Disabled)
            } catch (_: SecurityException) {
                FirewallState(Phase.PermissionRequired)
            } catch (_: Exception) {
                FirewallState(Phase.Error)
            }
            if (destroyed) return@launch
            generation.incrementAndGet()
            // Clear restart intent on a normal stop, revocation or a failed attempt.
            // Close the tunnel before saving so disk errors cannot keep it running.
            val saved = withContext(NonCancellable) {
                runCatching {
                    if (attempted || terminal != null) preferences.setSessionRequested(false)
                }.isSuccess
            }
            if (destroyed) return@launch
            val completion = terminal?.let { FirewallState(it) } ?: result
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            if (FirewallRuntime.stopSession === stopAction) FirewallRuntime.stopSession = null
            FirewallRuntime.publish(if (saved) completion else FirewallState(Phase.Error))
        }
    }

    private suspend fun runSession(): FirewallState = coroutineScope {
        val conflictWatch = launch {
            visibleVpnNetworks().filter { it }.collect {
                if (prepare(this@FirewallService) != null) {
                    withContext(Dispatchers.Main.immediate) {
                        if (!destroyed) shutdown(Phase.PermissionRequired)
                    }
                }
            }
        }
        try {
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
                publish = { state ->
                    withContext(Dispatchers.Main.immediate) {
                        if (!destroyed && terminal == null) {
                            if (state.phase == Phase.Waiting) generation.incrementAndGet()
                            show(state)
                        }
                    }
                },
                stopping = {
                    withContext(NonCancellable + Dispatchers.Main.immediate) {
                        if (!destroyed) FirewallRuntime.publish(FirewallState(Phase.Stopping))
                    }
                },
            )
        } finally {
            conflictWatch.cancel()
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
        if (destroyed || terminal != null) return
        terminal = reason
        val task = worker
        if (task == null) {
            // A queued Stop can be delivered after Android recreated the service.
            worker = CoroutineScope(Dispatchers.Main.immediate).launch {
                val saved = runCatching { preferences.setSessionRequested(false) }.isSuccess
                if (!destroyed) {
                    FirewallRuntime.publish(FirewallState(if (saved) reason else Phase.Error))
                    stopSelf()
                }
            }
        } else if (!task.isCompleted) {
            FirewallRuntime.publish(FirewallState(Phase.Stopping))
            task.cancel()
        }
    }

    override fun onRevoke() {
        main.post { shutdown(Phase.PermissionRequired) }
    }

    override fun onDestroy() {
        destroyed = true
        generation.incrementAndGet()
        if (FirewallRuntime.stopSession === stopAction) {
            FirewallRuntime.stopSession = null
            FirewallRuntime.publish(FirewallState(terminal ?: Phase.Interrupted))
        }
        worker?.cancel()
        super.onDestroy()
    }

    companion object {
        internal const val START = "org.netswitch.app.START"
        internal const val RESTORE = "org.netswitch.app.RESTORE"
        internal const val STOP = "org.netswitch.app.STOP"
        private const val CHANNEL = "firewall"
        private const val NOTIFICATION = 1
    }
}
