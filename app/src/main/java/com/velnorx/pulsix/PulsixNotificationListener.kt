package com.velnorx.pulsix

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class PulsixNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        liveInstance = this
        syncActiveNotifications()
    }

    override fun onListenerDisconnected() {
        liveInstance = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName || sbn.isOngoing) return
        store(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        AppPrefs.removeNotice(this, sbn.key)
        OverlayService.refreshOverlay()
    }

    private fun syncActiveNotifications() {
        val active = try { activeNotifications?.toList().orEmpty() } catch (_: Exception) { emptyList() }
        AppPrefs.replaceNotices(this, active.filter { it.packageName != packageName && !it.isOngoing }.map(::toNotice))
        OverlayService.refreshOverlay()
    }

    private fun store(sbn: StatusBarNotification) {
        AppPrefs.upsertNotice(this, toNotice(sbn))
        OverlayService.refreshOverlay()
    }

    private fun toNotice(sbn: StatusBarNotification): AppPrefs.Notice {
        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?.takeIf { it.isNotBlank() } ?: appLabel(sbn.packageName)
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT))?.toString().orEmpty()
        val reply = sbn.notification.actions.orEmpty().any { action -> action.remoteInputs.orEmpty().any { it.allowFreeFormInput } }
        return AppPrefs.Notice(sbn.key, title.take(100), text.take(240), sbn.packageName, sbn.postTime, reply)
    }

    private fun appLabel(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) { pkg.substringAfterLast('.') }

    companion object {
        @Volatile private var liveInstance: PulsixNotificationListener? = null

        fun hasAccess(context: android.content.Context): Boolean {
            val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
            return enabled.contains(context.packageName)
        }

        fun open(key: String) {
            val service = liveInstance ?: return
            val sbn = service.findNotification(key) ?: return
            try {
                sbn.notification.contentIntent?.send()
                if ((sbn.notification.flags and Notification.FLAG_AUTO_CANCEL) != 0) service.cancelNotification(key)
            } catch (_: PendingIntent.CanceledException) { }
            catch (_: SecurityException) { }
        }

        fun dismiss(key: String) {
            val service = liveInstance ?: return
            try { service.cancelNotification(key) } catch (_: Exception) { }
        }

        fun reply(key: String, message: String): Boolean {
            val service = liveInstance ?: return false
            val sbn = service.findNotification(key) ?: return false
            val actions = sbn.notification.actions ?: return false
            for (action in actions) {
                val inputs = action.remoteInputs ?: continue
                if (inputs.isEmpty()) continue
                val input = inputs.firstOrNull { it.allowFreeFormInput } ?: continue
                val intent = Intent()
                val results = Bundle()
                // Only offer typed replies when the notification explicitly supports them.
                results.putCharSequence(input.resultKey, message)
                RemoteInput.addResultsToIntent(inputs, intent, results)
                return try {
                    action.actionIntent.send(service, 0, intent)
                    true
                } catch (_: Exception) { false }
            }
            return false
        }

        private fun PulsixNotificationListener.findNotification(key: String): StatusBarNotification? =
            try { activeNotifications?.firstOrNull { it.key == key } } catch (_: Exception) { null }
    }
}
