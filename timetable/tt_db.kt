import java.sql.DriverManager
import java.sql.ResultSet
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

class tt_repo(db_path: String = "timetable.db") //declaring main class for db handling here
{
    private val url = "jdbc:sqlite:$db_path"

    init {


        DriverManager.getConnection(url).use { conn ->
            val stmt = conn.createStatement() //built in function used to run SQL commands.


            stmt.execute(

                //this is the set up for a relational db, allowing a link inbetween tables, ensures no duplicates.
                """
                CREATE TABLE IF NOT EXISTS modules (
                    code TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    lecturer TEXT NOT NULL
                )
                """.trimIndent()


            )



            stmt.execute(//creating a lesson table (less) where there are different coloumns and establishign a clear Foreign Key
                """
                CREATE TABLE IF NOT EXISTS less (
                    id TEXT PRIMARY KEY,
                    module_code TEXT NOT NULL,
                    session_title TEXT NOT NULL,
                    less_date TEXT NOT NULL,
                    start_time TEXT NOT NULL,
                    end_time TEXT NOT NULL,
                    location TEXT NOT NULL,
                    attendance_type TEXT NOT NULL,
                    delivery_mode TEXT NOT NULL,
                    accessible_map_url TEXT,
                    access_notes TEXT,
                    FOREIGN KEY (module_code) REFERENCES modules(code)
                )
                """.trimIndent()
            )
        }
    }

    fun empty(): //this function makes sure that there exists less(). using gettconnection this allows tt_main.kt to insert or move on.
            Boolean {

        DriverManager.getConnection(url).use {
                conn ->
            val rs = conn.createStatement().executeQuery("SELECT COUNT(*) FROM less")


            return rs.getInt(1) == 0

        }


    }




    fun save_less(less: less) {/*this saves the lesson and the changes made to it. This also uses the Foreign Key from
        from module_code, forcing modules to exist before a lesson does
        */

        DriverManager.getConnection(url).use {
                conn ->
            val module_stmt = conn.prepareStatement(

                //here we set parameters by using place holders. Safely bound them too.
                "INSERT OR REPLACE INTO modules (code, name, lecturer) VALUES (?, ?, ?)"

            )


            module_stmt.setString(1, less.module.code)
            module_stmt.setString(2, less.module.name)
            module_stmt.setString(3, less.module.lecturer)
            module_stmt.executeUpdate()

            val less_stmt = conn.prepareStatement(


                """
                INSERT OR REPLACE INTO less (
                    id, module_code, session_title, less_date, start_time, end_time,
                    location, attendance_type, delivery_mode, accessible_map_url, access_notes
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent()


            )


            less_stmt.setString(1, less.id)
            less_stmt.setString(2, less.module.code)
            less_stmt.setString(3, less.title)
            less_stmt.setString(4, less.date.toString())
            less_stmt.setString(5, less.start_time.toString())
            less_stmt.setString(6, less.end_time.toString())
            less_stmt.setString(7, less.location)
            less_stmt.setString(8, less.att_type.name)
            less_stmt.setString(9, less.deli_mode.name)
            less_stmt.setString(10, less.accmap_url)
            less_stmt.setString(11, less.notes)
            less_stmt.executeUpdate()


        }


    }




    fun map_update(id: String, url: String?, notes: String?) { /*updates the accessible map link and entry notes for a specific
        lesson id in the db. turns blank strings into null so empty fields stay clean.
        */

        DriverManager.getConnection(this.url).use {
                conn ->
            val stmt = conn.prepareStatement(

                //using placeholders again to safely update just the map url and notes for that one row
                "UPDATE less SET accessible_map_url = ?, access_notes = ? WHERE id = ?"

            )


            stmt.setString(1, if (url.isNullOrBlank()) null else url)
            stmt.setString(2, if (notes.isNullOrBlank()) null else notes)
            stmt.setString(3, id)
            stmt.executeUpdate()


        }


    }




    private fun all_less(): List<less> { //pulls every single lesson from the db and joins it with its matching module info

        val less = mutableListOf<less>()
        val sql = """
            SELECT l.*, m.name AS module_name, m.lecturer AS module_lecturer
            FROM less l
            JOIN modules m ON l.module_code = m.code
            ORDER BY l.less_date ASC, l.start_time ASC
        """.trimIndent()


        DriverManager.getConnection(url).use {
                conn ->
            val rs = conn.createStatement().executeQuery(sql)

            //loops through every row returned by SQLite and turns it into a less object
            while (rs.next()) {
                less.add(read_less(rs))
            }


        }


        return less

    }




    fun day_less(date: LocalDate): //filters all_less() down to just the lessons happening on one specific date
            List<less> {


        return all_less().filter { it.date == date }


    }




    fun week_less(date: LocalDate): //finds the Monday to Sunday range for that week and groups the lessons by day of the week
            Map<DayOfWeek, List<less>> {

        val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val sunday = date.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))


        return all_less()
            .filter { !it.date.isBefore(monday) && !it.date.isAfter(sunday) }
            .groupBy { it.date.dayOfWeek }


    }




    fun month_less(year: Int, month: Int): //filters all_less() to the chosen year and month and groups them by calendar date
            Map<LocalDate, List<less>> {

        val filter = YearMonth.of(year, month)


        return all_less()
            .filter { YearMonth.from(it.date) == filter }
            .groupBy { it.date }


    }




    private fun read_less(rs: ResultSet): less { /*helper function that takes a raw SQLite row (ResultSet)
        and converts the text columns back into module and less objects.
        */

        val mod = module(
            code = rs.getString("module_code"),
            name = rs.getString("module_name"),
            lecturer = rs.getString("module_lecturer")
        )


        return less(
            id = rs.getString("id"),
            module = mod,
            title = rs.getString("session_title"),
            date = LocalDate.parse(rs.getString("less_date")),
            start_time = LocalTime.parse(rs.getString("start_time")),
            end_time = LocalTime.parse(rs.getString("end_time")),
            location = rs.getString("location"),
            att_type = att.valueOf(rs.getString("attendance_type")),
            deli_mode = deli.valueOf(rs.getString("delivery_mode")),
            accmap_url = rs.getString("accessible_map_url"),
            notes = rs.getString("access_notes")
        )


    }


}