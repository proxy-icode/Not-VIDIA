package notifications
import java.time.LocalDateTime

fun main() {
    val oldLecture = Lecture(
        id = 1,
        moduleName = "Software Engineering",
        room = "2.04",
        startTime = LocalDateTime.of(
            2026, 12, 4, 10, 0
        )
    )

    val service = NotificationService()

    println("Administrator: Update lecture room")
    println("Current room: ${oldLecture.room}")

    print("Enter new room: ")
    val newRoom = readln().trim()

    if (newRoom.isBlank()) {
        println("Invalid room number.")
        return
    }

    val newLecture = oldLecture.copy(
        room = newRoom
    )

    if (service.hasRoomChanged(oldLecture, newLecture)) {
        println()
        println("STUDENT NOTIFICATION")
        println(
            service.createRoomChangeNotification(oldLecture, newLecture)
        )
    } else {
        println("No room change detected.")
    }
}