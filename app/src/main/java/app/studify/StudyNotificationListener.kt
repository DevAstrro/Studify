package app.studify

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Dismisses notifications posted by apps selected for blocking while a
 * study session is active, including while the stopwatch is paused.
 *
 * Android does not allow dismissed notifications to be restored later.
 */
class StudyNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || !StudyPrefs.active(this)) return
        if (sbn.packageName in StudyPrefs.blocked(this)) {
            try {
                cancelNotification(sbn.key)
            } catch (_: SecurityException) {
                // Notification access may have been revoked by the user.
            }
        }
    }
}
