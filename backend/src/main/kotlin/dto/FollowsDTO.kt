package gg.pearl.dto

import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Serializable
data class FollowsDTO(
    val userFollowingId: Uuid,
    val userFollowerId: Uuid
)
