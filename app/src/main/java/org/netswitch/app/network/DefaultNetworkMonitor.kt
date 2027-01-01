package org.netswitch.app.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn

internal class DefaultNetworkMonitor private constructor(context: Context) {
    private val manager = context.getSystemService(ConnectivityManager::class.java)

    val transport = callbackFlow {
        val handler = Handler(Looper.getMainLooper())
        val refresh = Runnable {
            val network: Network?
            val capabilities: NetworkCapabilities?
            try {
                network = manager.activeNetwork
                capabilities = network?.let(manager::getNetworkCapabilities)
            } catch (_: RuntimeException) {
                // Later callbacks run outside the flow's catch block.
                trySend(DefaultTransport.Other)
                return@Runnable
            }
            trySend(classifyTransport(
                hasDefault = network != null,
                physical = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN) == true &&
                    !capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
                wifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
                cellular = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true,
            ))
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            private fun refreshDefault() {
                // A queued event can describe a superseded network or even our own VPN.
                // Read the current per-UID default after the callback returns.
                handler.removeCallbacks(refresh)
                handler.post(refresh)
            }
            override fun onAvailable(network: Network) = refreshDefault()
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) = refreshDefault()
            override fun onLost(network: Network) = refreshDefault()
        }
        manager.registerDefaultNetworkCallback(callback, handler)
        try {
            refresh.run()
            awaitClose()
        } finally {
            manager.unregisterNetworkCallback(callback)
            handler.removeCallbacks(refresh)
        }
    }.catch { emit(DefaultTransport.Other) }.stateIn(
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
        SharingStarted.WhileSubscribed(replayExpirationMillis = 0),
        DefaultTransport.Other,
    )

    companion object {
        @Volatile private var instance: DefaultNetworkMonitor? = null

        fun get(context: Context): DefaultNetworkMonitor = instance ?: synchronized(this) {
            instance ?: DefaultNetworkMonitor(context.applicationContext).also { instance = it }
        }
    }
}
