package org.netswitch.app.vpn

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.netswitch.app.scheduling.BoundaryReceiver

@Suppress("DEPRECATION")
class ComponentSecurityTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
    private val pm = app.packageManager

    @Test fun systemEntryPointsRequirePlatformPermissions() {
        val vpn = pm.getServiceInfo(ComponentName(app, FirewallService::class.java), PackageManager.GET_META_DATA)
        assertTrue(vpn.exported)
        assertEquals(Manifest.permission.BIND_VPN_SERVICE, vpn.permission)
        assertFalse(vpn.metaData.getBoolean("android.net.VpnService.SUPPORTS_ALWAYS_ON", true))
        val tile = pm.getServiceInfo(ComponentName(app, FirewallTile::class.java), 0)
        assertEquals(Manifest.permission.BIND_QUICK_SETTINGS_TILE, tile.permission)
        assertFalse(pm.getActivityInfo(ComponentName(app, TileStartActivity::class.java), 0).exported)
        for (type in listOf(BootReceiver::class.java, BoundaryReceiver::class.java)) {
            assertFalse(pm.getReceiverInfo(ComponentName(app, type), 0).exported)
        }
    }

    @Test fun startupDoesNotRequestDownloadableEmojiFonts() {
        val provider = checkNotNull(pm.resolveContentProvider(
            "${app.packageName}.androidx-startup", PackageManager.GET_META_DATA
        ))
        assertFalse(provider.exported)
        assertFalse(provider.metaData.containsKey("androidx.emoji2.text.EmojiCompatInitializer"))
    }

    @Test fun noInternetBroadVisibilityOrExactAlarmPermissions() {
        val permissions = pm.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        for (name in listOf("INTERNET", "QUERY_ALL_PACKAGES", "SCHEDULE_EXACT_ALARM",
            "USE_EXACT_ALARM", "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS")) {
            assertFalse("Unexpected permission $name", "android.permission.$name" in permissions)
        }
    }
}
