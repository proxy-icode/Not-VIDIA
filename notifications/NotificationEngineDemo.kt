package notifications
import java.time.LocalDateTime

fun main() {

    val engine = NotificationEngine()
    val now = LocalDateTime.now()

    val lecture = Lecture(
        id = 1,
        moduleName = "Software Engineering",
        room = "2.04",
        startTime = now.plusMinutes(10)
    )

    val assignment = Assignment(
        id = 1,
        moduleName = "Software Engineering",
        title = "Portfolio 3",
        dueDate = now.plusHours(18)
    )

    // Check upcoming lecture
    engine.checkLecture(lecture, now)

    // Check the same lecture again
    engine.checkLecture(lecture, now)

    // Simulate an administrator changing room
    val updatedLecture = lecture.copy(room = "3.12")

    engine.checkRoomChange(lecture, updatedLecture)

    // Check upcoming assignment deadline
    engine.checkAssignment(assignment, now)

    // Display all notifications
    println("=== NOTIFICATION CENTER ===")

    for (notification in engine.getNotifications()) {

        println()
        println(notification.title)
        println(notification.message)
        println("Read: ${notification.isRead}")
    }

    println()
    println("Total: ${engine.getNotifications().size}")
    println("Unread: ${engine.getUnreadCount()}")
}