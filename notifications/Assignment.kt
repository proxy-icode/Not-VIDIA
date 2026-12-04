package notifications
import java.time.LocalDateTime

data class Assignment(
    val id: Int,
    val moduleName: String,
    val title: String,
    val dueDate: LocalDateTime,
    val isSubmitted: Boolean = false
)
