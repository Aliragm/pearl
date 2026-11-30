package gg.pearl.mobile.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class PageResponseDto<T>(
    val items: List<T> = emptyList(),
    val page: Int = 1,
    val size: Int = 10,
    val total: Long = 0,
    val totalPages: Int = 0,
)

@Serializable
data class GameDto(
    val id: String? = null,
    val externalId: Int? = null,
    val cover: String = "",
    val summary: String = "",
    val platform: List<String> = emptyList(),
    val name: String = "",
    val developer: String = "",
    val meanScore: Double = 0.0,
)

@Serializable
data class PostDto(
    val id: String? = null,
    val userId: String = "",
    val gameId: String? = null,
    val game: GameDto? = null,
    val title: String = "",
    val content: String = "",
    val score: Double = 0.0,
)

@Serializable
data class CreatePostRequestDto(
    val userId: String,
    val gameId: String? = null,
    val game: GameDto? = null,
    val title: String,
    val content: String,
    val score: Double,
)

@Serializable
data class UserDto(
    val id: String? = null,
    val name: String = "",
    val email: String = "",
    val password: String = "",
)

@Serializable
data class CreateUserRequestDto(
    val name: String,
    val email: String,
    val password: String,
)

@Serializable
data class CachedReviewDto(
    val id: String,
    val gameId: String,
    val gameName: String,
    val userId: String,
    val userName: String,
    val title: String,
    val content: String,
    val stars: Int,
    val date: String,
    val hasSpoilers: Boolean = false,
    val gameCoverUrl: String = "",
)
