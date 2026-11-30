package gg.pearl.controller

import gg.pearl.dto.GameDTO
import gg.pearl.dto.PageResponse
import gg.pearl.dto.ProblemDetails
import gg.pearl.dto.UpdateGameDTO
import gg.pearl.dto.toDTO
import gg.pearl.dto.toDomain
import gg.pearl.dto.toPageResponse
import gg.pearl.dto.validate
import gg.pearl.exceptions.BadRequestException
import gg.pearl.exceptions.InvalidUuidException
import gg.pearl.exceptions.MissingIdException
import gg.pearl.exceptions.NotFoundException
import gg.pearl.model.enums.Platform
import gg.pearl.service.GameService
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
fun Route.gameController() {
    val gameService: GameService by application.dependencies

    route("/games") {
        get {
            val name = call.request.queryParameters["name"]
            val developer = call.request.queryParameters["developer"]
            val platformStr = call.request.queryParameters["platform"]
            val platform = platformStr?.let {
                try {
                    Platform.valueOf(it.uppercase())
                } catch (e: IllegalArgumentException) {
                    throw BadRequestException(
                        "Invalid platform '$it'. Allowed values: ${Platform.entries.joinToString { p -> p.name }}"
                    )
                }
            }
            val minScore = call.request.queryParameters["minScore"]?.toDoubleOrNull()
            val page = call.request.queryParameters["page"]?.toIntOrNull() ?: 1
            val size = call.request.queryParameters["size"]?.toIntOrNull() ?: 10

            val response = gameService.getGames(
                name = name,
                developer = developer,
                platform = platform,
                minScore = minScore,
                page = page,
                size = size
            ).toPageResponse { it.toDTO() }
            call.response.header("X-Total-Count", response.total.toString())
            call.respond(HttpStatusCode.OK, response)
        }.describe {
            tag("Games")
            summary = "List games (paginated with filters)"
            description = "Returns a paginated catalog of games filtered by name, developer, platform, and minimum score."
            parameters {
                query("name") { schema = jsonSchema<String>(); required = false; description = "Filter by game name substring" }
                query("developer") { schema = jsonSchema<String>(); required = false; description = "Filter by developer substring" }
                query("platform") { schema = jsonSchema<String>(); required = false; description = "Filter by platform (PC, PLAYSTATION, XBOX, NINTENDO)" }
                query("minScore") { schema = jsonSchema<Double>(); required = false; description = "Minimum mean score" }
                query("page") { schema = jsonSchema<Int>(); required = false; description = "Page number (default: 1)" }
                query("size") { schema = jsonSchema<Int>(); required = false; description = "Page size (default: 10, max: 50)" }
            }
            responses {
                HttpStatusCode.OK {
                    description = "Paginated list of games"
                    schema = jsonSchema<PageResponse<GameDTO>>()
                }
                HttpStatusCode.BadRequest {
                    description = "Invalid platform filter"
                    schema = jsonSchema<ProblemDetails>()
                }
            }
        }

        get("/search") {
            val query = call.request.queryParameters["q"]?.takeIf { it.isNotBlank() }
                ?: throw BadRequestException("The query parameter 'q' is required and must not be blank.")
            val page = call.request.queryParameters["page"]?.toIntOrNull() ?: 1
            val size = call.request.queryParameters["size"]?.toIntOrNull() ?: 10

            val result = gameService.searchGames(query = query, page = page, size = size)
            val response = result.page.toPageResponse { it.toDTO() }
            call.response.header("X-Total-Count", response.total.toString())
            call.response.header("X-Catalog-Source", if (result.fromFallback) "postgres-fallback" else "igdb")
            call.respond(HttpStatusCode.OK, response)
        }.describe {
            tag("Games")
            summary = "Search games via catalog ingestor (with PostgreSQL fallback)"
            description = "Searches external catalog via gRPC and falls back to PostgreSQL when the ingestor is unavailable. Sets X-Catalog-Source to 'igdb' or 'postgres-fallback'."
            parameters {
                query("q") { schema = jsonSchema<String>(); required = true; description = "Game title query" }
                query("page") { schema = jsonSchema<Int>(); required = false; description = "Page number (default: 1)" }
                query("size") { schema = jsonSchema<Int>(); required = false; description = "Page size (default: 10, max: 50)" }
            }
            responses {
                HttpStatusCode.OK {
                    description = "Paginated search results"
                    schema = jsonSchema<PageResponse<GameDTO>>()
                }
                HttpStatusCode.BadRequest {
                    description = "Missing or blank query parameter 'q'"
                    schema = jsonSchema<ProblemDetails>()
                }
            }
        }

        get("/{id}") {
            val idParam = call.parameters["id"] ?: throw MissingIdException("The game id parameter is required.")
            val uuid = try {
                Uuid.parse(idParam)
            } catch (e: IllegalArgumentException) {
                throw InvalidUuidException("The game UUID format is invalid.")
            }

            val game = gameService.getGameById(uuid)?.toDTO()
                ?: throw NotFoundException("Game with id $uuid was not found.")
            call.respond(HttpStatusCode.OK, game)
        }.describe {
            tag("Games")
            summary = "Get game by ID"
            description = "Fetches a single game and its supported platforms by UUID."
            parameters {
                path("id") { schema = jsonSchema<String>(); description = "Game UUID" }
            }
            responses {
                HttpStatusCode.OK { schema = jsonSchema<GameDTO>() }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.NotFound { schema = jsonSchema<ProblemDetails>() }
            }
        }

        post {
            val request = call.receive<GameDTO>()
            request.validate()

            val created = gameService.createGame(request.toDomain())?.toDTO()
                ?: throw BadRequestException("Could not create game")
            call.response.header(HttpHeaders.Location, "/games/${created.id}")
            call.respond(HttpStatusCode.Created, created)
        }.describe {
            tag("Games")
            summary = "Create a new game"
            description = "Validates and registers a new game in the catalog."
            requestBody {
                required = true
                schema = jsonSchema<GameDTO>()
            }
            responses {
                HttpStatusCode.Created { schema = jsonSchema<GameDTO>() }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.UnprocessableEntity { schema = jsonSchema<ProblemDetails>() }
            }
        }

        patch("/{id}") {
            val idParam = call.parameters["id"] ?: throw MissingIdException("The game id parameter is required.")
            val uuid = try {
                Uuid.parse(idParam)
            } catch (e: IllegalArgumentException) {
                throw InvalidUuidException("The game UUID format is invalid.")
            }

            val request = call.receive<UpdateGameDTO>()
            request.validate()

            val updated = gameService.updateGame(uuid, request.toDomain())?.toDTO()
                ?: throw NotFoundException("Game with id $uuid was not found.")
            call.respond(HttpStatusCode.OK, updated)
        }.describe {
            tag("Games")
            summary = "Update game by ID"
            description = "Partially updates game metadata and supported platforms."
            parameters {
                path("id") { schema = jsonSchema<String>(); description = "Game UUID" }
            }
            requestBody {
                required = true
                schema = jsonSchema<UpdateGameDTO>()
            }
            responses {
                HttpStatusCode.OK { schema = jsonSchema<GameDTO>() }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.NotFound { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.UnprocessableEntity { schema = jsonSchema<ProblemDetails>() }
            }
        }

        delete("/{id}") {
            val idParam = call.parameters["id"] ?: throw MissingIdException("The game id parameter is required.")
            val uuid = try {
                Uuid.parse(idParam)
            } catch (e: IllegalArgumentException) {
                throw InvalidUuidException("The game UUID format is invalid.")
            }

            val deleted = gameService.deleteGame(uuid)
            if (!deleted) {
                throw NotFoundException("Game with id $uuid was not found.")
            }
            call.respond(HttpStatusCode.NoContent)
        }.describe {
            tag("Games")
            summary = "Delete game by ID"
            description = "Removes a game from the catalog and returns 204 No Content."
            parameters {
                path("id") { schema = jsonSchema<String>(); description = "Game UUID" }
            }
            responses {
                HttpStatusCode.NoContent { description = "Game deleted successfully" }
                HttpStatusCode.BadRequest { schema = jsonSchema<ProblemDetails>() }
                HttpStatusCode.NotFound { schema = jsonSchema<ProblemDetails>() }
            }
        }
    }
}
