package com.btsoftware.launcher.system

import android.content.Context
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Exposes coarse call state only; phone numbers and call contents are never read. */
class BTCallMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(TelephonyManager::class.java)
    private val mutableState = MutableStateFlow(TelephonyManager.CALL_STATE_IDLE)
    val callState: StateFlow<Int> = mutableState.asStateFlow()
    private var listening = false

    @Suppress("DEPRECATION")
    private val listener = object : PhoneStateListener() {
        override fun onCallStateChanged(state: Int, phoneNumber: String?) { mutableState.value = state }
    }

    @Suppress("DEPRECATION")
    fun start() {
        if (listening || appContext.checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE) != android.content.pm.PackageManager.PERMISSION_GRANTED) return
        runCatching { manager.listen(listener, PhoneStateListener.LISTEN_CALL_STATE); listening = true }
    }

    @Suppress("DEPRECATION")
    fun stop() {
        if (!listening) return
        runCatching { manager.listen(listener, PhoneStateListener.LISTEN_NONE) }
        listening = false
        mutableState.value = TelephonyManager.CALL_STATE_IDLE
    }
}
