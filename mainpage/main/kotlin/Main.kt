package com.miniproj

import io.ktor.http.*
import io.ktor.server.http.content.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Serves the dashboard and connects it to the timetable and notification modules. */
fun Route.mainpageRoutes() {
    val dashboardService = DashboardService()

    get("/api/dashboard") {
        val requestedDate = call.request.queryParameters["date"]
        val view = call.request.queryParameters["view"] ?: "day"
        if (view !in setOf("day", "week", "month")) {
            call.respond(HttpStatusCode.BadRequest, mapOf("message" to "View must be day, week, or month."))
            return@get
        }
        val date = try {
            requestedDate?.let(LocalDate::parse) ?: LocalDate.now()
        } catch (_: Exception) {
            call.respond(HttpStatusCode.BadRequest, mapOf("message" to "Use a date in YYYY-MM-DD format."))
            return@get
        }

        val dashboard = withContext(Dispatchers.IO) {
            dashboardService.getDashboard(date, view)
        }
        call.respond(dashboard)
    }

    post("/api/notifications/{id}/read") {
        val id = call.parameters["id"]
        if (id == null || !dashboardService.markNotificationAsRead(id)) {
            call.respond(HttpStatusCode.NotFound)
        } else {
            call.respond(HttpStatusCode.NoContent)
        }
    }

    staticResources("/", "static", index = "index.html")
}
