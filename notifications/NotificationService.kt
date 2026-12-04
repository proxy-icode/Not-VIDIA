
package notifications

import java.time.LocalDateTime

class NotificationService {

    fun getReminderTime(lecture: Lecture): LocalDateTime {
        return lecture.startTime.minusMinutes(10)
    }

    fun createLectureReminder(lecture: Lecture): String {
        return "${lecture.moduleName} starts in 10 minutes. " +
                "Remember to check in at Room ${lecture.room}."
    }

    fun shouldNotify(
        lecture: Lecture,
        currentTime: LocalDateTime
    ): Boolean {
        val reminderTime = getReminderTime(lecture)

        return !currentTime.isBefore(reminderTime) &&
                currentTime.isBefore(lecture.startTime)
    }

    fun hasRoomChanged(
        oldLecture: Lecture,
        newLecture: Lecture
    ): Boolean {
        return oldLecture.id == newLecture.id &&
                oldLecture.room != newLecture.room
    }

    fun createRoomChangeNotification(
        oldLecture: Lecture,
        newLecture: Lecture
    ): String {
        return "${newLecture.moduleName} has moved " +
                "from Room ${oldLecture.room}" +
                " to Room ${newLecture.room}."
    }

    fun getAssignmentReminderTime(
        assignment: Assignment
    ): LocalDateTime {
        return assignment.dueDate.minusHours(24)
    }

    fun shouldNotifyAssignment(
        assignment: Assignment,
        currentTime: LocalDateTime
    ): Boolean {
        val reminderTime = getAssignmentReminderTime(assignment)

        return !assignment.isSubmitted &&
                !currentTime.isBefore(reminderTime) &&
                currentTime.isBefore(assignment.dueDate)
    }

    fun createAssignmentReminder(
        assignment: Assignment
    ): String {
        return "${assignment.title} for ${assignment.moduleName} " +
                "is due within 24 hours. " +
                "Check Gradescope for submission details."
    }
}
