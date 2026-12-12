package com.btsoftware.launcher.system

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.btsoftware.launcher.data.NetworkTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NetworkMonitor(context: Context) {
    private val manager = context.applicationContext.getSystemService(ConnectivityManager::class.java)
    private val state = MutableStateFlow(NetworkTelemetry())
    val network: StateFlow<NetworkTelemetry> = state.asStateFlow()
    private var listening = false
    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) { publish(manager.getNetworkCapabilities(network)) }
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) { publish(networkCapabilities) }
        override fun onLost(network: Network) { publish(manager.activeNetwork?.let(manager::getNetworkCapabilities)) }
    }
    fun start() {
        if (listening) return
        listening = true
        state.value = readCurrent()
        runCatching { manager.registerDefaultNetworkCallback(callback) }
    }
    fun stop() {
        if (!listening) return
        listening = false
        runCatching { manager.unregisterNetworkCallback(callback) }
    }
    private fun readCurrent() = publish(manager.activeNetwork?.let(manager::getNetworkCapabilities))
    private fun publish(capabilities: NetworkCapabilities?): NetworkTelemetry {
        val value = NetworkTelemetry(
            wifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
            cellular = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true,
            internet = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        )
        state.value = value
        return value
    }
}
