package org.netswitch.app.network

enum class DefaultTransport { Wifi, Cellular, Offline, Other }

internal fun classifyTransport(
    hasDefault: Boolean,
    physical: Boolean,
    wifi: Boolean,
    cellular: Boolean,
): DefaultTransport = when {
    !hasDefault -> DefaultTransport.Offline
    !physical -> DefaultTransport.Other
    wifi && !cellular -> DefaultTransport.Wifi
    cellular && !wifi -> DefaultTransport.Cellular
    else -> DefaultTransport.Other
}
