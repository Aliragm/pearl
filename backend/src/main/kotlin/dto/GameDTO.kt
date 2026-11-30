package gg.pearl.dto

import gg.pearl.model.enums.Platform
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Serializable
data class GameDTO(
    val id: Uuid? = null,
    val externalId: Int? = null,
    val cover: String = "",
    val summary: String = "",
    val platform: List<Platform> = emptyList(),
    val name: String,
    val developer: String,
    val meanScore: Double = 0.0
)

@Serializable
data class UpdateGameDTO(
    val externalId: Int? = null,
    val cover: String? = null,
    val summary: String? = null,
    val platform: List<Platform>? = null,
    val name: String? = null,
    val developer: String? = null,
    val meanScore: Double? = null
)
