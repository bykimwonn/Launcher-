package com.btsoftware.launcher.system

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Bundle

/** Host-side lifecycle and id persistence for user-selected Android RemoteViews widgets. */
class BTAppWidgetHost(context: Context) : AppWidgetHost(context.applicationContext, HOST_ID) {
    private val appContext = context.applicationContext
    private val manager = AppWidgetManager.getInstance(appContext)
    private val prefs = appContext.getSharedPreferences("bt_widget_host", Context.MODE_PRIVATE)

    fun savedWidgetIds(): List<Int> = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }
    fun allocateWidgetId(): Int = allocateAppWidgetId()
    fun appWidgetInfo(id: Int) = manager.getAppWidgetInfo(id)
    fun bindWidgetIfAllowed(id: Int, provider: android.content.ComponentName, options: Bundle = Bundle()): Boolean =
        manager.bindAppWidgetIdIfAllowed(id, provider, options)

    fun savedHeightDp(id: Int): Int = prefs.getInt("height_$id", 220).coerceIn(120, 500)
    fun saveHeightDp(id: Int, heightDp: Int) {
        val height = heightDp.coerceIn(120, 500)
        prefs.edit().putInt("height_$id", height).apply()
        runCatching { manager.updateAppWidgetOptions(id, Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, height)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, height)
        }) }
    }

    fun persistWidget(id: Int) {
        val ids = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().toMutableSet().apply { add(id.toString()) }
        prefs.edit().putStringSet(KEY_IDS, ids).apply()
    }

    fun deleteWidget(id: Int) {
        runCatching { deleteAppWidgetId(id) }
        val ids = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().toMutableSet().apply { remove(id.toString()) }
        prefs.edit().putStringSet(KEY_IDS, ids).remove("height_$id").apply()
    }

    fun createWidgetView(id: Int): AppWidgetHostView? {
        val info = manager.getAppWidgetInfo(id) ?: return null
        return createView(appContext, id, info).apply { setAppWidget(id, info) }
    }

    companion object { private const val HOST_ID = 0x42544C; private const val KEY_IDS = "widget_ids" }
}
