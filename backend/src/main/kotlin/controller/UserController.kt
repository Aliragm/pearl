package gg.pearl.controller

import gg.pearl.dto.PageResponse
import gg.pearl.dto.ProblemDetails
import gg.pearl.dto.UpdateUserDTO
import gg.pearl.dto.UserDTO
import gg.pearl.dto.toDTO
import gg.pearl.dto.toDomain
import gg.pearl.dto.toPageResponse
import gg.pearl.dto.validate
import gg.pearl.exceptions.BadRequestException
import gg.pearl.exceptions.ConflictException
import gg.pearl.exceptions.InvalidUuidException
import gg.pearl.exceptions.MissingIdException
import gg.pearl.exceptions.NotFoundException
import gg.pearl.service.UserService
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.openapi.jsonSchema
import io.ktor.server.plugins.di.dependencies
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.application
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.openapi.describe
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.utils.io.ExperimentalKtorApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalKtorApi::class)
fun Route.userController() {
    val userService: UserService by application.dependencies

    route("/users") {
        get {
            val name = call.request.queryParameters["name"]
            val email = call.request.queryParameters["email"]
            val page = call.request.queryParameters["page"]?.toIntOrNull() ?: 1
            val size = call.request.queryParameters["size"]?.toIntOrNull() ?: 10

            val response = userService.getUsers(name = name, email = email, page = page, size = size)
                .toPageResponse { it.toDTO() }
            call.response.header("X-Total-Count", response.total.toString())
            call.respond(HttpStatusCode.OK, response)
        }.describe {
            tag("Users")
            summary = "List users (paginated with filters)"
            description = "Returns a paginated list of users filtered by name and/or email."
            parameters {
                query("name") { schema = jsonSchema<String>(); required = false; description = "Filter by name substring" }
                query("email") { schema = jsonSchema<String>(); required = false; description = "Filter by email substring" }
                query("page") { schema = jsonSchema<Int>(); required = false; description = "Page number (default: 1)" }
                query("size") { schema = jsonSchema<Int>(); required = false; description = "Page size (default: 10, max: 50)" }
            }
            responses {
                HttpStatusCode.OK { schema = jsonSchema<PageResponse<UserDTO>>() }
            }
        }

        get("/{id}") {
            val idParam = call.parameters["id"] ?: throw MissingIdException("The user id parameter is required.")
            val uuid = try {
                Uuid.parse(idParam)
            } catch (e: IllegalArgumentException) {
                throw InvalidUuidException("The user UUID format is invalid.")
            }

            val user = userService.getUserById(uuid)?.toDTO()
                ?: throw NotFoundException("User with id $uuid was not found.")
            call.respond(HttpStatusCode.OK, user)
        }.describe {
            tag("Users")
            summary = "Get user by ID"
            description = "Fetches a single user by UUID or returns 404 in Problem Details."
            parameters {
                path("id") { schema = jsonSchema<String>(); description = "User UUID" }
            }
            responses {
                HttpStatusCode.OK { schema = jsonSchema<UserDTO>() }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.NotFound { schema = jsonSchema<ProblemDetails>() }
            }
        }

        post {
            val request = call.receive<UserDTO>()
            request.validate()

            val existing = userService.getUserByEmail(request.email)
            if (existing != null) {
                throw ConflictException("User with email '${request.email}' already exists.")
            }

            val entity = userService.createUser(request.toDomain())?.toDTO()
                ?: throw BadRequestException("Could not create user")
            call.response.header(HttpHeaders.Location, "/users/${entity.id}")
            call.respond(HttpStatusCode.Created, entity)
        }.describe {
            tag("Users")
            summary = "Create a new user"
            description = "Validates input and creates a user, returning 201 Created with Location header or 409/422."
            requestBody {
                required = true
                schema = jsonSchema<UserDTO>()
            }
            responses {
                HttpStatusCode.Created { schema = jsonSchema<UserDTO>() }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.Conflict { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.UnprocessableEntity { schema = jsonSchema<ProblemDetails>() }
            }
        }

        patch("/{id}") {
            val idParam = call.parameters["id"] ?: throw MissingIdException("The user id parameter is required.")
            val uuid = try {
                Uuid.parse(idParam)
            } catch (e: IllegalArgumentException) {
                throw InvalidUuidException("The user UUID format is invalid.")
            }

            val request = call.receive<UpdateUserDTO>()
            request.validate()

            val entity = userService.updateUser(uuid, request.toDomain())?.toDTO()
                ?: throw NotFoundException("User with id $uuid was not found.")
            call.respond(HttpStatusCode.OK, entity)
        }.describe {
            tag("Users")
            summary = "Update user by ID"
            description = "Partially updates user fields (name, email) after validation."
            parameters {
                path("id") { schema = jsonSchema<String>(); description = "User UUID" }
            }
            requestBody {
                required = true
                schema = jsonSchema<UpdateUserDTO>()
            }
            responses {
                HttpStatusCode.OK { schema = jsonSchema<UserDTO>() }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.NotFound { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.UnprocessableEntity { schema = jsonSchema<ProblemDetails>() }
            }
        }

        delete("/{id}") {
            val idParam = call.parameters["id"] ?: throw MissingIdException("The user id parameter is required.")
            val uuid = try {
                Uuid.parse(idParam)
            } catch (e: IllegalArgumentException) {
                throw InvalidUuidException("The user UUID format is invalid.")
            }

            val deleted = userService.deleteUser(uuid)
            if (!deleted) {
                throw NotFoundException("User with id $uuid was not found.")
            }
            call.respond(HttpStatusCode.NoContent)
        }.describe {
            tag("Users")
            summary = "Delete user by ID"
            description = "Deletes an existing user and returns 204 No Content."
            parameters {
                path("id") { schema = jsonSchema<String>(); description = "User UUID" }
            }
            responses {
                HttpStatusCode.NoContent { description = "User deleted successfully" }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.NotFound { schema = jsonSchema<ProblemDetails>() }
            }
        }
    }
}
