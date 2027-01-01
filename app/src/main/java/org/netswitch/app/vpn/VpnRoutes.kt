package org.netswitch.app.vpn

import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Process
import java.io.Closeable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.coroutines.CoroutineContext
import org.netswitch.app.data.PreferenceRules
import org.netswitch.app.discovery.AndroidAppCatalog
import org.netswitch.app.firewall.Identity
import org.netswitch.app.firewall.Plan
import org.netswitch.app.firewall.TunnelBuilder
import org.netswitch.app.network.DefaultNetworkMonitor
import org.netswitch.app.scheduling.policies

@Suppress("DEPRECATION")
private fun VpnService.identity(id: String): Identity? {
    if (id == packageName) return null
    return try {
        val info = packageManager.getPackageInfo(id, 0)
        val uid = info.applicationInfo?.uid ?: return null
        // Routing is per UID. Never silently include siblings or this process.
        if (uid == Process.myUid() || info.sharedUserId != null ||
            packageManager.getPackagesForUid(uid)?.singleOrNull() != id
        ) null else Identity(uid, info.lastUpdateTime)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}

internal fun VpnService.routePlans() = combine(
    combine(policies(PreferenceRules(this), wakeForBoundaries = true), DefaultNetworkMonitor.get(this).transport) { policy, transport ->
        policy.deniedOn(transport, enabled = true) to policy.canEnable
    }.distinctUntilChanged(),
    AndroidAppCatalog(this).packageChanges,
) { (ids, hasRules), _ ->
    val eligible = ids.mapNotNull { id -> identity(id)?.let { id to it } }.toMap()
    Plan(ids, eligible, keepWatching = hasRules)
}

internal class VpnRoutes(
    private val service: VpnService,
    private val context: CoroutineContext,
    private val failed: (DiscardTunnel) -> Unit,
) : TunnelBuilder {
    private val builder = service.Builder()
        .setSession("NetSwitch")
        .setMtu(1500)
        .setBlocking(false)
        .addAddress("192.0.2.1", 32)
        .addAddress("2001:db8::1", 128)
        .addDnsServer("192.0.2.2")
        .addDnsServer("2001:db8::2")
        .addRoute("0.0.0.0", 0)
        .addRoute("::", 0)

    private var additions = 0

    override fun add(id: String, identity: Identity): Boolean {
        context.ensureActive()
        if (service.identity(id) != identity) return false
        return try {
            builder.addAllowedApplication(id)
            additions++
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    override fun establish(): Closeable {
        check(additions > 0)
        context.ensureActive()
        val tun = builder.establish() ?: throw SecurityException("VPN permission lost")
        return DiscardTunnel.open(tun, failed)
    }
}
