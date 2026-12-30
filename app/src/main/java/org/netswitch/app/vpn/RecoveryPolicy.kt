package org.netswitch.app.vpn

import org.netswitch.app.data.UserSettings

internal enum class StartReason { User, SystemRestart, Boot }

// These checks authorize an attempt. Actual protection is published by the tunnel owner.
internal fun UserSettings.shouldStart(reason: StartReason): Boolean = when (reason) {
    StartReason.User -> true
    StartReason.SystemRestart -> sessionRequested
    StartReason.Boot -> restoreOnBoot && sessionRequested
}
