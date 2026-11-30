package gg.pearl.mobile.domain.model

data class CreateReviewInput(
    val gameId: String,
    val game: Game? = null,
    val userId: String,
    val userName: String,
    val email: String,
    val title: String,
    val content: String,
    val stars: Int,
    val hasSpoilers: Boolean = false,
)
