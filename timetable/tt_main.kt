import java.time.LocalDate
import java.time.LocalTime
import javax.swing.SwingUtilities


fun main() { /*main entry point of the app. sets up the SQLite db, adds sample COMP2850, COMP2870, and COMP2860
    lessons if the table is empty, and then opens the Swing UI window.
    */

    val repo = tt_repo("timetable.db")


    if (repo.empty()) { //only inserts the default starter lessons on the very first run

        val mod_2850 = module("COMP2850", "Programming", "Ping da GOAT")
        val mod_2870 = module("COMP2870", "Math", "Kristina da GOAT")
        val mod_2860 = module("COMP2860", "Computer Architecture", "James da GOAT ")


        repo.save_less(
            less(
                id = "L001",
                module = mod_2850,
                title = "Lecture: Do you miss Python? ",
                date = LocalDate.of(2026, 12, 3),
                start_time = LocalTime.of(10, 0),
                end_time = LocalTime.of(11, 0),
                location = "Roger Stevens LT 14",
                att_type = att.MANDATORY,
                deli_mode = deli.IN_PERSON,
                accmap_url = "https://www.leeds.ac.uk/campusmap?loc=Roger+Stevens",
                notes = "Level 7 ramp entrance via Clarendon Way"
            )
        )


        repo.save_less(
            less(
                id = "L002",
                module = mod_2850,
                title = "Practical Lab: Ktor",
                date = LocalDate.of(2026, 12, 3),
                start_time = LocalTime.of(14, 0),
                end_time = LocalTime.of(16, 0),
                location = "Bragg Building 2.04",
                att_type = att.MANDATORY,
                deli_mode = deli.IN_PERSON,
                accmap_url = null,
                notes = null
            )
        )


        repo.save_less(
            less(
                id = "L003",
                module = mod_2870,
                title = "Maths Lunch",
                date = LocalDate.of(2026, 12, 4),
                start_time = LocalTime.of(11, 0),
                end_time = LocalTime.of(12, 0),
                location = "Microsoft Teams",
                att_type = att.DROP_IN,
                deli_mode = deli.ONLINE
            )
        )


        repo.save_less(
            less(
                id = "L004",
                module = mod_2860,
                title = "Lecture: Crypto :(",
                date = LocalDate.of(2026, 12, 7),
                start_time = LocalTime.of(9, 0),
                end_time = LocalTime.of(10, 0),
                location = "Clothworkers South LT",
                att_type = att.MANDATORY,
                deli_mode = deli.IN_PERSON,
                accmap_url = "https://www.leeds.ac.uk/campusmap?loc=Clothworkers+South",
                notes = "Lift access at south foyer"
            )
        )


    }


    //launches the timetable window safely on Swing's UI thread
    SwingUtilities.invokeLater {
        TTUI(repo, initialDate = LocalDate.of(2026, 12, 3)).isVisible = true
    }


}
