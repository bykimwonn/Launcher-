package com.btsoftware.launcher

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import android.util.LruCache

class BTLauncherApplication : Application(), ComponentCallbacks2 {
    override fun onCreate() { super.onCreate(); registerComponentCallbacks(this) }
    override fun onTrimMemory(level: Int) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) IconMemoryCache.trim()
        if (level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE) IconMemoryCache.clear()
    }
    override fun onLowMemory() = IconMemoryCache.clear()
    override fun onConfigurationChanged(newConfig: Configuration) = Unit
}

object IconMemoryCache {
    private val cap = ((Runtime.getRuntime().maxMemory() / 1024).toInt() * 12 / 100).coerceAtLeast(256)
    private val cache = object : LruCache<String, android.graphics.Bitmap>(cap) {
        override fun sizeOf(key: String, value: android.graphics.Bitmap): Int = value.byteCount / 1024
    }
    @Synchronized fun get(key: String) = cache.get(key)
    @Synchronized fun put(key: String, value: android.graphics.Bitmap) { cache.put(key, value) }
    @Synchronized fun trim() { cache.trimToSize(cache.size() / 2) }
    @Synchronized fun clear() = cache.evictAll()
}
