package gg.pearl.controller

import gg.pearl.dto.PageResponse
import gg.pearl.dto.PostDTO
import gg.pearl.dto.ProblemDetails
import gg.pearl.dto.UpdatePostDTO
import gg.pearl.dto.toCreateCommand
import gg.pearl.dto.toDTO
import gg.pearl.dto.toDomain
import gg.pearl.dto.toPageResponse
import gg.pearl.dto.validate
import gg.pearl.exceptions.BadRequestException
import gg.pearl.exceptions.InvalidUuidException
import gg.pearl.exceptions.MissingIdException
import gg.pearl.exceptions.NotFoundException
import gg.pearl.service.PostService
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
fun Route.postController() {
    val postService: PostService by application.dependencies

    route("/posts") {
        get {
            val title = call.request.queryParameters["title"]
            val userId = call.request.queryParameters["userId"]?.let {
                try {
                    Uuid.parse(it)
                } catch (e: IllegalArgumentException) {
                    throw InvalidUuidException("The userId query parameter UUID format is invalid.")
                }
            }
            val gameId = call.request.queryParameters["gameId"]?.let {
                try {
                    Uuid.parse(it)
                } catch (e: IllegalArgumentException) {
                    throw InvalidUuidException("The gameId query parameter UUID format is invalid.")
                }
            }
            val minScore = call.request.queryParameters["minScore"]?.toDoubleOrNull()
            val page = call.request.queryParameters["page"]?.toIntOrNull() ?: 1
            val size = call.request.queryParameters["size"]?.toIntOrNull() ?: 10

            val response = postService.getPosts(
                title = title,
                userId = userId,
                gameId = gameId,
                minScore = minScore,
                page = page,
                size = size
            ).toPageResponse { it.toDTO() }
            call.response.header("X-Total-Count", response.total.toString())
            call.respond(HttpStatusCode.OK, response)
        }.describe {
            tag("Posts")
            summary = "List posts and reviews (paginated with filters)"
            description = "Returns paginated posts filtered by title, userId, gameId, and minScore."
            parameters {
                query("title") { schema = jsonSchema<String>(); required = false; description = "Filter by title substring" }
                query("userId") { schema = jsonSchema<String>(); required = false; description = "Filter by author UUID" }
                query("gameId") { schema = jsonSchema<String>(); required = false; description = "Filter by game UUID" }
                query("minScore") { schema = jsonSchema<Double>(); required = false; description = "Minimum review score" }
                query("page") { schema = jsonSchema<Int>(); required = false; description = "Page number (default: 1)" }
                query("size") { schema = jsonSchema<Int>(); required = false; description = "Page size (default: 10, max: 50)" }
            }
            responses {
                HttpStatusCode.OK { schema = jsonSchema<PageResponse<PostDTO>>() }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
            }
        }

        get("/{id}") {
            val idParam = call.parameters["id"] ?: throw MissingIdException("The post id parameter is required.")
            val uuid = try {
                Uuid.parse(idParam)
            } catch (e: IllegalArgumentException) {
                throw InvalidUuidException("The post UUID format is invalid.")
            }

            val post = postService.getPostById(uuid)?.toDTO()
                ?: throw NotFoundException("Post with id $uuid was not found.")
            call.respond(HttpStatusCode.OK, post)
        }.describe {
            tag("Posts")
            summary = "Get post by ID"
            description = "Fetches a single post/review by UUID."
            parameters {
                path("id") { schema = jsonSchema<String>(); description = "Post UUID" }
            }
            responses {
                HttpStatusCode.OK { schema = jsonSchema<PostDTO>() }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.NotFound { schema = jsonSchema<ProblemDetails>() }
            }
        }

        get("/user/{userId}") {
            val userIdParam = call.parameters["userId"] ?: throw MissingIdException("The user id parameter is required.")
            val userUuid = try {
                Uuid.parse(userIdParam)
            } catch (e: IllegalArgumentException) {
                throw InvalidUuidException("The user UUID format is invalid.")
            }

            val page = call.request.queryParameters["page"]?.toIntOrNull() ?: 1
            val size = call.request.queryParameters["size"]?.toIntOrNull() ?: 10

            val response = postService.getPostsByUserId(userUuid, page = page, size = size)
                .toPageResponse { it.toDTO() }
            call.response.header("X-Total-Count", response.total.toString())
            call.respond(HttpStatusCode.OK, response)
        }.describe {
            tag("Posts")
            summary = "List posts by user ID"
            description = "Returns paginated posts created by a specific user."
            parameters {
                path("userId") { schema = jsonSchema<String>(); description = "Author UUID" }
                query("page") { schema = jsonSchema<Int>(); required = false; description = "Page number (default: 1)" }
                query("size") { schema = jsonSchema<Int>(); required = false; description = "Page size (default: 10, max: 50)" }
            }
            responses {
                HttpStatusCode.OK { schema = jsonSchema<PageResponse<PostDTO>>() }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
            }
        }

        post {
            val request = call.receive<PostDTO>()
            request.validate()

            val created = postService.createPost(request.toCreateCommand())?.toDTO()
                ?: throw BadRequestException("Could not create post")
            call.response.header(HttpHeaders.Location, "/posts/${created.id}")
            call.respond(HttpStatusCode.Created, created)
        }.describe {
            tag("Posts")
            summary = "Create a new post/review"
            description = "Validates and creates a review post linked to a user and game. Provide either 'gameId' or external 'game' metadata for idempotent on-demand persistence by 'externalId'."
            requestBody {
                required = true
                schema = jsonSchema<PostDTO>()
            }
            responses {
                HttpStatusCode.Created { schema = jsonSchema<PostDTO>() }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.UnprocessableEntity { schema = jsonSchema<ProblemDetails>() }
            }
        }

        patch("/{id}") {
            val idParam = call.parameters["id"] ?: throw MissingIdException("The post id parameter is required.")
            val uuid = try {
                Uuid.parse(idParam)
            } catch (e: IllegalArgumentException) {
                throw InvalidUuidException("The post UUID format is invalid.")
            }

            val request = call.receive<UpdatePostDTO>()
            request.validate()

            val updated = postService.updatePost(uuid, request.toDomain())?.toDTO()
                ?: throw NotFoundException("Post with id $uuid was not found.")
            call.respond(HttpStatusCode.OK, updated)
        }.describe {
            tag("Posts")
            summary = "Update post by ID"
            description = "Partially updates post title, content, or score."
            parameters {
                path("id") { schema = jsonSchema<String>(); description = "Post UUID" }
            }
            requestBody {
                required = true
                schema = jsonSchema<UpdatePostDTO>()
            }
            responses {
                HttpStatusCode.OK { schema = jsonSchema<PostDTO>() }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.NotFound { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.UnprocessableEntity { schema = jsonSchema<ProblemDetails>() }
            }
        }

        delete("/{id}") {
            val idParam = call.parameters["id"] ?: throw MissingIdException("The post id parameter is required.")
            val uuid = try {
                Uuid.parse(idParam)
            } catch (e: IllegalArgumentException) {
                throw InvalidUuidException("The post UUID format is invalid.")
            }

            val deleted = postService.deletePost(uuid)
            if (!deleted) {
                throw NotFoundException("Post with id $uuid was not found.")
            }
            call.respond(HttpStatusCode.NoContent)
        }.describe {
            tag("Posts")
            summary = "Delete post by ID"
            description = "Deletes an existing post and returns 204 No Content."
            parameters {
                path("id") { schema = jsonSchema<String>(); description = "Post UUID" }
            }
            responses {
                HttpStatusCode.NoContent { description = "Post deleted successfully" }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.NotFound { schema = jsonSchema<ProblemDetails>() }
            }
        }
    }
}
