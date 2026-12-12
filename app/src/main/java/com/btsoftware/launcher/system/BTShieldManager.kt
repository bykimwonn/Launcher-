package com.btsoftware.launcher.system

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Immutable

@Immutable
data class ShieldApp(val packageName: String, val label: String, val protected: Boolean, val system: Boolean)

class BTShieldManager(private val context: Context) {
    @Suppress("DEPRECATION")
    fun installedApps(): List<ShieldApp> = context.packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
        .filter { it.packageName != context.packageName }
        .map { info ->
            val label = runCatching { context.packageManager.getApplicationLabel(info).toString() }.getOrDefault(info.packageName)
            ShieldApp(info.packageName, label, isProtected(info.packageName, label), (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0)
        }.sortedBy { it.label.lowercase() }

    fun isProtected(packageName: String, label: String): Boolean =
        packageName.startsWith("com.btsoftware", ignoreCase = true) || label.contains("BT", ignoreCase = true)

    /** Only ends selected, non-protected background processes; Android may defer or ignore this request. */
    fun stopSelected(packageNames: Set<String>): List<String> {
        val apps = installedApps().associateBy { it.packageName }
        val safe = packageNames.filter { name -> apps[name]?.let { !it.protected && !it.system } == true }
        val activity = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        safe.forEach { name -> runCatching { activity.killBackgroundProcesses(name) } }
        return safe
    }

    fun cacheBytes(): Long = runCatching { cacheDirectories().sumOf { root -> root.walkTopDown().filter { it.isFile }.sumOf { it.length() } } }.getOrDefault(0L)
    fun clearInternalCache(): Long {
        val before = cacheBytes()
        runCatching { cacheDirectories().forEach { root -> root.listFiles()?.forEach { it.deleteRecursively() } } }
        return (before - cacheBytes()).coerceAtLeast(0)
    }
    private fun cacheDirectories() = listOfNotNull(context.cacheDir, context.externalCacheDir)
}
