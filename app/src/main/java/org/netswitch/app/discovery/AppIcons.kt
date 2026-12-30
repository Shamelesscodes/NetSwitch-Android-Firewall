package org.netswitch.app.discovery

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppIcons(context: Context) {
    private val pm = context.applicationContext.packageManager
    private val pixels = (40 * context.resources.displayMetrics.density).toInt().coerceIn(1, 160)
    private val workers = Dispatchers.IO.limitedParallelism(3)
    private val cache = object : LruCache<String, Bitmap>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    suspend fun load(app: InstalledApp): Bitmap? {
        val key = "${app.revision}:${app.packageName}"
        cache.get(key)?.let { return it }
        return withContext(workers) {
            try {
                pm.getApplicationIcon(app.packageName).toBitmap(pixels, pixels).also { cache.put(key, it) }
            } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
                null
            } catch (_: RuntimeException) {
                null
            }
        }
    }
}
