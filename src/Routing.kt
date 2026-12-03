package com.miniproj

import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.pebble.*
import io.ktor.server.request.*

fun Application.configureRouting() {
    routing {
        get("/") {
            call.respondTemplate("home.peb", emptyMap())
        }
        post("/checkin") {
            val params = call.receiveParameters()   
            val room = params["room"]               
            println("Checked in to: $room")         
            call.respondTemplate("home.peb", emptyMap()) 
        }
    }
}
