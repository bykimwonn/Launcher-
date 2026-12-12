package com.btsoftware.launcher.system

import android.content.Context
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.util.Xml
import androidx.core.graphics.drawable.toBitmap
import com.btsoftware.launcher.data.AppInfo
import org.xmlpull.v1.XmlPullParser
import java.util.concurrent.ConcurrentHashMap

/** Parses the common appfilter.xml format without depending on launcher icon-pack SDKs. */
class IconPackRepository(private val context: Context) {
    private val filters = ConcurrentHashMap<String, Map<String, String>>()
    private val resources = ConcurrentHashMap<String, android.content.res.Resources>()

    fun findInstalledPacks(): List<Pair<String, String>> {
        @Suppress("DEPRECATION")
        val installed = context.packageManager.getInstalledApplications(0)
        return installed.mapNotNull { info ->
            runCatching {
                val packContext = context.createPackageContext(info.packageName, Context.CONTEXT_IGNORE_SECURITY)
                val hasAssets = runCatching { packContext.assets.open("appfilter.xml").use { true } }.getOrDefault(false)
                val res = packContext.resources
                val hasXml = res.getIdentifier("appfilter", "xml", info.packageName) != 0
                if (hasAssets || hasXml) info.packageName to context.packageManager.getApplicationLabel(info).toString() else null
            }.getOrNull()
        }.distinctBy { it.first }.sortedBy { it.second.lowercase() }
    }

    @Suppress("DEPRECATION")
    fun iconBitmap(packPackage: String, app: AppInfo, sizePx: Int): Bitmap? {
        return runCatching {
            val drawableName = filters.getOrPut(packPackage) { parseFilter(packPackage) }[normalizeComponent(app.componentName)] ?: return null
            val packResources = resources.getOrPut(packPackage) { context.packageManager.getResourcesForApplication(packPackage) }
            val id = packResources.getIdentifier(drawableName, "drawable", packPackage)
                .takeIf { it != 0 } ?: packResources.getIdentifier(drawableName, "mipmap", packPackage).takeIf { it != 0 } ?: return null
            val drawable: Drawable = if (android.os.Build.VERSION.SDK_INT >= 21) packResources.getDrawable(id, null) else packResources.getDrawable(id)
            drawable.toBitmap(sizePx, sizePx)
        }.getOrNull()
    }

    private fun parseFilter(packageName: String): Map<String, String> = runCatching {
        val packContext = context.createPackageContext(packageName, Context.CONTEXT_IGNORE_SECURITY)
        val parser = runCatching { Xml.newPullParser().apply { setInput(packContext.assets.open("appfilter.xml"), "UTF-8") } }
            .getOrElse {
                val xmlId = packContext.resources.getIdentifier("appfilter", "xml", packageName)
                require(xmlId != 0)
                packContext.resources.getXml(xmlId)
            }
        val result = HashMap<String, String>()
        while (parser.eventType != XmlPullParser.END_DOCUMENT) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name.equals("item", true)) {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) result[normalizeComponent(component)] = drawable
            }
            parser.next()
        }
        result
    }.getOrDefault(emptyMap())

    private fun normalizeComponent(raw: String): String {
        val clean = raw.removePrefix("ComponentInfo{").removeSuffix("}")
        return ComponentName.unflattenFromString(clean)?.flattenToString() ?: clean
    }
}
