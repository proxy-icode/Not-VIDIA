package notifications
import java.time.LocalDateTime

class NotificationEngine {

    private val service = NotificationService()
    private val manager = NotificationManager()

    fun checkLecture(
        lecture: Lecture,
        currentTime: LocalDateTime
    ) {
        if (service.shouldNotify(lecture, currentTime)) {

            manager.addNotification(
                Notification(
                    id = "lecture-${lecture.id}-${lecture.startTime}",
                    type = NotificationType.LECTURE_REMINDER,
                    title = "Upcoming lecture",
                    message = service.createLectureReminder(lecture)
                )
            )
        }
    }

    fun checkRoomChange(
        oldLecture: Lecture,
        newLecture: Lecture
    ) {
        if (service.hasRoomChanged(oldLecture, newLecture)) {

            manager.addNotification(
                Notification(
                    id = "room-${newLecture.id}-${System.nanoTime()}",
                    type = NotificationType.ROOM_CHANGE,
                    title = "Lecture room changed",
                    message = service.createRoomChangeNotification(
                        oldLecture, newLecture
                    )
                )
            )
        }
    }

    fun checkAssignment(
        assignment: Assignment,
        currentTime: LocalDateTime
    ) {
        if (service.shouldNotifyAssignment(
                assignment, currentTime
            )
        ) {
            manager.addNotification(
                Notification(
                    id = "assignment-${assignment.id}-${assignment.dueDate}",
                    type = NotificationType.ASSIGNMENT_DEADLINE,
                    title = "Upcoming assignment deadline",
                    message = service.createAssignmentReminder(
                        assignment
                    )
                )
            )
        }
    }

    fun getNotifications(): List<Notification> {
        return manager.getNotifications()
    }

    fun getUnreadCount(): Int {
        return manager.getUnreadCount()
    }

    fun markAsRead(id: String) {
        manager.markAsRead(id)
    }
}
