import java.time.LocalDate
import java.time.LocalTime


enum class att { //stores whether a session is required or optional
    MANDATORY,
    DROP_IN
}




enum class deli { //stores how the lesson takes place (on campus or online)
    IN_PERSON,
    ONLINE
}




data class module( //blueprint for a university module so we don't repeat lecturer/module names per lesson
    val code: String,
    val name: String,
    val lecturer: String
)




data class less( //main data model representing a single timetable lesson entry
    val id: String,
    val module: module,
    val title: String,
    val date: LocalDate,
    val start_time: LocalTime,
    val end_time: LocalTime,
    val location: String,
    val att_type: att,
    val deli_mode: deli,
    val accmap_url: String? = null,
    val notes: String? = null
)
