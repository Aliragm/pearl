package gg.pearl

import gg.pearl.controller.commentsController
import gg.pearl.controller.followsController
import gg.pearl.controller.gameController
import gg.pearl.controller.postController
import gg.pearl.controller.userController
import io.ktor.http.HttpStatusCode
import io.ktor.openapi.OpenApiInfo
import io.ktor.openapi.jsonSchema
import io.ktor.server.application.*
import io.ktor.server.plugins.swagger.swaggerUI
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.describe
import io.ktor.utils.io.ExperimentalKtorApi

@OptIn(ExperimentalKtorApi::class)
fun Application.configureRouting() {
    routing {
        get("/") {
            call.respondText("Hello World!")
        }.describe {
            tag("General")
            summary = "Root greeting"
            description = "Confirms the Pearl.gg backend server is running."
            responses {
                HttpStatusCode.OK {
                    description = "Server is running"
                    schema = jsonSchema<String>()
                }
            }
        }

        get("/health") {
            call.respond(HttpStatusCode.OK, mapOf("status" to "UP"))
        }.describe {
            tag("General")
            summary = "Health check"
            description = "Returns service health status."
            responses {
                HttpStatusCode.OK {
                    description = "Service is healthy"
                }
            }
        }

        userController()
        gameController()
        postController()
        commentsController()
        followsController()

        swaggerUI(path = "swagger") {
            info = OpenApiInfo(
                title = "Pearl.gg API",
                version = "1.0.0",
                description = "RESTful API for Pearl.gg — Users, Games (with IGDB gRPC search and PostgreSQL fallback), Reviews/Posts, Comments, and Follows."
            )
        }

        get("/openapi") {
            call.respondRedirect("/swagger/documentation.yaml")
        }
    }
}
