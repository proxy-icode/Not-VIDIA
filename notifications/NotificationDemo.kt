package notifications
import java.time.LocalDateTime

fun main() {

    val lecture = Lecture(
        id = 1,
        moduleName = "Software Engineering",
        room = "2.04",
        startTime = LocalDateTime.now()
            .plusMinutes(10)
            .plusSeconds(5)
    )

    val service = NotificationService()

    println("Notification system started.")
    println("Lecture: ${lecture.moduleName }")
    println("Reminder: ${service.getReminderTime(lecture)}")

    while (true) {
        val currentTime = LocalDateTime.now()
        if (service.shouldNotify(lecture, currentTime)) {
            println()
            println("NOTIFICATION")
            println(service.createLectureReminder(lecture))
            break
        }

        Thread.sleep(1000)
    }
}