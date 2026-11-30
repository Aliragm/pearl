package gg.pearl.dto

import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Serializable
data class CommentsDTO(
    val id: Uuid? = null,
    val userId: Uuid,
    val postId: Uuid,
    val content: String,
    val isEdited: Boolean = false
)

@Serializable
data class UpdateCommentDTO(
    val content: String? = null
)
