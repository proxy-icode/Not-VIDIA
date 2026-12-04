package com.miniproj

import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.pebble.*
import io.ktor.server.request.*

fun Application.configureRouting() {
    routing {
        get("/check-in") {
            call.respondTemplate("home.peb", emptyMap())
        }
        post("/checkin") {
            val room = call.receiveParameters()["room"]?.trim().orEmpty()
            val message = if (room.isBlank()) {
                "No QR code was received. Try scanning again."
            } else {
                "QR code received. It is saved only in this browser; the prototype does not verify or record University attendance."
            }
            call.respondTemplate("home.peb", mapOf("room" to room, "checkInMessage" to message))
        }
        mainpageRoutes()
    }
}
