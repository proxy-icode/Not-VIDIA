package notifications
import java.time.LocalDateTime

fun main() {

    val currentTime = LocalDateTime.now()
    val service = NotificationService()

    val assignment = Assignment(
        id = 1,
        moduleName = "Software Engineering",
        title = "Portfolio 3",
        dueDate = currentTime.plusHours(18), isSubmitted = true
    )

    println("Assignment: ${assignment.title}")
    println("Deadline: ${assignment.dueDate}")
    println("Submitted: ${assignment.isSubmitted}")

    if (service.shouldNotifyAssignment(
            assignment, currentTime
        )
    ) {
        println()
        println("ASSIGNMENT NOTIFICATION")
        println(service.createAssignmentReminder(assignment))
    } else {
        println("No notification required.")
    }
}
