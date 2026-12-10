package com.miniproj

import com.miniproj.checkin.checkinRoutes
import io.ktor.server.application.*
import io.ktor.server.routing.*

fun Application.configureRouting() {
    routing {
        checkinRoutes()
        mainpageRoutes()
    }
}
