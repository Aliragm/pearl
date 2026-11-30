package gg.pearl.controller

import gg.pearl.dto.FollowsDTO
import gg.pearl.dto.PageResponse
import gg.pearl.dto.ProblemDetails
import gg.pearl.dto.toDTO
import gg.pearl.dto.toDomain
import gg.pearl.dto.toPageResponse
import gg.pearl.exceptions.BadRequestException
import gg.pearl.exceptions.ConflictException
import gg.pearl.exceptions.InvalidUuidException
import gg.pearl.exceptions.MissingIdException
import gg.pearl.exceptions.NotFoundException
import gg.pearl.service.FollowsService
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
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.utils.io.ExperimentalKtorApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalKtorApi::class)
fun Route.followsController() {
    val followsService: FollowsService by application.dependencies

    route("/follows") {
        post {
            val request = call.receive<FollowsDTO>()

            if (request.userFollowingId == request.userFollowerId) {
                throw BadRequestException("User cannot follow themselves")
            }

            if (followsService.isFollowing(request.userFollowingId, request.userFollowerId)) {
                throw ConflictException("Already following this user")
            }

            val created = followsService.createFollow(request.toDomain())?.toDTO()
                ?: throw BadRequestException("Could not follow user")
            call.response.header(HttpHeaders.Location, "/follows/following/${request.userFollowingId}")
            call.respond(HttpStatusCode.Created, created)
        }.describe {
            tag("Follows")
            summary = "Follow a user"
            description = "Creates a follow relationship between two distinct users."
            requestBody {
                required = true
                schema = jsonSchema<FollowsDTO>()
            }
            responses {
                HttpStatusCode.Created { schema = jsonSchema<FollowsDTO>() }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.Conflict { schema = jsonSchema<ProblemDetails>() }
            }
        }

        delete {
            val request = call.receive<FollowsDTO>()
            val deleted = followsService.deleteFollow(request.toDomain())
            if (!deleted) {
                throw NotFoundException("Follow relationship was not found.")
            }
            call.respond(HttpStatusCode.NoContent)
        }.describe {
            tag("Follows")
            summary = "Unfollow a user"
            description = "Removes an existing follow relationship and returns 204 No Content."
            requestBody {
                required = true
                schema = jsonSchema<FollowsDTO>()
            }
            responses {
                HttpStatusCode.NoContent { description = "Unfollowed successfully" }
                HttpStatusCode.NotFound { schema = jsonSchema<ProblemDetails>() }
            }
        }

        get("/followers/{userId}") {
            val userIdParam = call.parameters["userId"] ?: throw MissingIdException("The user id parameter is required.")
            val uuid = try {
                Uuid.parse(userIdParam)
            } catch (e: IllegalArgumentException) {
                throw InvalidUuidException("The user UUID format is invalid.")
            }

            val page = call.request.queryParameters["page"]?.toIntOrNull() ?: 1
            val size = call.request.queryParameters["size"]?.toIntOrNull() ?: 10

            val response = followsService.getAllFollowers(uuid, page = page, size = size)
                .toPageResponse { it.toDTO() }
            call.response.header("X-Total-Count", response.total.toString())
            call.respond(HttpStatusCode.OK, response)
        }.describe {
            tag("Follows")
            summary = "List followers of a user"
            description = "Returns a paginated list of follower relationships for the specified user."
            parameters {
                path("userId") { schema = jsonSchema<String>(); description = "Target user UUID" }
                query("page") { schema = jsonSchema<Int>(); required = false; description = "Page number (default: 1)" }
                query("size") { schema = jsonSchema<Int>(); required = false; description = "Page size (default: 10, max: 50)" }
            }
            responses {
                HttpStatusCode.OK { schema = jsonSchema<PageResponse<FollowsDTO>>() }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
            }
        }

        get("/following/{userId}") {
            val userIdParam = call.parameters["userId"] ?: throw MissingIdException("The user id parameter is required.")
            val uuid = try {
                Uuid.parse(userIdParam)
            } catch (e: IllegalArgumentException) {
                throw InvalidUuidException("The user UUID format is invalid.")
            }

            val page = call.request.queryParameters["page"]?.toIntOrNull() ?: 1
            val size = call.request.queryParameters["size"]?.toIntOrNull() ?: 10

            val response = followsService.getAllFollowings(uuid, page = page, size = size)
                .toPageResponse { it.toDTO() }
            call.response.header("X-Total-Count", response.total.toString())
            call.respond(HttpStatusCode.OK, response)
        }.describe {
            tag("Follows")
            summary = "List users followed by a user"
            description = "Returns a paginated list of following relationships for the specified user."
            parameters {
                path("userId") { schema = jsonSchema<String>(); description = "User UUID" }
                query("page") { schema = jsonSchema<Int>(); required = false; description = "Page number (default: 1)" }
                query("size") { schema = jsonSchema<Int>(); required = false; description = "Page size (default: 10, max: 50)" }
            }
            responses {
                HttpStatusCode.OK { schema = jsonSchema<PageResponse<FollowsDTO>>() }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
            }
        }
    }
}
