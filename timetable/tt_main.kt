import java.time.LocalDate
import java.time.LocalTime
import javax.swing.SwingUtilities
import javax.swing.UIManager

fun main() {
    val repo = tt_db("timetable.db")

    // Seed initial sample lessons only when the database is empty so user edits persist
    if (repo.isEmpty()) {
        val uiModule = Module("COMP2811", "User Interfaces", "Dr. Jane Smith")
        val osModule = Module("COMP2211", "Operating Systems", "Dr. Alan Turing")

        repo.upsertLesson(
            Lesson(
                id = "1",
                module = uiModule,
                sessionTitle = "Lecture 10: Visual Hierarchy",
                date = LocalDate.of(2026, 12, 3),
                startTime = LocalTime.of(10, 0),
                endTime = LocalTime.of(11, 0),
                location = "Roger Stevens LT 20",
                attendanceType = AttendanceType.MANDATORY,
                deliveryMode = DeliveryMode.IN_PERSON,
                accessibleMapUrl = "https://www.openstreetmap.org/?mlat=53.8047&mlon=-1.5549#map=19/53.8047/-1.5549",
                accessNotes = "Step-free entrance via Level 7 plaza bridge; lift to Level 10"
            )
        )

        repo.upsertLesson(
            Lesson(
                id = "2",
                module = uiModule,
                sessionTitle = "Coursework Drop-in Clinic",
                date = LocalDate.of(2026, 12, 3),
                startTime = LocalTime.of(14, 0),
                endTime = LocalTime.of(15, 0),
                location = "Teams Link",
                attendanceType = AttendanceType.DROP_IN,
                deliveryMode = DeliveryMode.ONLINE
            )
        )

        repo.upsertLesson(
            Lesson(
                id = "3",
                module = osModule,
                sessionTitle = "xv6 Kernel Lab",
                date = LocalDate.of(2026, 12, 4),
                startTime = LocalTime.of(11, 0),
                endTime = LocalTime.of(13, 0),
                location = "Bragg Lab 2.04",
                attendanceType = AttendanceType.MANDATORY,
                deliveryMode = DeliveryMode.IN_PERSON,
                accessibleMapUrl = "https://www.openstreetmap.org/?mlat=53.8095&mlon=-1.5553#map=19/53.8095/-1.5553",
                accessNotes = "Automatic sliding doors at main Woodhouse Lane entrance; lift to Floor 2"
            )
        )

        repo.upsertLesson(
            Lesson(
                id = "4",
                module = osModule,
                sessionTitle = "Exam Revision Q&A",
                date = LocalDate.of(2026, 12, 1),
                startTime = LocalTime.of(16, 0),
                endTime = LocalTime.of(17, 0),
                location = "Zoom Room B",
                attendanceType = AttendanceType.DROP_IN,
                deliveryMode = DeliveryMode.ONLINE
            )
        )
    }

    SwingUtilities.invokeLater {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName())
        } catch (_: Exception) {
        }
        TTUI(repo, initialDate = LocalDate.of(2026, 12, 3)).isVisible = true
    }
}
