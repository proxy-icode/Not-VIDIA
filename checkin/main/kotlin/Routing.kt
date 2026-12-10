
package com.miniproj.checkin

import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.pebble.*
import io.ktor.server.request.*

fun Application.configureRouting() {
    routing {
        get("/") {
            call.respondTemplate("checkin/home.peb", emptyMap())
        }
        checkinRoutes()
    }
}

fun Route.checkinRoutes() {
    get("/check-in") {
        call.respondTemplate("checkin/home.peb", emptyMap())
    }
    post("/checkin") {
        val params = call.receiveParameters()   
        val room = params["room"]               
        println("Checked in to: $room")         
        call.respondTemplate("checkin/home.peb", emptyMap()) 
    }
}
