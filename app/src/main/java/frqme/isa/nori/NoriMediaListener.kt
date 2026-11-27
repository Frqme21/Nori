package frqme.isa.nori

import android.service.notification.NotificationListenerService

/**
 * Notification listener used only as the binding component for querying
 * active MediaSessions. The user must enable notification access for live
 * media bars; Nori degrades to idle bars otherwise.
 */
class NoriMediaListener : NotificationListenerService()
