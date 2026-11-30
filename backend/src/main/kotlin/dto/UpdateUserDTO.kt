package gg.pearl.dto

import kotlinx.serialization.Serializable

@Serializable
data class UpdateUserDTO(
    val name: String? = null,
    val email: String? = null
)
