package timetable

import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

class tt_db(dbPath: String = "timetable.db") {

    private val connectionUrl = "jdbc:sqlite:$dbPath"

    init {
        createTablesIfNotExist()
        migrateSchemaIfNeeded()
    }

    private fun getConnection(): Connection {
        val conn = DriverManager.getConnection(connectionUrl)
        // SQLite disables foreign key constraints per connection unless explicitly enabled
        conn.createStatement().use { stmt ->
            stmt.execute("PRAGMA foreign_keys = ON;")
        }
        return conn
    }

    private fun createTablesIfNotExist() {
        val createModulesSql = """
            CREATE TABLE IF NOT EXISTS modules (
                code TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                lecturer TEXT NOT NULL
            );
        """.trimIndent()

        val createLessonsSql = """
            CREATE TABLE IF NOT EXISTS lessons (
                id TEXT PRIMARY KEY,
                module_code TEXT NOT NULL,
                session_title TEXT NOT NULL,
                lesson_date TEXT NOT NULL,
                start_time TEXT NOT NULL,
                end_time TEXT NOT NULL,
                location TEXT NOT NULL,
                attendance_type TEXT NOT NULL,
                delivery_mode TEXT NOT NULL,
                accessible_map_url TEXT,
                access_notes TEXT,
                FOREIGN KEY (module_code) REFERENCES modules(code) ON DELETE CASCADE
            );
        """.trimIndent()

        getConnection().use { conn ->
            conn.createStatement().use { stmt ->
                stmt.execute(createModulesSql)
                stmt.execute(createLessonsSql)
            }
        }
    }

    private fun migrateSchemaIfNeeded() {
        getConnection().use { conn ->
            val existingColumns = mutableSetOf<String>()
            conn.createStatement().use { stmt ->
                stmt.executeQuery("PRAGMA table_info(lessons);").use { rs ->
                    while (rs.next()) {
                        existingColumns.add(rs.getString("name"))
                    }
                }
            }

            conn.createStatement().use { stmt ->
                if ("accessible_map_url" !in existingColumns) {
                    stmt.execute("ALTER TABLE lessons ADD COLUMN accessible_map_url TEXT;")
                }
                if ("access_notes" !in existingColumns) {
                    stmt.execute("ALTER TABLE lessons ADD COLUMN access_notes TEXT;")
                }
            }
        }
    }

    fun isEmpty(): Boolean {
        getConnection().use { conn ->
            conn.createStatement().use { stmt ->
                stmt.executeQuery("SELECT COUNT(*) FROM lessons;").use { rs ->
                    return if (rs.next()) rs.getInt(1) == 0 else true
                }
            }
        }
    }

    fun upsertModule(module: Module) {
        val sql = """
            INSERT INTO modules (code, name, lecturer)
            VALUES (?, ?, ?)
            ON CONFLICT(code) DO UPDATE SET
                name = excluded.name,
                lecturer = excluded.lecturer;
        """.trimIndent()

        getConnection().use { conn ->
            conn.prepareStatement(sql).use { pstmt ->
                pstmt.setString(1, module.code)
                pstmt.setString(2, module.name)
                pstmt.setString(3, module.lecturer)
                pstmt.executeUpdate()
            }
        }
    }

    fun upsertLesson(lesson: Lesson) {
        upsertModule(lesson.module)

        val sql = """
            INSERT INTO lessons (
                id, module_code, session_title, lesson_date, start_time, end_time,
                location, attendance_type, delivery_mode, accessible_map_url, access_notes
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                module_code = excluded.module_code,
                session_title = excluded.session_title,
                lesson_date = excluded.lesson_date,
                start_time = excluded.start_time,
                end_time = excluded.end_time,
                location = excluded.location,
                attendance_type = excluded.attendance_type,
                delivery_mode = excluded.delivery_mode,
                accessible_map_url = excluded.accessible_map_url,
                access_notes = excluded.access_notes;
        """.trimIndent()

        getConnection().use { conn ->
            conn.prepareStatement(sql).use { pstmt ->
                pstmt.setString(1, lesson.id)
                pstmt.setString(2, lesson.module.code)
                pstmt.setString(3, lesson.sessionTitle)
                pstmt.setString(4, lesson.date.toString())
                pstmt.setString(5, lesson.startTime.toString())
                pstmt.setString(6, lesson.endTime.toString())
                pstmt.setString(7, lesson.location)
                pstmt.setString(8, lesson.attendanceType.name)
                pstmt.setString(9, lesson.deliveryMode.name)
                pstmt.setString(10, lesson.accessibleMapUrl)
                pstmt.setString(11, lesson.accessNotes)
                pstmt.executeUpdate()
            }
        }
    }

