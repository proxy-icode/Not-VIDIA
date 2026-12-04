package notifications

import java.time.LocalDateTime

enum class NotificationType {
    LECTURE_REMINDER,
    ROOM_CHANGE,
    ASSIGNMENT_DEADLINE
}

data class Notification(
    val id: String,
    val type: NotificationType,
    val title: String,
    val message: String,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    var isRead: Boolean = false
)
