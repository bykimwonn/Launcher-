package com.btsoftware.launcher.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class BTNotificationService : NotificationListenerService() {
    override fun onListenerConnected() { super.onListenerConnected(); publish(activeNotifications?.size ?: 0) }
    override fun onNotificationPosted(sbn: StatusBarNotification?) { publish(activeNotifications?.size ?: 0) }
    override fun onNotificationRemoved(sbn: StatusBarNotification?) { publish(activeNotifications?.size ?: 0) }
    private fun publish(value: Int) { mutableUnreadCount.value = value }
    companion object {
        private val mutableUnreadCount = MutableStateFlow(0)
        val unreadCount = mutableUnreadCount.asStateFlow()
    }
}
