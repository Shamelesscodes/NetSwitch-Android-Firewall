package org.netswitch.app.vpn

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged

internal fun Context.hasDefaultVpn(): Boolean {
    val manager = getSystemService(ConnectivityManager::class.java)
    return manager.getNetworkCapabilities(manager.activeNetwork)
        ?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
}

/** Reports VPN networks visible to this UID. Callers interpret this only while NetSwitch is idle. */
internal fun Context.visibleVpnNetworks() = callbackFlow {
    val manager = getSystemService(ConnectivityManager::class.java)
    val callback = object : ConnectivityManager.NetworkCallback() {
        private val networks = mutableSetOf<Network>()
        override fun onAvailable(network: Network) {
            networks.add(network)
            trySend(networks.isNotEmpty())
        }

        override fun onLost(network: Network) {
            networks.remove(network)
            trySend(networks.isNotEmpty())
        }
    }
    val request = NetworkRequest.Builder()
        .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
        .build()
    trySend(hasDefaultVpn())
    manager.registerNetworkCallback(request, callback)
    awaitClose { manager.unregisterNetworkCallback(callback) }
}.catch { emit(false) }.distinctUntilChanged()
