package timetable

import java.time.LocalDate
import java.time.LocalTime

enum class AttendanceType {
    MANDATORY,
    DROP_IN
}

enum class DeliveryMode {
    IN_PERSON,
    ONLINE
}

data class Module(
    val code: String,
    val name: String,
    val lecturer: String
)

data class Lesson(
    val id: String,
    val module: Module,
    val sessionTitle: String,
    val date: LocalDate,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val location: String,
    val attendanceType: AttendanceType,
    val deliveryMode: DeliveryMode,
    val accessibleMapUrl: String? = null,
    val accessNotes: String? = null
)
