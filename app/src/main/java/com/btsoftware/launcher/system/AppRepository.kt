package com.btsoftware.launcher.system

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Process
import com.btsoftware.launcher.data.AppInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors

class AppRepository(context: Context) {
    private val app = context.applicationContext
    private val launcherApps = app.getSystemService(LauncherApps::class.java)
    private val callbackExecutor = Executors.newSingleThreadExecutor()
    private val mutableApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = mutableApps.asStateFlow()
    private val callback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: android.os.UserHandle) = refresh()
        override fun onPackageRemoved(packageName: String, user: android.os.UserHandle) = refresh()
        override fun onPackageChanged(packageName: String, user: android.os.UserHandle) = refresh()
        override fun onPackagesAvailable(packageNames: Array<out String>, user: android.os.UserHandle, replacing: Boolean) = refresh()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: android.os.UserHandle, replacing: Boolean) = refresh()
    }
    init { launcherApps.registerCallback(callback, android.os.Handler(android.os.Looper.getMainLooper())); refresh() }
    @Synchronized fun refresh() {
        callbackExecutor.execute {
            val list = runCatching {
                launcherApps.getActivityList(null, Process.myUserHandle()).map { activity ->
                    AppInfo(activity.applicationInfo.packageName, activity.label?.toString().orEmpty(), activity.componentName.flattenToString())
                }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
            }.getOrDefault(emptyList())
            mutableApps.value = list
        }
    }
    fun launch(info: AppInfo) {
        runCatching { launcherApps.startMainActivity(android.content.ComponentName.unflattenFromString(info.componentName)!!, Process.myUserHandle(), null, null) }
    }
    fun close() { launcherApps.unregisterCallback(callback); callbackExecutor.shutdown() }
}
