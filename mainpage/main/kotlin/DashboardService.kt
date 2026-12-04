package com.miniproj

import kotlinx.serialization.Serializable
import notifications.Assignment
import notifications.Lecture
import notifications.NotificationEngine
import timetable.AttendanceType
import timetable.DeliveryMode
import timetable.Lesson
import timetable.Module
import timetable.tt_db
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Serializable
data class DashboardPayload(
    val date: String,
    val view: String,
    val sampleData: Boolean,
    val sessions: List<DashboardSession>,
    val notifications: List<DashboardNotification>,
    val unreadNotificationCount: Int
)

@Serializable
data class DashboardSession(
    val id: String,
    val moduleCode: String,
    val moduleName: String,
    val moduleLecturer: String,
    val title: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val location: String,
    val attendanceType: String,
    val deliveryMode: String,
    val mapUrl: String?,
    val accessNotes: String?
)

@Serializable
data class DashboardNotification(
    val id: String,
    val type: String,
    val title: String,
    val message: String,
    val createdAt: String,
    val isRead: Boolean
)

/** Joins the timetable repository and notification engine for the home view. */
class DashboardService(dbPath: String = "timetable.db") {
    private val timetable = tt_db(dbPath)
    private val notificationEngine = NotificationEngine()
    private val demoNotificationIds = mutableSetOf<String>()

    init {
        if (timetable.isEmpty()) {
            seedDemoNotifications()
            demoNotificationIds.addAll(notificationEngine.getNotifications().map { it.id })
        }
    }

    @Synchronized
    fun getDashboard(date: LocalDate, view: String): DashboardPayload {
        val savedLessons = when (view) {
            "week" -> timetable.getLessonsForWeek(date).values.flatten()
            "month" -> timetable.getLessonsForMonth(date.year, date.monthValue).values.flatten()
            else -> timetable.getLessonsForDay(date)
        }
        val sampleData = timetable.isEmpty()
        val lessons = if (sampleData) sampleLessonsForView(date, view) else savedLessons
        val now = LocalDateTime.now()

        if (!sampleData) {
            lessons.filter { it.attendanceType == AttendanceType.MANDATORY }
                .forEach { lesson ->
                    notificationEngine.checkLecture(
                        Lecture(
                            id = lesson.id.hashCode(),
                            moduleName = lesson.module.name,
                            room = lesson.location,
                            startTime = LocalDateTime.of(lesson.date, lesson.startTime)
                        ),
                        now
                    )
                }
        }

        val notifications = notificationEngine.getNotifications()
            .filterNot { !sampleData && it.id in demoNotificationIds }
            .sortedByDescending { it.createdAt }
            .map {
                DashboardNotification(
                    id = it.id,
                    type = it.type.name,
                    title = it.title,
                    message = it.message,
                    createdAt = it.createdAt.toString(),
                    isRead = it.isRead
                )
            }

        return DashboardPayload(
            date = date.toString(),
            view = view,
            sampleData = sampleData,
            sessions = lessons.map { it.toDashboardSession() },
            notifications = notifications,
            unreadNotificationCount = notifications.count { !it.isRead }
        )
    }

    @Synchronized
    fun markNotificationAsRead(id: String): Boolean {
        val existed = notificationEngine.getNotifications().any { it.id == id }
        if (existed) notificationEngine.markAsRead(id)
        return existed
    }

    private fun seedDemoNotifications() {
        val now = LocalDateTime.now()
        val reminderLecture = Lecture(
            id = -1,
            moduleName = "User Interfaces",
            room = "Roger Stevens LT 20",
            startTime = now.plusMinutes(5)
        )
        notificationEngine.checkLecture(reminderLecture, now)

        val originalLecture = Lecture(
            id = -2,
            moduleName = "Operating Systems",
            room = "Bragg Lab 2.04",
            startTime = now.plusHours(3)
        )
        notificationEngine.checkRoomChange(
            originalLecture,
            originalLecture.copy(room = "Bragg Lab 2.06")
        )

        notificationEngine.checkAssignment(
            Assignment(
                id = -1,
                moduleName = "User Interfaces",
                title = "Interface prototype",
                dueDate = now.plusHours(18)
            ),
            now
        )
    }

    private fun sampleLessonsForView(date: LocalDate, view: String): List<Lesson> {
        val dates = when (view) {
            "week" -> {
                val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
                listOf(monday, monday.plusDays(2), monday.plusDays(4))
            }
            "month" -> {
                val firstDay = date.withDayOfMonth(1)
                listOf(1, 8, 15, 22).mapNotNull { day ->
                    if (day <= date.lengthOfMonth()) firstDay.withDayOfMonth(day) else null
                }
            }
            else -> listOf(date)
        }
        return dates.flatMap(::sampleLessonsForDay)
    }

    private fun sampleLessonsForDay(date: LocalDate): List<Lesson> {
        val uiModule = Module("COMP2811", "User Interfaces", "Dr Jane Smith")
        val osModule = Module("COMP2211", "Operating Systems", "Dr Alan Turing")

        return listOf(
            Lesson(
                id = "demo-comp2811-lecture",
                module = uiModule,
                sessionTitle = "Lecture 10: Visual Hierarchy",
                date = date,
                startTime = LocalTime.of(10, 0),
                endTime = LocalTime.of(11, 0),
                location = "Roger Stevens LT 20",
                attendanceType = AttendanceType.MANDATORY,
                deliveryMode = DeliveryMode.IN_PERSON,
                accessibleMapUrl = "https://www.openstreetmap.org/?mlat=53.8047&mlon=-1.5549#map=19/53.8047/-1.5549",
                accessNotes = "Step-free entrance via Level 7 plaza bridge; lift to Level 10"
            ),
            Lesson(
                id = "demo-comp2811-drop-in",
                module = uiModule,
                sessionTitle = "Coursework Drop-in Clinic",
                date = date,
                startTime = LocalTime.of(14, 0),
                endTime = LocalTime.of(15, 0),
                location = "Teams Link",
                attendanceType = AttendanceType.DROP_IN,
                deliveryMode = DeliveryMode.ONLINE
            ),
            Lesson(
                id = "demo-comp2211-lab",
                module = osModule,
                sessionTitle = "xv6 Kernel Lab",
                date = date,
                startTime = LocalTime.of(16, 0),
                endTime = LocalTime.of(18, 0),
                location = "Bragg Lab 2.04",
                attendanceType = AttendanceType.MANDATORY,
                deliveryMode = DeliveryMode.IN_PERSON
            )
        )
    }
}

private fun Lesson.toDashboardSession() = DashboardSession(
    id = id,
    moduleCode = module.code,
    moduleName = module.name,
    moduleLecturer = module.lecturer,
    title = sessionTitle,
    date = date.toString(),
    startTime = startTime.toString(),
    endTime = endTime.toString(),
    location = location,
    attendanceType = attendanceType.name,
    deliveryMode = deliveryMode.name,
    mapUrl = accessibleMapUrl,
    accessNotes = accessNotes
)