    fun updateAccessibleMap(lessonId: String, mapUrl: String?, accessNotes: String?) {
        val sql = """
            UPDATE lessons
            SET accessible_map_url = ?, access_notes = ?
            WHERE id = ?
        """.trimIndent()

        getConnection().use { conn ->
            conn.prepareStatement(sql).use { pstmt ->
                pstmt.setString(1, mapUrl?.takeIf { it.isNotBlank() })
                pstmt.setString(2, accessNotes?.takeIf { it.isNotBlank() })
                pstmt.setString(3, lessonId)
                pstmt.executeUpdate()
            }
        }
    }

    fun getLessonsForDay(date: LocalDate): List<Lesson> {
        val sql = """
            SELECT l.*, m.name AS module_name, m.lecturer AS module_lecturer
            FROM lessons l
            INNER JOIN modules m ON l.module_code = m.code
            WHERE l.lesson_date = ?
            ORDER BY l.start_time ASC
        """.trimIndent()

        return getConnection().use { conn ->
            conn.prepareStatement(sql).use { pstmt ->
                pstmt.setString(1, date.toString())
                pstmt.executeQuery().use { rs -> mapResultSet(rs) }
            }
        }
    }

    fun getLessonsForWeek(referenceDate: LocalDate): Map<DayOfWeek, List<Lesson>> {
        val monday = referenceDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val sunday = referenceDate.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))

        val sql = """
            SELECT l.*, m.name AS module_name, m.lecturer AS module_lecturer
            FROM lessons l
            INNER JOIN modules m ON l.module_code = m.code
            WHERE l.lesson_date BETWEEN ? AND ?
            ORDER BY l.lesson_date ASC, l.start_time ASC
        """.trimIndent()

        val weeklyLessons = getConnection().use { conn ->
            conn.prepareStatement(sql).use { pstmt ->
                pstmt.setString(1, monday.toString())
                pstmt.setString(2, sunday.toString())
                pstmt.executeQuery().use { rs -> mapResultSet(rs) }
            }
        }

        return weeklyLessons.groupBy { it.date.dayOfWeek }
    }

    fun getLessonsForMonth(year: Int, month: Int): Map<LocalDate, List<Lesson>> {
        val monthPrefix = "%04d-%02d".format(year, month)
        val sql = """
            SELECT l.*, m.name AS module_name, m.lecturer AS module_lecturer
            FROM lessons l
            INNER JOIN modules m ON l.module_code = m.code
            WHERE l.lesson_date LIKE ?
            ORDER BY l.lesson_date ASC, l.start_time ASC
        """.trimIndent()

        val monthlyLessons = getConnection().use { conn ->
            conn.prepareStatement(sql).use { pstmt ->
                pstmt.setString(1, "$monthPrefix-%")
                pstmt.executeQuery().use { rs -> mapResultSet(rs) }
            }
        }

        return monthlyLessons.groupBy { it.date }
    }

    private fun mapResultSet(rs: ResultSet): List<Lesson> {
        val results = mutableListOf<Lesson>()
        while (rs.next()) {
            val module = Module(
                code = rs.getString("module_code"),
                name = rs.getString("module_name"),
                lecturer = rs.getString("module_lecturer")
            )
            results.add(
                Lesson(
                    id = rs.getString("id"),
                    module = module,
                    sessionTitle = rs.getString("session_title"),
                    date = LocalDate.parse(rs.getString("lesson_date")),
                    startTime = LocalTime.parse(rs.getString("start_time")),
                    endTime = LocalTime.parse(rs.getString("end_time")),
                    location = rs.getString("location"),
                    attendanceType = AttendanceType.valueOf(rs.getString("attendance_type")),
                    deliveryMode = DeliveryMode.valueOf(rs.getString("delivery_mode")),
                    accessibleMapUrl = rs.getString("accessible_map_url"),
                    accessNotes = rs.getString("access_notes")
                )
            )
        }
        return results
    }
}
