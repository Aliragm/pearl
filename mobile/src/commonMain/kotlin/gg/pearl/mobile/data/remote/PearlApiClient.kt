package gg.pearl.mobile.data.remote

import gg.pearl.mobile.data.remote.dto.CreatePostRequestDto
import gg.pearl.mobile.data.remote.dto.CreateUserRequestDto
import gg.pearl.mobile.data.remote.dto.GameDto
import gg.pearl.mobile.data.remote.dto.PageResponseDto
import gg.pearl.mobile.data.remote.dto.PostDto
import gg.pearl.mobile.data.remote.dto.UserDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType

class PearlApiClient(
    private val httpClient: HttpClient,
) {
    suspend fun getGames(page: Int = 1, size: Int = 50): PageResponseDto<GameDto> =
        httpClient.get("games") {
            parameter("page", page)
            parameter("size", size)
        }.body()

    suspend fun searchGames(query: String, page: Int = 1, size: Int = 50): PageResponseDto<GameDto> =
        httpClient.get("games/search") {
            parameter("q", query)
            parameter("page", page)
            parameter("size", size)
        }.body()

    suspend fun getGameById(gameId: String): GameDto =
        httpClient.get("games/$gameId").body()

    suspend fun getPosts(gameId: String? = null, page: Int = 1, size: Int = 50): PageResponseDto<PostDto> =
        httpClient.get("posts") {
            if (gameId != null) {
                parameter("gameId", gameId)
            }
            parameter("page", page)
            parameter("size", size)
        }.body()

    suspend fun getPostsByUser(userId: String, page: Int = 1, size: Int = 50): PageResponseDto<PostDto> =
        httpClient.get("posts/user/$userId") {
            parameter("page", page)
            parameter("size", size)
        }.body()

    suspend fun createPost(request: CreatePostRequestDto): PostDto =
        httpClient.post("posts") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()

    suspend fun getUsers(email: String? = null, page: Int = 1, size: Int = 50): PageResponseDto<UserDto> =
        httpClient.get("users") {
            if (email != null) {
                parameter("email", email)
            }
            parameter("page", page)
            parameter("size", size)
        }.body()

    suspend fun getUserById(userId: String): UserDto =
        httpClient.get("users/$userId").body()

    suspend fun createUser(request: CreateUserRequestDto): UserDto =
        httpClient.post("users") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
}
