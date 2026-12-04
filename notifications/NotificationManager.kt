
package notifications

class NotificationManager {

    private val notifications =
        mutableListOf<Notification>()

    fun addNotification(
        notification: Notification
    ): Boolean {

        if (notifications.any {
                it.id == notification.id
            }
        ) {
            return false
        }

        notifications.add(notification)
        return true
    }

    fun getNotifications(): List<Notification> {
        return notifications.toList()
    }

    fun getUnreadCount(): Int {
        return notifications.count {
            !it.isRead
        }
    }

    fun markAsRead(id: String) {
        notifications.find {
            it.id == id
        }?.isRead = true
    }
}
