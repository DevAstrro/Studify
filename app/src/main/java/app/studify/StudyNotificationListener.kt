package app.studify

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class StudyNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || !StudyPrefs.active(this)) return
        if (sbn.packageName in StudyPrefs.blocked(this)) {
            try { cancelNotification(sbn.key) } catch (_: Exception) { }
        }
    }
}
