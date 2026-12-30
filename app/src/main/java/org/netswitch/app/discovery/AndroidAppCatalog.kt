package org.netswitch.app.discovery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class AndroidAppCatalog(context: Context) : AppCatalog {
    private val app = context.applicationContext
    private val pm = app.packageManager

    val packageChanges = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(app, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        trySend(Unit)
        awaitClose { app.unregisterReceiver(receiver) }
    }.conflate()

    override val apps = packageChanges.map { scan() }.flowOn(Dispatchers.IO)

    // Deliberately accept the launcher query plus automatically visible packages.
    // Scanning must not require broad inventory access or assume completeness.
    @android.annotation.SuppressLint("QueryPermissionsNeeded")
    @Suppress("DEPRECATION")
    private fun scan(): List<InstalledApp> {
        val visible = if (Build.VERSION.SDK_INT >= 33) {
            pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
        } else {
            pm.getInstalledApplications(0)
        }
        val counts = visible.groupingBy { it.uid }.eachCount()
        val revision = SystemClock.elapsedRealtimeNanos()
        val flags = ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP
        return visible.filter { it.packageName != app.packageName }.map { info ->
            val label = try {
                info.loadLabel(pm).toString().trim().ifBlank { info.packageName }
            } catch (_: RuntimeException) {
                info.packageName
            }
            InstalledApp(info.packageName, label, info.flags and flags != 0, counts.getValue(info.uid) > 1, revision)
        }.alphabetical()
    }
}
