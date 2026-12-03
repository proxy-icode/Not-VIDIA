package notifications

fun main() {

    val manager = NotificationManager()

    val notification = Notification(
        id = "lecture-1",
        type = NotificationType.LECTURE_REMINDER,
        title = "Lecture reminder",
        message = "Software Engineering starts in 10 minutes."
    )

    println("First attempt:")
    println(manager.addNotification(notification))

    println("Duplicate attempt:")
    println(manager.addNotification(notification))

    println("Total notifications:")
    println(manager.getNotifications().size)

    println("Unread notifications:")
    println(manager.getUnreadCount())

    manager.markAsRead("lecture-1")

    println("Unread after marking as read:")
    println(manager.getUnreadCount())
}