package gg.pearl.model

import gg.pearl.model.enums.Platform
import kotlin.uuid.Uuid

data class GameUpdate(
    val externalId: Int? = null,
    val cover: String? = null,
    val summary: String? = null,
    val platform: List<Platform>? = null,
    val name: String? = null,
    val developer: String? = null,
    val meanScore: Double? = null
)

data class UserUpdate(
    val name: String? = null,
    val email: String? = null
)

data class PostUpdate(
    val title: String? = null,
    val content: String? = null,
    val score: Double? = null
)

data class CommentUpdate(
    val content: String? = null
)

data class CreatePostCommand(
    val userId: Uuid,
    val gameId: Uuid? = null,
    val externalGame: Game? = null,
    val title: String,
    val content: String,
    val score: Double
)

data class GameSearchEntry(
    val game: Game,
    val isPersisted: Boolean
)
