package gg.pearl.mobile.domain.model

data class Review(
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
