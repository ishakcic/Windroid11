package com.pclauncher

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class Notif(val key: String, val pkg: String, val title: String, val text: String, val time: Long)

object Notifs {
    var items by mutableStateOf(listOf<Notif>())
    var svc: NotifService? = null
}

class NotifService : NotificationListenerService() {
    override fun onListenerConnected() { Notifs.svc = this; sync() }
    override fun onListenerDisconnected() { Notifs.svc = null }
    override fun onNotificationPosted(sbn: StatusBarNotification?) { sync() }
    override fun onNotificationRemoved(sbn: StatusBarNotification?) { sync() }
    private fun sync() {
        try {
            Notifs.items = activeNotifications.filter { !it.isOngoing && it.packageName != packageName }.map {
                val e = it.notification.extras
                Notif(it.key, it.packageName, e.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: "", e.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: "", it.postTime)
            }.sortedByDescending { it.time }
        } catch (_: Exception) {}
    }
}
