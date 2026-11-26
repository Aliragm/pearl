package gg.pearl.mobile.data.remote.dto

import gg.pearl.mobile.data.remote.isValidUuid
import gg.pearl.mobile.domain.model.Game
import gg.pearl.mobile.domain.model.Review
import gg.pearl.mobile.domain.model.UserProfile
import kotlin.math.roundToInt

fun String.toDisplayPlatform(): String = when (uppercase()) {
    "PLAYSTATION" -> "Playstation"
    "XBOX" -> "Xbox"
    "PC" -> "PC"
    "NINTENDO" -> "Nintendo"
    else -> this
}

fun String.toBackendPlatform(): String? = when (uppercase()) {
    "PLAYSTATION" -> "PLAYSTATION"
    "XBOX" -> "XBOX"
    "PC" -> "PC"
    "NINTENDO" -> "NINTENDO"
    else -> null
}

fun GameDto.resolvedDomainId(): String =
    id?.takeIf { it.isNotBlank() }
        ?: externalId?.let { "ext-$it" }
        ?: "game-${name.lowercase().hashCode()}"

fun GameDto.toDomain(): Game = Game(
    id = resolvedDomainId(),
    externalId = externalId,
    name = name,
    developer = developer,
    platforms = platform.map { it.toDisplayPlatform() },
    meanScore = meanScore,
    synopsis = summary,
    coverUrl = cover,
)

fun Game.toBackendGameDto(): GameDto = GameDto(
    id = id.takeIf { it.isValidUuid() },
    externalId = externalId,
    cover = coverUrl,
    summary = synopsis,
    platform = platforms.mapNotNull { it.toBackendPlatform() }.distinct(),
    name = name,
    developer = developer.ifBlank { "Desconhecido" },
    meanScore = meanScore.coerceIn(0.0, 5.0),
)

fun PostDto.toDomain(
    gameNameResolver: (String) -> String = { "Jogo" },
    userNameResolver: (String) -> String = { uid -> "Jogador #${uid.take(6)}" },
    coverResolver: (String) -> String = { "" },
): Review {
    val resolvedGameId = gameId ?: game?.resolvedDomainId().orEmpty()
    val resolvedGameName = game?.name?.takeIf { it.isNotBlank() } ?: gameNameResolver(resolvedGameId)
    val resolvedCover = game?.cover?.takeIf { it.isNotBlank() } ?: coverResolver(resolvedGameId)

    return Review(
        id = id ?: "post-${title.hashCode()}-${userId.hashCode()}",
        gameId = resolvedGameId,
        gameName = resolvedGameName,
        userId = userId,
        userName = userNameResolver(userId),
        title = title,
        content = content,
        stars = score.roundToInt().coerceIn(1, 5),
        date = "Recente",
        hasSpoilers = false,
        gameCoverUrl = resolvedCover,
    )
}

fun Review.toCachedDto(): CachedReviewDto = CachedReviewDto(
    id = id,
    gameId = gameId,
    gameName = gameName,
    userId = userId,
    userName = userName,
    title = title,
    content = content,
    stars = stars,
    date = date,
    hasSpoilers = hasSpoilers,
    gameCoverUrl = gameCoverUrl,
)

fun CachedReviewDto.toDomain(): Review = Review(
    id = id,
    gameId = gameId,
    gameName = gameName,
    userId = userId,
    userName = userName,
    title = title,
    content = content,
    stars = stars,
    date = date,
    hasSpoilers = hasSpoilers,
    gameCoverUrl = gameCoverUrl,
)

fun UserDto.toDomain(): UserProfile = UserProfile(
    id = id.orEmpty(),
    name = name,
    email = email,
    description = if (email.isNotBlank()) {
        "Membro da comunidade Pearl.gg • $email"
    } else {
        "Membro da comunidade Pearl.gg"
    },
)
