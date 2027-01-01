package org.netswitch.app.scheduling

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import org.netswitch.app.data.AutomationStore
import org.netswitch.app.rules.RuleRepository

class BoundaryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION) alarmTick.update { it + 1 }
    }

    internal companion object {
        const val ACTION = "org.netswitch.app.POLICY_BOUNDARY"
        val alarmTick = MutableStateFlow(0L)
    }
}

private fun Context.clockChanges() = callbackFlow {
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            trySend(Unit)
        }
    }
    val filter = IntentFilter().apply {
        addAction(Intent.ACTION_TIME_CHANGED)
        addAction(Intent.ACTION_TIMEZONE_CHANGED)
    }
    ContextCompat.registerReceiver(this@clockChanges, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    trySend(Unit)
    awaitClose { unregisterReceiver(receiver) }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal fun Context.policies(manual: RuleRepository, wakeForBoundaries: Boolean = false) = flow {
    val store = AutomationStore(this@policies)
    val alarm = if (wakeForBoundaries) PolicyAlarm(this@policies) else null
    try {
        emitAll(combine(
            manual.rules, store.data, clockChanges(), BoundaryReceiver.alarmTick,
        ) { rules, automation, _, _ -> rules to automation }
            .flatMapLatest { (rules, automation) ->
                flow {
                    while (true) {
                        val now = Instant.now()
                        val zone = ZoneId.systemDefault()
                        val boundary = automation.nextBoundary(now, zone)
                        alarm?.schedule(boundary)
                        emit(automation.evaluate(rules, now, zone))
                        // Retire observed expiries so rolling the clock back cannot revive an allow.
                        if (automation.temporary.values.any { it.expiresAt <= now }) {
                            try {
                                store.pruneExpired(now)
                            } catch (_: IOException) {
                                // Cleanup is best effort. Preserve the newly evaluated routing policy.
                            }
                        }
                        if (boundary == null) awaitCancellation()
                        delay(Duration.between(Instant.now(), boundary).toMillis().coerceAtLeast(1))
                    }
                }
            }.distinctUntilChanged())
    } finally {
        alarm?.schedule(null)
    }
}

private class PolicyAlarm(context: Context) {
    private val manager = context.getSystemService(AlarmManager::class.java)
    private val pending = PendingIntent.getBroadcast(
        context, 0, Intent(context, BoundaryReceiver::class.java).setAction(BoundaryReceiver.ACTION),
        PendingIntent.FLAG_IMMUTABLE,
    )
    private var scheduled: Instant? = null

    fun schedule(boundary: Instant?) {
        if (boundary == scheduled) return
        if (boundary == null) manager.cancel(pending)
        else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, boundary.toEpochMilli(), pending)
        scheduled = boundary
    }
}
