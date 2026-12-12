package com.btsoftware.launcher.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraManager
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/** Optional compact utility rail over other apps; starts only after explicit overlay permission. */
class EdgeOverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var trigger: View? = null
    private var rail: View? = null
    private var torchOn = false
    private val density get() = resources.displayMetrics.density

    override fun onCreate() { super.onCreate(); windowManager = getSystemService(WindowManager::class.java) }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY }
        addTrigger(); return START_STICKY
    }

    private fun addTrigger() {
        if (trigger != null) return
        val pill = View(this).apply { background = rounded(Color.argb(160, 116, 108, 255), 8f) }
        val params = WindowManager.LayoutParams(dp(5), dp(112), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL; x = 0; y = 0 }
        var downX = 0f
        pill.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { downX = event.rawX; true }
                MotionEvent.ACTION_UP -> { if (downX - event.rawX > dp(20)) showRail(); true }
                else -> true
            }
        }
        trigger = pill
        runCatching { windowManager.addView(pill, params) }.onFailure { trigger = null; stopSelf() }
    }

    private fun showRail() {
        if (rail != null) return
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.argb(238, 25, 26, 34), 28f)
            setPadding(dp(12), dp(16), dp(12), dp(16))
        }
        addAction(container, "✦  Assistant") { runCatching { startActivity(Intent(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
        addAction(container, "⌁  Internet") { runCatching { startActivity(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
        addAction(container, if (torchOn) "◉  Torch off" else "◉  Torch on") { toggleTorch() }
        addAction(container, "▣  Lock screen") { BTLauncherAccessibilityService.active?.lockScreen() }
        addAction(container, "×  Close") { closeRail() }
        val params = WindowManager.LayoutParams(dp(212), WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL; x = dp(10); y = 0 }
        rail = container
        runCatching { windowManager.addView(container, params) }.onFailure { rail = null }
    }

    private fun addAction(parent: LinearLayout, text: String, click: () -> Unit) {
        val view = TextView(this).apply {
            this.text = text; setTextColor(Color.WHITE); textSize = 15f; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER_VERTICAL; setPadding(dp(12), dp(12), dp(12), dp(12))
            setOnClickListener { click() }
        }
        parent.addView(view, LinearLayout.LayoutParams(-1, dp(48)))
    }

    private fun toggleTorch() {
        if (checkSelfPermission(android.Manifest.permission.CAMERA) != android.content.pm.PackageManager.PERMISSION_GRANTED) return
        runCatching {
            val manager = getSystemService(CameraManager::class.java)
            val id = manager.cameraIdList.firstOrNull { manager.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } ?: return
            manager.setTorchMode(id, !torchOn); torchOn = !torchOn
        }
    }

    private fun closeRail() { rail?.let { runCatching { windowManager.removeView(it) } }; rail = null }
    private fun rounded(color: Int, radiusDp: Float) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radiusDp).toFloat() }
    private fun dp(value: Number) = (value.toFloat() * density).toInt().coerceAtLeast(1)
    override fun onDestroy() { closeRail(); trigger?.let { runCatching { windowManager.removeView(it) } }; trigger = null; super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        fun start(context: Context) { runCatching { context.startService(Intent(context, EdgeOverlayService::class.java)) } }
        fun stop(context: Context) { runCatching { context.stopService(Intent(context, EdgeOverlayService::class.java)) } }
    }
}
