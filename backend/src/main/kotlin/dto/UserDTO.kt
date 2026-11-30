package gg.pearl.dto

import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Serializable
data class UserDTO(
    val id: Uuid? = null,
    val name: String,
    val password: String,
    val email: String
)
