package notifications

import java.time.LocalDateTime

data class Lecture(
    val id: Int,
    val moduleName: String,
    val room: String,
    val startTime: LocalDateTime
)
